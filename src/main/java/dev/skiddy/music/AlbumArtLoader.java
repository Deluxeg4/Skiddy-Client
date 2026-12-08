package dev.skiddy.music;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D.Double;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;

public class AlbumArtLoader {
   private final HttpClient httpClient = HttpClient.newBuilder().followRedirects(Redirect.NORMAL).connectTimeout(Duration.ofSeconds(5L)).build();
   private String title = "";
   private String artist = "";
   private String album = "";
   private Identifier roundedTexture;
   private Identifier circleTexture;
   private long appliedGeneration;
   private long retryTrack = -1L;
   private long generation;
   private long retryAt;
   private int failures;
   private int textureCounter;
   private boolean active;

   public AlbumArtLoader() {
      this.appliedGeneration = -1L;
   }

   public void activate() {
      this.active = true;
   }

   public void deactivate() {
      this.active = false;
      this.generation++;
      this.title = "";
      this.artist = "";
      this.album = "";
      this.retryTrack = -1L;
      this.appliedGeneration = -1L;
      this.failures = 0;
      this.retryAt = 0L;
      this.releaseTextures();
   }

   public void setTrack(String title, String artist, String album) {
      this.generation++;
      this.title = title;
      this.artist = artist;
      this.album = album;
      this.retryTrack = -1L;
      this.appliedGeneration = -1L;
      this.failures = 0;
      this.retryAt = 0L;
      this.releaseTextures();
   }

   public Identifier getRoundedTexture() {
      return this.roundedTexture;
   }

   public Identifier getCircleTexture() {
      return this.circleTexture;
   }

   public void tick() {
      long generation = this.generation;
      if (this.active) {
         if (this.roundedTexture == null) {
            if (!this.title.isBlank()) {
               if (this.failures < 3) {
                  if (this.retryTrack != generation) {
                     if (System.nanoTime() >= this.retryAt) {
                        this.retryTrack = generation;
                        this.failures++;
                        String title = this.title;
                        String artist = this.artist;
                        String album = this.album;
                        CompletableFuture.runAsync(() -> this.searchAsync(title, artist, album, generation));
                     }
                  }
               }
            }
         }
      }
   }

   public void onArtwork(MediaArtwork source) {
      if (this.active && source.matches(this.title, this.artist, this.album)) {
         long generation = this.generation;
         CompletableFuture.runAsync(() -> this.onNativeArtwork(source, generation));
      }
   }

   private void scheduleRetry(long generation) {
      if (generation == this.generation) {
         this.retryTrack = -1L;
         this.retryAt = System.nanoTime() + TimeUnit.SECONDS.toNanos(this.failures * 15L);
      }
   }

   private void search(String title, String artist, String album, long generation) {
      if (this.isCurrent(generation, false)) {
         try {
            String cleanTitle = ITunesSearch.stripFeatures(title);
            String cleanArtist = ITunesSearch.stripFeatures(artist);
            String query = cleanTitle + " " + cleanArtist;
            if (this.searchITunes(query, title, artist, album, generation)) {
               return;
            }

            this.searchITunes(cleanTitle, title, artist, album, generation);
         } catch (Exception var9) {
         }
      }
   }

   private boolean searchITunes(String query, String title, String artist, String album, long generation) throws Exception {
      if (!this.isCurrent(generation, false)) {
         return true;
      }

      String term = URLEncoder.encode(query, StandardCharsets.UTF_8);
      HttpRequest request = HttpRequest.newBuilder()
         .uri(URI.create("https://itunes.apple.com/search?term=" + term + "&limit=25&entity=song"))
         .timeout(Duration.ofSeconds(8L))
         .GET()
         .build();
      HttpResponse<String> response = this.httpClient.send(request, BodyHandlers.ofString());
      if (response.statusCode() != 200) {
         return true;
      }

      JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
      JsonArray results = json.getAsJsonArray("results");
      JsonObject match = ITunesSearch.bestMatch(results, title, artist, album);
      if (match == null) {
         return false;
      }

      String artworkUrl = match.get("artworkUrl100").getAsString().replace("100x100", "600x600");
      this.download(artworkUrl, generation);
      return true;
   }

