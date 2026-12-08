package dev.skiddy.render.glass;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import dev.skiddy.render.BlurRenderer;
import dev.skiddy.render.color.Color;
import net.minecraft.client.gl.DynamicUniformStorage;

public class GlassUniformBuffer {
   public static final int SIZE = new Std140SizeCalculator().putVec4().putVec4().putVec4().putVec4().putVec4().putVec4().putVec4().putVec4().get();
   private static final GlassUniforms glassUniforms = new GlassUniforms();
   private static final DynamicUniformStorage<GlassUniforms> dynamicUniformStorage = new DynamicUniformStorage<>("Skiddy - Glass UBO", SIZE, 256);

   public static void clear() {
      dynamicUniformStorage.clear();
   }

   public static GpuBufferSlice write(
      float x1,
      float y1,
      float x2,
      float y2,
      float radiusTopLeft,
      float radiusTopRight,
      float radiusBottomLeft,
      float radiusBottomRight,
      Color fill,
      Color border,
      Color highlight,
      float borderWidth,
      float screenWidth,
      float screenHeight,
      boolean flag,
      float opacity,
      float softness
   ) {
      glassUniforms.opacity = opacity;
      glassUniforms.softness = softness;
      glassUniforms.uvScaleX = BlurRenderer.uvScaleX();
      glassUniforms.uvScaleY = BlurRenderer.uvScaleY();
      glassUniforms.texelWidth = BlurRenderer.texelWidth();
      glassUniforms.texelHeight = BlurRenderer.texelHeight();
      glassUniforms.x1 = x1;
      glassUniforms.y1 = y1;
      glassUniforms.x2 = x2;
      glassUniforms.y2 = y2;
      glassUniforms.radiusTopLeft = radiusTopLeft;
      glassUniforms.radiusTopRight = radiusTopRight;
      glassUniforms.radiusBottomLeft = radiusBottomLeft;
      glassUniforms.radiusBottomRight = radiusBottomRight;
      glassUniforms.fill = fill;
      glassUniforms.border = border;
      glassUniforms.highlight = highlight;
      glassUniforms.borderWidth = borderWidth;
      glassUniforms.screenWidth = screenWidth;
      glassUniforms.screenHeight = screenHeight;
      glassUniforms.blur = flag ? 1.0F : 0.0F;
      return dynamicUniformStorage.write(glassUniforms);
   }
}
