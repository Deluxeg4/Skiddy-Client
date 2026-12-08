package dev.skiddy.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import java.io.InputStream;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

public final class LogoTexture {
   public static final int WIDTH = 208;
   public static final int HEIGHT = 120;
   private static final Identifier ID = Identifier.of("skiddy", "logo_sk");
   private static boolean attempted;
   private static boolean ready;

   private LogoTexture() {
   }

   public static Identifier get() {
      if (!attempted) {
         attempted = true;

         try (InputStream in = LogoTexture.class.getResourceAsStream("/dev/skiddy/data/logo.png")) {
            if (in != null) {
               NativeImage image = NativeImage.read(in);
               NativeImageBackedTexture texture = new LogoTexture.LogoImageTexture(image);
               MinecraftClient.getInstance().getTextureManager().registerTexture(ID, texture);
               ready = true;
            }
         } catch (Throwable ignored) {
            ready = false;
         }
      }

      return ready ? ID : null;
   }

   private static final class LogoImageTexture extends NativeImageBackedTexture {
      LogoImageTexture(NativeImage image) {
         super(() -> "skiddy_logo", image);
         this.sampler = RenderSystem.getSamplerCache().get(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, false);
      }
   }
}
