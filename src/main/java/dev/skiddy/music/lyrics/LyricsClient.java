package dev.skiddy.music.lyrics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.skiddy.SkiddyException;
import dev.skiddy.music.LimitedBodySubscriber;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodySubscriber;
import java.net.http.HttpResponse.ResponseInfo;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

public class LyricsClient {
   private static final long EMPTY_RESULT_TTL = TimeUnit.MINUTES.toNanos(2L);
   private static final long DEFAULT_RETRY_DELAY = TimeUnit.SECONDS.toNanos(5L);
   private final HttpClient httpClient;
   private long retryAt;
   private long requestId;
   private final LinkedHashMap<LyricsQuery, CachedLyrics> cache = new LinkedHashMap<>(32, 0.75F, true);
   private CompletableFuture<Void> request;
   private CompletableFuture<HttpResponse<byte[]>> retry;
   private LyricsQuery lyricsQuery;
   private volatile Lyrics lyrics = Lyrics.EMPTY;

   public LyricsClient(HttpClient httpClient) {
      this.httpClient = httpClient;
   }

   public Lyrics getLyrics() {
      return this.lyrics;
   }

   public synchronized void clear() {
      this.requestId++;
      this.lyricsQuery = null;
      this.lyrics = Lyrics.EMPTY;
      if (this.request != null) {
         this.request.cancel(true);
      }

      if (this.retry != null) {
         this.retry.cancel(true);
      }

      this.request = null;
      this.retry = null;
   }

   public synchronized void request(String title, String artist, int duration) {
      this.request(title, artist, "", duration);
   }

   public synchronized void request(String title, String artist, String album, double duration) {
      LyricsQuery track = new LyricsQuery(
         title.strip(), artist.strip(), album.strip(), Double.isFinite(duration) ? Math.max(0.0, Math.round(duration * 1000.0) / 1000.0) : 0.0
      );
      long now = System.nanoTime();
      if (!track.equals(this.lyricsQuery) || now >= this.retryAt) {
         this.requestId++;
         long requestId = this.requestId;
         this.retryAt = Long.MAX_VALUE;
         this.lyricsQuery = track;
         this.lyrics = Lyrics.EMPTY;
         if (this.request != null) {
            this.request.cancel(true);
         }

         if (this.retry != null) {
            this.retry.cancel(true);
         }

         if (!track.title.isEmpty() && !track.artist.isEmpty()) {
            CachedLyrics cached = this.cache.get(track);
            if (cached != null && now < cached.validUntil) {
               this.lyrics = cached.lyrics;
               this.retryAt = cached.validUntil;
            } else {
               String url = "https://lrclib.net/api/get?track_name=" + urlEncode(track.title) + "&artist_name=" + urlEncode(track.artist);
               if (!track.album.isEmpty()) {
                  url = url + "&album_name=" + urlEncode(track.album);
               }

               if (track.duration > 0.0) {
                  url = url + "&duration=" + track.duration;
               }

               HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                  .timeout(Duration.ofSeconds(8L))
                  .header("User-Agent", "Skiddy-MusicHUD/1.0")
                  .header("Accept", "application/json")
                  .GET()
                  .build();
               CompletableFuture<HttpResponse<byte[]>> response = this.httpClient.sendAsync(request, LyricsClient::bodySubscriber);
               this.retry = response;
               this.request = response.<Lyrics>thenComposeAsync(httpResponse -> this.handleResponse(track, requestId, (HttpResponse<byte[]>)httpResponse))
                  .thenAccept(lyrics -> this.onResult(requestId, track, lyrics))
                  .exceptionally(error -> this.onFailure(requestId, error));
            }
         }
      }
   }