   private void download(String url, long generation) {
      if (this.isCurrent(generation, false)) {
         try {
            HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).timeout(Duration.ofSeconds(8L)).GET().build();
            HttpResponse<InputStream> response = this.httpClient.send(request, BodyHandlers.ofInputStream());

            try (InputStream body = response.body()) {
               if (response.statusCode() == 200) {
                  byte[] data = body.readNBytes(2097153);
                  this.apply(data, generation, false);
                  return;
               }
            }
         } catch (Exception var11) {
         }
      }
   }

   private void apply(byte[] data, long generation, boolean force) {
      if (data.length != 0) {
         if (data.length <= 2097152) {
            if (this.isCurrent(generation, force)) {
               try {
                  BufferedImage source = ImageIO.read(new ByteArrayInputStream(data));
                  if (source == null) {
                     return;
                  }

                  BufferedImage rounded = rounded(source);
                  source.flush();
                  BufferedImage circle = circle(rounded);
                  NativeImage roundedImage = toNativeImage(rounded);

                  NativeImage circleImage;
                  try {
                     circleImage = toNativeImage(circle);
                  } catch (Exception exception) {
                     roundedImage.close();
                     throw exception;
                  } finally {
                     rounded.flush();
                     circle.flush();
                  }

                  MinecraftClient.getInstance().execute(() -> this.onUpload(roundedImage, circleImage, generation, force));
               } catch (Exception var17) {
               }
            }
         }
      }
   }

   private static BufferedImage rounded(BufferedImage source) {
      BufferedImage result = new BufferedImage(256, 256, 2);
      Graphics2D graphics = result.createGraphics();

      try {
         graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
         graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
         graphics.setColor(Color.WHITE);
         graphics.fill(new Double(0.0, 0.0, 256.0, 256.0, 88.0, 88.0));
         graphics.setComposite(AlphaComposite.SrcIn);
         int size = Math.min(source.getWidth(), source.getHeight());
         int x = (source.getWidth() - size) / 2;
         int y = (source.getHeight() - size) / 2;
         graphics.drawImage(source, 0, 0, 256, 256, x, y, x + size, y + size, null);
      } finally {
         graphics.dispose();
      }

      return result;
   }

   private static BufferedImage circle(BufferedImage image) {
      BufferedImage result = new BufferedImage(256, 256, 2);
      Graphics2D graphics = result.createGraphics();

      try {
         graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
         graphics.setColor(Color.WHITE);
         graphics.fill(new java.awt.geom.Ellipse2D.Double(0.0, 0.0, 256.0, 256.0));
         graphics.setComposite(AlphaComposite.SrcIn);
         graphics.drawImage(image, 0, 0, null);
      } finally {
         graphics.dispose();
      }

      return result;
   }

   private static NativeImage toNativeImage(BufferedImage image) throws Exception {
      ByteArrayOutputStream png = new ByteArrayOutputStream();
      ImageIO.write(image, "PNG", png);
      return NativeImage.read(new ByteArrayInputStream(png.toByteArray()));
   }

   private void upload(NativeImage roundedImage, NativeImage circleImage, long generation, boolean force) {
      if (!this.isCurrent(generation, force)) {
         roundedImage.close();
         circleImage.close();
      } else {
         MinecraftClient client = MinecraftClient.getInstance();
         this.textureCounter++;
         Identifier roundedId = Identifier.of("skiddy", "spotify_art_" + this.textureCounter);
         Identifier circleId = Identifier.of("skiddy", "spotify_island_art_" + this.textureCounter);
         AlbumArtTexture roundedTexture = null;
         AlbumArtTexture circleTexture = null;
         boolean roundedRegistered = false;

         try {
            roundedTexture = new AlbumArtTexture(roundedImage);
            client.getTextureManager().registerTexture(roundedId, roundedTexture);
            roundedRegistered = true;
            circleTexture = new AlbumArtTexture(circleImage);
            client.getTextureManager().registerTexture(circleId, circleTexture);
         } catch (Exception exception) {
            if (roundedRegistered) {
               client.getTextureManager().destroyTexture(roundedId);
            } else if (roundedTexture != null) {
               roundedTexture.close();
            } else {
               roundedImage.close();
            }

            if (circleTexture != null) {
               circleTexture.close();
            } else {
               circleImage.close();
            }

            return;
         }

         Identifier oldRounded = this.roundedTexture;
         Identifier oldCircle = this.circleTexture;
         this.roundedTexture = roundedId;
         this.circleTexture = circleId;
         if (force) {
            this.appliedGeneration = generation;
         }

         destroy(oldRounded);
         destroy(oldCircle);
      }
   }

   private boolean isCurrent(long generation, boolean force) {
      if (!this.active) {
         return false;
      } else if (generation != this.generation) {
         return false;
      } else {
         return force ? true : this.appliedGeneration != generation;
      }
   }

   private void releaseTextures() {
      Identifier rounded = this.roundedTexture;
      Identifier circle = this.circleTexture;
      this.roundedTexture = null;
      this.circleTexture = null;
      destroy(rounded);
      destroy(circle);
   }

   private static void destroy(Identifier texture) {
      if (texture != null) {
         MinecraftClient.getInstance().getTextureManager().destroyTexture(texture);
      }
   }

   private void onUpload(NativeImage roundedImage, NativeImage circleImage, long generation, boolean force) {
      this.upload(roundedImage, circleImage, generation, force);
   }

   private void onNativeArtwork(MediaArtwork source, long generation) {
      byte[] data = source.image();
      this.apply(data, generation, true);
   }

   private void searchAsync(String title, String artist, String album, long generation) {
      try {
         this.search(title, artist, album, generation);
      } finally {
         MinecraftClient.getInstance().execute(() -> this.onSearchFailed(generation));
      }
   }

   private void onSearchFailed(long generation) {
      this.scheduleRetry(generation);
   }
}
