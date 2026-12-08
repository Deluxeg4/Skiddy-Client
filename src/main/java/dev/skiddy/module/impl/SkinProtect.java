package dev.skiddy.module.impl;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.setting.StringSetting;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.Base64;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.Identifier;
import net.minecraft.util.AssetInfo.SkinAssetInfo;

public class SkinProtect extends Module {
   private static SkinProtect skinProtect;
   private StringSetting skinOwner;
   private BooleanSetting changeOwnSkin;
   private BooleanSetting changeOthersSkin;
   private SkinTextures skinTextures = null;
   private String loadedOwner = "";

   public static SkinProtect getSkinProtect() {
      return skinProtect;
   }

   @Override
   public void init() {
      skinProtect = this;
      this.setModuleInfo(210, -1, ModuleCategory.MISC);
      this.skinOwner = new StringSetting(249, "Skiddy");
      this.changeOwnSkin = new BooleanSetting(22, true);
      this.changeOthersSkin = new BooleanSetting(92, true);
      Setting[] settings = new Setting[]{this.skinOwner, this.changeOwnSkin, this.changeOthersSkin};
      this.addSettings(settings);
   }

   private static NativeImage remapTexture(NativeImage image) {
      int height = image.getHeight();
      int width = image.getWidth();
      if (width == 64 && (height == 32 || height == 64)) {
         boolean legacy = height == 32;
         if (legacy) {
            NativeImage expanded = new NativeImage(64, 64, true);
            expanded.copyFrom(image);
            image.close();
            image = expanded;
            image.fillRect(0, 32, 64, 32, 0);
            image.copyRect(4, 16, 16, 32, 4, 4, true, false);
            image.copyRect(8, 16, 16, 32, 4, 4, true, false);
            image.copyRect(0, 20, 24, 32, 4, 12, true, false);
            image.copyRect(4, 20, 16, 32, 4, 12, true, false);
            image.copyRect(8, 20, 8, 32, 4, 12, true, false);
            image.copyRect(12, 20, 16, 32, 4, 12, true, false);
            image.copyRect(44, 16, -8, 32, 4, 4, true, false);
            image.copyRect(48, 16, -8, 32, 4, 4, true, false);
            image.copyRect(40, 20, 0, 32, 4, 12, true, false);
            image.copyRect(44, 20, -8, 32, 4, 12, true, false);
            image.copyRect(48, 20, -16, 32, 4, 12, true, false);
            image.copyRect(52, 20, -8, 32, 4, 12, true, false);
         }

         setAreaOpaque(image, 0, 0, 32, 16);
         if (legacy) {
            stripColor(image);
         }

         setAreaOpaque(image, 0, 16, 64, 32);
         setAreaOpaque(image, 16, 48, 48, 64);
         return image;
      } else {
         image.close();
         throw new IllegalStateException("Unexpected skin size (width=" + width + ", height=" + height + ")");
      }
   }

   private static void setAreaOpaque(NativeImage image, int x1, int y1, int x2, int y2) {
      for (int x = x1; x < x2; x++) {
         for (int y = y1; y < y2; y++) {
            image.setColorArgb(x, y, image.getColorArgb(x, y) | 0xFF000000);
         }
      }
   }

   private static void stripColor(NativeImage image) {
      int x1 = 32;
      int y1 = 0;
      int x2 = 64;
      int y2 = 32;

      for (int x = x1; x < x2; x++) {
         for (int y = y1; y < y2; y++) {
            int alpha = image.getColorArgb(x, y) >>> 24 & 0xFF;
            if (alpha < 128) {
               return;
            }
         }
      }

      for (int x = x1; x < x2; x++) {
         for (int y = y1; y < y2; y++) {
            image.setColorArgb(x, y, image.getColorArgb(x, y) & 16777215);
         }
      }
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.reload();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.skinTextures = null;
      this.loadedOwner = "";
   }

   private void reload() {
      String owner = this.skinOwner.getValue();
      if (owner != null && !owner.isEmpty()) {
         if (!owner.equals(this.loadedOwner) || this.skinTextures == null) {
            this.loadedOwner = owner;
            this.skinTextures = null;
            CompletableFuture.runAsync(() -> this.fetchSkin(owner));
         }
      }
   }

   public SkinTextures getSkinTextures() {
      if (!this.skinOwner.getValue().equals(this.loadedOwner)) {
         this.reload();
      }

      return this.skinTextures;
   }