   private CompletableFuture<Lyrics> fetch(LyricsQuery track, long requestId) {
      String url = "https://lrclib.net/api/search?track_name=" + urlEncode(track.title) + "&artist_name=" + urlEncode(track.artist);
      HttpRequest request = HttpRequest.newBuilder(URI.create(url))
         .timeout(Duration.ofSeconds(8L))
         .header("User-Agent", "Skiddy-MusicHUD/1.0")
         .header("Accept", "application/json")
         .GET()
         .build();
      CompletableFuture<HttpResponse<byte[]>> response;
      synchronized (this) {
         if (requestId != this.requestId) {
            return CompletableFuture.completedFuture(Lyrics.EMPTY);
         }

         response = this.httpClient.sendAsync(request, LyricsClient::bodySubscriber);
         this.retry = response;
      }

      return response.thenApplyAsync(httpResponse -> parseResponse(track, (HttpResponse<byte[]>)httpResponse));
   }

   public static Lyrics bestMatch(LyricsQuery track, JsonArray results) {
      if (track.duration <= 0.0) {
         return Lyrics.EMPTY;
      }

      Lyrics best = Lyrics.EMPTY;
      double bestScore = Double.MAX_VALUE;

      for (JsonElement element : results) {
         if (element.isJsonObject()) {
            JsonObject result = element.getAsJsonObject();

            try {
               if (titleMatches(track.title, result, "trackName") && artistMatches(track.artist, result, "artistName")) {
                  Lyrics lyrics = syncedLyrics(result);
                  if (!lyrics.lines().isEmpty()) {
                     double score = 4.0;
                     if (result.has("duration") && !result.get("duration").isJsonNull()) {
                        double duration = result.get("duration").getAsDouble();
                        if (!Double.isFinite(duration)) {
                           continue;
                        }

                        score = Math.abs(duration - track.duration);
                        if (score > 5.0) {
                           continue;
                        }
                     }

                     if (!track.album.isEmpty() && fieldEquals(track.album, result, "albumName")) {
                        score -= 2.0;
                     }

                     if (score < bestScore) {
                        best = lyrics;
                        bestScore = score;
                     }
                  }
               }
            } catch (RuntimeException var13) {
            }
         }
      }

      return best;
   }

   private static Lyrics syncedLyrics(JsonObject jsonObject) {
      JsonElement synced = jsonObject.get("syncedLyrics");
      return synced != null && !synced.isJsonNull() ? Lyrics.parse(synced.getAsString()) : Lyrics.EMPTY;
   }

   public static boolean matches(LyricsQuery track, JsonObject result) {
      if (!titleMatches(track.title, result, "trackName") || !artistMatches(track.artist, result, "artistName")) {
         return false;
      }

      if (!track.album.isEmpty() && !titleMatches(track.album, result, "albumName")) {
         return false;
      }

      if (track.duration > 0.0) {
         if (!result.has("duration") || result.get("duration").isJsonNull()) {
            return false;
         }

         double duration = result.get("duration").getAsDouble();
         if (!Double.isFinite(duration) || Math.abs(duration - track.duration) > 2.0) {
            return false;
         }
      }

      return true;
   }

   private static boolean fieldEquals(String value, JsonObject json, String field) {
      return json.has(field) && !json.get(field).isJsonNull() && normalize(value).equals(normalize(json.get(field).getAsString()));
   }

   private static boolean titleMatches(String value, JsonObject json, String field) {
      if (json.has(field) && !json.get(field).isJsonNull()) {
         String actual = json.get(field).getAsString();
         return normalizeLoose(value).equals(normalizeLoose(actual));
      } else {
         return false;
      }
   }

   private static boolean artistMatches(String expected, JsonObject json, String field) {
      if (json.has(field) && !json.get(field).isJsonNull()) {
         String actual = json.get(field).getAsString();
         return normalize(expected).equals(normalize(actual)) ? true : primaryArtist(expected).equals(primaryArtist(actual));
      } else {
         return false;
      }
   }

   private static String normalize(String text) {
      return Normalizer.normalize(text, Form.NFKC).toLowerCase(Locale.ROOT).replace('’', '\'').replaceAll("\\s+", " ").strip();
   }

   private static String normalizeLoose(String text) {
      return normalize(text).replaceAll("[^\\p{L}\\p{N}]+", " ").strip();
   }

