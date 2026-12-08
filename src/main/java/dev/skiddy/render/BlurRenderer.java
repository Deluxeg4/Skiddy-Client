package dev.skiddy.render;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.VertexFormat.IndexType;
import dev.skiddy.module.impl.ClickGUI;
import dev.skiddy.render.blur.BlurUniformBuffer;
import java.util.OptionalInt;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.GpuSampler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BlurRenderer {
   private static final Logger LOGGER = LoggerFactory.getLogger("Skiddy/Blur");
   private static final GpuTexture[] textures = new GpuTexture[5];
   private static final GpuTextureView[] views = new GpuTextureView[5];
   private static int allocatedLevels;
   private static int frameWidth;
   private static int frameHeight;
   private static int allocWidth;
   private static int allocHeight;
   private static int usableLevels;
   private static long frame;
   private static long blurredFrame = -1L;
   private static long retryAt;
   private static GpuTextureView result;
   private static GpuTextureView flatView;
   private static GpuTexture flatTexture;

   private BlurRenderer() {
   }

   public static void nextFrame() {
      frame++;
   }

   public static boolean isEnabled() {
      return ClickGUI.blur.isValue();
   }

   public static void prepare(boolean enabled) {
      if (isEnabled() && enabled) {
         blurredFrame = -1L;
         int levels = ClickGUI.blurQuality.getValue().level;
         float strength = ClickGUI.blurStrength.getFloat();
         render(levels, strength);
      }
   }

   public static GpuTextureView blur() {
      if (!isEnabled()) {
         return null;
      }

      int levels = ClickGUI.blurQuality.getValue().level;
      float strength = ClickGUI.blurStrength.getFloat();
      return render(levels, strength);
   }

   public static GpuTextureView blur(int levels, float strength) {
      return !isEnabled() ? null : render(levels, strength);
   }

   public static GpuSampler getSampler() {
      return RenderSystem.getSamplerCache().get(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, false);
   }

   public static GpuTextureView getResult() {
      if (!isEnabled()) {
         return null;
      } else {
         return blurredFrame == frame ? result : null;
      }
   }

   public static boolean hasResult() {
      return isEnabled() && blurredFrame == frame && result != null;
   }

   public static GpuTextureView flatFallback() {
      if (flatView == null) {
         flatTexture = RenderSystem.getDevice().createTexture("Skiddy flat fallback", 15, TextureFormat.RGBA8, 1, 1, 1, 1);
         RenderSystem.getDevice().createCommandEncoder().clearColorTexture(flatTexture, 0);
         flatView = RenderSystem.getDevice().createTextureView(flatTexture);
      }

      return flatView;
   }

   private static void allocate(int frameWidth, int frameHeight) {
      if (textures[0] == null || frameWidth != BlurRenderer.frameWidth || frameHeight != BlurRenderer.frameHeight) {
         BlurRenderer.frameWidth = frameWidth;
         BlurRenderer.frameHeight = frameHeight;
         usableLevels = 0;

         for (int level = 0; level < 5; level++) {
            usableLevels++;
            if (Math.max(1, frameWidth >> level + 1) == 1 || Math.max(1, frameHeight >> level + 1) == 1) {
               break;
            }
         }

         if (textures[0] == null || frameWidth > BlurRenderer.allocWidth || frameHeight > BlurRenderer.allocHeight || usableLevels > allocatedLevels) {
            int allocWidth = Math.max(frameWidth, BlurRenderer.allocWidth);
            int allocHeight = Math.max(frameHeight, BlurRenderer.allocHeight);
            release();
            BlurRenderer.allocWidth = allocWidth;
            BlurRenderer.allocHeight = allocHeight;

            for (int level = 0; level < 5; level++) {
               int levelWidth = Math.max(1, allocWidth >> level + 1);
               int levelHeight = Math.max(1, allocHeight >> level + 1);
               textures[level] = RenderSystem.getDevice().createTexture("Skiddy blur " + level, 15, TextureFormat.RGBA8, levelWidth, levelHeight, 1, 1);
               views[level] = RenderSystem.getDevice().createTextureView(textures[level]);
               allocatedLevels++;
               if (levelWidth == 1 || levelHeight == 1) {
                  break;
               }
            }
         }
      }
   }

   private static int levelWidth(int level) {
      return Math.max(1, frameWidth >> level + 1);
   }

   private static int levelHeight(int level) {
      return Math.max(1, frameHeight >> level + 1);
   }

   private static GpuTextureView render(int levels, float strength) {
      Framebuffer framebuffer = MinecraftClient.getInstance().getFramebuffer();
      if (framebuffer != null && framebuffer.textureWidth > 0 && framebuffer.textureHeight > 0) {
         boolean sizeChanged = framebuffer.textureWidth != frameWidth || framebuffer.textureHeight != frameHeight;
         if (!sizeChanged) {
            if (blurredFrame == frame) {
               return result;
            }

            if (System.nanoTime() < retryAt) {
               return null;
            }
         }

         try {
            allocate(framebuffer.textureWidth, framebuffer.textureHeight);
            FullscreenQuad.init();
            GpuBufferSlice transforms = MeshUniformBuffer.write(Renderer3D.projectionMatrix, RenderSystem.getModelViewStack());
            GpuBufferSlice copyData = BlurUniformBuffer.write(
               0.0F,
               0.0F,
               0.0F,
               (float)levelWidth(0) / textures[0].getWidth(0),
               (float)levelHeight(0) / textures[0].getHeight(0),
               1.0F,
               1.0F,
               1.0F / framebuffer.textureWidth,
               1.0F / framebuffer.textureHeight
            );
            pass(RenderPipelines.BLUR_PASSTHROUGH, framebuffer.getColorAttachmentView(), views[0], transforms, copyData);
            int passes = Math.max(0, Math.min(Math.max(1, levels), usableLevels - 1));
            float radius = Float.isFinite(strength) ? Math.max(1.0F, Math.min(4.0F, strength)) : 2.5F;

            for (int level = 0; level < passes; level++) {
               blurPass(RenderPipelines.BLUR_DOWN, level, level + 1, transforms, radius);
            }

            for (int level = passes; level > 0; level--) {
               blurPass(RenderPipelines.BLUR_UP, level, level - 1, transforms, radius);
            }

            blurredFrame = frame;
            retryAt = 0L;
            result = views[0];
            return result;
         } catch (RuntimeException e) {
            release();
            allocHeight = 0;
            allocWidth = 0;
            frameWidth = framebuffer.textureWidth;
            frameHeight = framebuffer.textureHeight;
            retryAt = System.nanoTime() + 5000000000L;
            LOGGER.warn("Backdrop blur failed; using flat surfaces and retrying in five seconds", e);
            return null;
         }
      } else {
         return null;
      }
   }

   private static void blurPass(RenderPipeline pipeline, int from, int to, GpuBufferSlice transforms, float radius) {
      int sourceWidth = textures[from].getWidth(0);
      int sourceHeight = textures[from].getHeight(0);
      GpuBufferSlice blurData = BlurUniformBuffer.write(
         0.5F / textures[to].getWidth(0),
         0.5F / textures[to].getHeight(0),
         radius,
         (float)levelWidth(to) / textures[to].getWidth(0),
         (float)levelHeight(to) / textures[to].getHeight(0),
         (float)levelWidth(from) / sourceWidth,
         (float)levelHeight(from) / sourceHeight,
         1.0F / sourceWidth,
         1.0F / sourceHeight
      );
      pass(pipeline, views[from], views[to], transforms, blurData);
   }

   private static void pass(RenderPipeline pipeline, GpuTextureView source, GpuTextureView target, GpuBufferSlice meshData, GpuBufferSlice blurData) {
      try (RenderPass renderPass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> passLabel(), target, OptionalInt.empty())) {
         renderPass.disableScissor();
         renderPass.setPipeline(pipeline);
         renderPass.setUniform("MeshData", meshData);
         renderPass.setUniform("BlurData", blurData);
         renderPass.bindTexture("u_Texture", source, getSampler());
         renderPass.setVertexBuffer(0, FullscreenQuad.vertices);
         renderPass.setIndexBuffer(FullscreenQuad.indices, IndexType.INT);
         renderPass.drawIndexed(0, 0, 6, 1);
      }
   }

   public static float uvScaleX() {
      return textures[0] == null ? 1.0F : (float)levelWidth(0) / textures[0].getWidth(0);
   }

   public static float uvScaleY() {
      return textures[0] == null ? 1.0F : (float)levelHeight(0) / textures[0].getHeight(0);
   }

   public static float texelWidth() {
      return textures[0] == null ? 0.0F : 1.0F / textures[0].getWidth(0);
   }

   public static float texelHeight() {
      return textures[0] == null ? 0.0F : 1.0F / textures[0].getHeight(0);
   }

   private static void release() {
      result = null;
      blurredFrame = -1L;

      for (int level = 0; level < 5; level++) {
         if (views[level] != null) {
            views[level].close();
         }

         if (textures[level] != null) {
            textures[level].close();
         }

         views[level] = null;
         textures[level] = null;
      }

      allocatedLevels = 0;
   }

   public static void close() {
      release();
      if (flatView != null) {
         flatView.close();
      }

      if (flatTexture != null) {
         flatTexture.close();
      }

      flatView = null;
      flatTexture = null;
      allocHeight = 0;
      allocWidth = 0;
      frameHeight = 0;
      frameWidth = 0;
   }

   private static String passLabel() {
      return "Skiddy backdrop";
   }
}
