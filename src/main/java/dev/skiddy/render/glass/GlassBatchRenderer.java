package dev.skiddy.render.glass;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import dev.skiddy.SkiddyClient;
import dev.skiddy.gui.GuiScale;
import dev.skiddy.render.BlurRenderer;
import dev.skiddy.render.MeshBuilder;
import dev.skiddy.render.MeshRenderer;
import dev.skiddy.render.RenderPipelines;
import dev.skiddy.render.VertexFormats;
import dev.skiddy.render.color.Color;
import net.minecraft.client.gl.DynamicUniformStorage;

public class GlassBatchRenderer {
   private static final int UNIFORM_SIZE = new Std140SizeCalculator().putVec4().putVec4().get();
   private static final GlassBatchUniforms glassBatchUniforms = new GlassBatchUniforms();
   private static final DynamicUniformStorage<GlassBatchUniforms> dynamicUniformStorage = new DynamicUniformStorage<>(
      "Skiddy - Glass batch UBO", UNIFORM_SIZE, 64
   );
   private static MeshBuilder meshBuilder;
   private static int count;
   private static double minX;
   private static double minY;
   private static double maxX;
   private static double maxY;
   private static final double[] bounds = new double[256];

   private GlassBatchRenderer() {
   }

   public static void resetUniforms() {
      dynamicUniformStorage.clear();
   }

   public static boolean overlaps(double x1, double y1, double x2, double y2) {
      if (count == 0) {
         return false;
      }

      if (!(x2 < minX) && !(x1 > maxX) && !(y2 < minY) && !(y1 > maxY)) {
         if (count > 64) {
            return true;
         }

         for (int i = 0; i < count * 4; i += 4) {
            if (!(x2 < bounds[i]) && !(x1 > bounds[i + 2]) && !(y2 < bounds[i + 1]) && !(y1 > bounds[i + 3])) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static void add(
      double x1,
      double y1,
      double x2,
      double y2,
      double shape0,
      double shape1,
      double shape2,
      double shape3,
      double expand,
      Color color,
      boolean blur,
      double width,
      float opacity
   ) {
      if (blur && BlurRenderer.blur() == null) {
         blur = false;
      }

      if (meshBuilder == null) {
         meshBuilder = new MeshBuilder(VertexFormats.ROUNDED_RECT, DrawMode.TRIANGLES, 64, 96);
      }

      if (!meshBuilder.isBuilding()) {
         meshBuilder.begin();
      }

      meshBuilder.reserveQuad();
      int steps = (int)Math.max(0L, Math.min(255L, Math.round(width * 64.0))) + (blur ? 256 : 0);
      float extra = Math.max(0.0F, Math.min(1.0F, opacity)) + 10.0F * steps;
      float fx1 = (float)x1;
      float fy1 = (float)y1;
      float fx2 = (float)x2;
      float fy2 = (float)y2;
      float fShape0 = (float)shape0;
      float fShape1 = (float)shape1;
      float fShape2 = (float)shape2;
      float fShape3 = (float)shape3;
      float red = color.r / 255.0F;
      float green = color.g / 255.0F;
      float blue = color.b / 255.0F;
      float alpha = color.a / 255.0F;
      double left = x1 - expand;
      double top = y1 - expand;
      double right = x2 + expand;
      double bottom = y2 + expand;
      int topLeft = putVertex(left, top, fx1, fy1, fx2, fy2, fShape0, fShape1, fShape2, fShape3, red, green, blue, alpha, extra);
      int bottomLeft = putVertex(left, bottom, fx1, fy1, fx2, fy2, fShape0, fShape1, fShape2, fShape3, red, green, blue, alpha, extra);
      int bottomRight = putVertex(right, bottom, fx1, fy1, fx2, fy2, fShape0, fShape1, fShape2, fShape3, red, green, blue, alpha, extra);
      int topRight = putVertex(right, top, fx1, fy1, fx2, fy2, fShape0, fShape1, fShape2, fShape3, red, green, blue, alpha, extra);
      meshBuilder.quad(topLeft, bottomLeft, bottomRight, topRight);
      if (count < 64) {
         int index = count * 4;
         bounds[index] = left;
         bounds[index + 1] = top;
         bounds[index + 2] = right;
         bounds[index + 3] = bottom;
      }

      if (count++ == 0) {
         minX = left;
         minY = top;
         maxX = right;
         maxY = bottom;
      } else {
         if (left < minX) {
            minX = left;
         }

         if (top < minY) {
            minY = top;
         }

         if (right > maxX) {
            maxX = right;
         }

         if (bottom > maxY) {
            maxY = bottom;
         }
      }
   }

   private static int putVertex(
      double x,
      double y,
      float x1,
      float y1,
      float x2,
      float y2,
      float shape0,
      float shape1,
      float shape2,
      float shape3,
      float red,
      float green,
      float blue,
      float alpha,
      float extra
   ) {
      return meshBuilder.vec2(x, y).float4(x1, y1, x2, y2).float4(shape0, shape1, shape2, shape3).float4(red, green, blue, alpha).float1(extra).next();
   }

   public static void flush() {
      if (count != 0) {
         count = 0;
         GpuTextureView blurTexture = BlurRenderer.getResult();
         if (blurTexture == null) {
            blurTexture = BlurRenderer.flatFallback();
         }

         double scale = GuiScale.pixelScale();
         glassBatchUniforms.screenWidth = (float)(SkiddyClient.minecraftClient.getFramebuffer().textureWidth / scale);
         glassBatchUniforms.screenHeight = (float)(SkiddyClient.minecraftClient.getFramebuffer().textureHeight / scale);
         glassBatchUniforms.uvScaleX = BlurRenderer.uvScaleX();
         glassBatchUniforms.uvScaleY = BlurRenderer.uvScaleY();
         glassBatchUniforms.texelWidth = BlurRenderer.texelWidth();
         glassBatchUniforms.texelHeight = BlurRenderer.texelHeight();
         GpuBufferSlice uniforms = dynamicUniformStorage.write(glassBatchUniforms);
         MeshRenderer.begin()
            .attachments(SkiddyClient.minecraftClient.getFramebuffer())
            .pipeline(RenderPipelines.ROUNDED_GLASS_BATCH)
            .mesh(meshBuilder)
            .uniform("GlassBatchData", uniforms)
            .sampler("u_BlurTex", blurTexture, BlurRenderer.getSampler())
            .end();
      }
   }
}