   private static String primaryArtist(String artist) {
      String[] parts = normalize(artist).split("\\s*(?:,|&|\\+|\\bfeat\\.?\\s+|\\bfeaturing\\s+|\\bft\\.?\\s+)");
      return parts.length == 0 ? "" : parts[0].strip();
   }

   private static SkiddyException rateLimited(HttpResponse<byte[]> response) {
      long retryAfter = response.headers().firstValue("Retry-After").map(value -> parseRetryAfter(value)).orElse(DEFAULT_RETRY_DELAY);
      return new SkiddyException(retryAfter);
   }

   private static long retryDelay(Throwable error) {
      Throwable cause = error;

      while ((cause instanceof CompletionException || cause instanceof ExecutionException) && cause.getCause() != null) {
         cause = cause.getCause();
      }

      return cause instanceof SkiddyException ? ((SkiddyException)cause).retryAfterNanos : DEFAULT_RETRY_DELAY;
   }

   private static String urlEncode(String text) {
      return URLEncoder.encode(text, StandardCharsets.UTF_8);
   }

   private static long parseRetryAfter(String value) {
      try {
         long seconds = Math.clamp(Long.parseLong(value), 1, 120);
         return TimeUnit.SECONDS.toNanos(seconds);
      } catch (NumberFormatException e) {
         return DEFAULT_RETRY_DELAY;
      }
   }

   private static Lyrics parseResponse(LyricsQuery track, HttpResponse<byte[]> response) {
      if (response.statusCode() == 429) {
         throw rateLimited(response);
      }

      if (response.statusCode() != 200) {
         throw new SkiddyException(DEFAULT_RETRY_DELAY);
      }

      JsonArray results = JsonParser.parseString(new String(response.body(), StandardCharsets.UTF_8)).getAsJsonArray();
      return bestMatch(track, results);
   }

   private Void onFailure(long requestId, Throwable error) {
      synchronized (this) {
         if (requestId != this.requestId) {
            return null;
         }

         this.lyrics = Lyrics.EMPTY;
         this.retryAt = System.nanoTime() + retryDelay(error);
         this.request = null;
         this.retry = null;
         return null;
      }
   }

   private void onResult(long requestId, LyricsQuery track, Lyrics lyrics) {
      synchronized (this) {
         if (requestId == this.requestId) {
            if (this.cache.size() >= 32) {
               this.cache.remove(this.cache.keySet().iterator().next());
            }

            long validUntil = lyrics.lines().isEmpty() ? System.nanoTime() + EMPTY_RESULT_TTL : Long.MAX_VALUE;
            this.cache.put(track, new CachedLyrics(lyrics, validUntil));
            if (track.equals(this.lyricsQuery)) {
               this.lyrics = lyrics;
               this.retryAt = validUntil;
            }

            this.request = null;
            this.retry = null;
         }
      }
   }

   private CompletionStage<Lyrics> handleResponse(LyricsQuery track, long requestId, HttpResponse<byte[]> response) {
      if (response.statusCode() == 429) {
         return CompletableFuture.failedFuture(rateLimited(response));
      }

      if (response.statusCode() != 200 && response.statusCode() != 404) {
         return CompletableFuture.failedFuture(new SkiddyException(DEFAULT_RETRY_DELAY));
      }

      Lyrics lyrics = Lyrics.EMPTY;
      if (response.statusCode() == 200) {
         JsonObject result = JsonParser.parseString(new String(response.body(), StandardCharsets.UTF_8)).getAsJsonObject();
         if (matches(track, result)) {
            lyrics = syncedLyrics(result);
         }
      }

      if (!lyrics.lines().isEmpty()) {
         return CompletableFuture.completedFuture(lyrics);
      } else {
         return track.duration <= 0.0 ? CompletableFuture.completedFuture(Lyrics.EMPTY) : this.fetch(track, requestId);
      }
   }

   private static BodySubscriber<byte[]> bodySubscriber(ResponseInfo responseInfo) {
      return new LimitedBodySubscriber();
   }
}