   public boolean changesOwnSkin() {
      return this.changeOwnSkin.isValue();
   }

   public boolean changesOthersSkin() {
      return this.changeOthersSkin.isValue();
   }

   public static void replaceRenderedSkin(PlayerEntityRenderState state, boolean self) {
      SkinProtect module = getSkinProtect();
      if (module != null) {
         if (module.isEnabled()) {
            if (!self) {
               if (module.changesOthersSkin()) {
                  SkinTextures textures = module.getSkinTextures();
                  if (textures != null) {
                     state.skinTextures = textures;
                  }
               }
            } else if (module.changesOwnSkin()) {
               SkinTextures textures = module.getSkinTextures();
               if (textures != null) {
                  state.skinTextures = textures;
               }
            }
         }
      }
   }

   public static Identifier skinTexture(Identifier fallback) {
      SkinProtect module = getSkinProtect();
      if (module == null) {
         return fallback;
      }

      if (!module.isEnabled()) {
         return fallback;
      }

      if (!module.changesOwnSkin()) {
         return fallback;
      }

      SkinTextures textures = module.getSkinTextures();
      return textures == null ? fallback : textures.body().texturePath();
   }

   private void fetchSkin(String owner) {
      try {
         HttpClient http = HttpClient.newHttpClient();
         HttpRequest profileRequest = HttpRequest.newBuilder().uri(URI.create("https://api.mojang.com/users/profiles/minecraft/" + owner)).GET().build();
         HttpResponse<String> profileResponse = http.send(profileRequest, BodyHandlers.ofString());
         if (profileResponse.statusCode() != 200) {
            return;
         }

         String uuid = JsonParser.parseString(profileResponse.body()).getAsJsonObject().get("id").getAsString();
         HttpRequest sessionRequest = HttpRequest.newBuilder()
            .uri(URI.create("https://sessionserver.mojang.com/session/minecraft/profile/" + uuid))
            .GET()
            .build();
         HttpResponse<String> sessionResponse = http.send(sessionRequest, BodyHandlers.ofString());
         if (sessionResponse.statusCode() != 200) {
            return;
         }

         JsonObject session = JsonParser.parseString(sessionResponse.body()).getAsJsonObject();
         if (!session.has("properties")) {
            return;
         }

         JsonArray properties = session.getAsJsonArray("properties");
         String encodedTextures = null;

         for (int i = 0; i < properties.size(); i++) {
            JsonObject property = properties.get(i).getAsJsonObject();
            if ("textures".equals(property.get("name").getAsString())) {
               encodedTextures = property.get("value").getAsString();
               break;
            }
         }

         if (encodedTextures == null) {
            return;
         }

         JsonObject texturesJson = JsonParser.parseString(new String(Base64.getDecoder().decode(encodedTextures))).getAsJsonObject();
         if (!texturesJson.has("textures")) {
            return;
         }

         JsonObject textures = texturesJson.getAsJsonObject("textures");
         if (!textures.has("SKIN")) {
            return;
         }

         JsonObject skin = textures.getAsJsonObject("SKIN");
         String url = skin.get("url").getAsString();
         PlayerSkinType model = PlayerSkinType.WIDE;
         if (skin.has("metadata")) {
            JsonObject metadata = skin.getAsJsonObject("metadata");
            if (metadata.has("model") && "slim".equals(metadata.get("model").getAsString())) {
               model = PlayerSkinType.SLIM;
            }
         }

         HttpRequest imageRequest = HttpRequest.newBuilder().uri(URI.create(url)).GET().build();
         HttpResponse<InputStream> imageResponse = http.send(imageRequest, BodyHandlers.ofInputStream());
         if (imageResponse.statusCode() != 200) {
            return;
         }

         NativeImage image = NativeImage.read(imageResponse.body());
         NativeImage remapped = remapTexture(image);
         Identifier id = Identifier.of("skiddy", "skins/" + owner.toLowerCase());
         PlayerSkinType skinType = model;
         this.client.execute(() -> this.applySkin(id, owner, remapped, url, skinType));
      } catch (Exception e) {
         e.printStackTrace();
      }
   }

   private void applySkin(Identifier id, String owner, NativeImage image, String url, PlayerSkinType skinType) {
      this.client.getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> textureName(owner), image));
      this.skinTextures = SkinTextures.create(new SkinAssetInfo(id, url), null, null, skinType);
   }

   private static String textureName(String owner) {
      return "skiddy_skin_" + owner.toLowerCase();
   }
}
