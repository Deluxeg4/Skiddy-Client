package dev.skiddy.music;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;

public class AlbumArtTexture extends NativeImageBackedTexture {
   private static final String TEXTURE_NAME = "music_album_art";

   public AlbumArtTexture(NativeImage image) {
      super(() -> name(), image);
      this.sampler = RenderSystem.getSamplerCache().get(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, false);
   }

   private static String name() {
      return "music_album_art";
   }
}
