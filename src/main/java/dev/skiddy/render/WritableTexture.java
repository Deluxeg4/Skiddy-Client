package dev.skiddy.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.TextureFormat;
import java.nio.ByteBuffer;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImage.Format;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryUtil;

public class WritableTexture extends AbstractTexture {
   private static final String SIZE_MISMATCH = "Texture upload byte count mismatch";

   public WritableTexture(int width, int height, TextureFormat format, FilterMode minFilter, FilterMode magFilter) {
      this.glTexture = RenderSystem.getDevice().createTexture("", 15, format, width, height, 1, 1);
      this.sampler = RenderSystem.getSamplerCache().get(AddressMode.REPEAT, AddressMode.REPEAT, minFilter, magFilter, false);
      this.glTextureView = RenderSystem.getDevice().createTextureView(this.glTexture);
   }

   public int getWidth() {
      return this.getGlTexture().getWidth(0);
   }

   public int getHeight() {
      return this.getGlTexture().getHeight(0);
   }

   public void upload(byte[] data) {
      this.upload(BufferUtils.createByteBuffer(data.length).put(data));
   }

   public void upload(ByteBuffer data) {
      ByteBuffer buffer = data.duplicate();
      buffer.rewind();
      int bytesPerPixel = this.glTexture.getFormat() == TextureFormat.RGBA8 ? 4 : 1;
      int size = Math.multiplyExact(Math.multiplyExact(this.getWidth(), this.getHeight()), bytesPerPixel);
      if (buffer.remaining() != size) {
         throw new IllegalArgumentException("Texture upload byte count mismatch");
      }

      try (NativeImage image = this.createNativeImage()) {
         MemoryUtil.memCopy(MemoryUtil.memAddress(buffer), image.imageId(), size);
         RenderSystem.getDevice().createCommandEncoder().writeToTexture(this.glTexture, image);
      }
   }

   private NativeImage createNativeImage() {
      Format format = switch (this.glTexture.getFormat()) {
         case RGBA8 -> Format.RGBA;
         case RED8 -> Format.LUMINANCE;
         default -> throw new IllegalArgumentException();
      };
      return new NativeImage(format, this.getWidth(), this.getHeight(), false);
   }
}
