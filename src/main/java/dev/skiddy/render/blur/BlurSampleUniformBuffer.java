package dev.skiddy.render.blur;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import net.minecraft.client.gl.DynamicUniformStorage;

public class BlurSampleUniformBuffer {
   public static final int SIZE = new Std140SizeCalculator().putVec4().putVec4().putVec4().get();
   private static final BlurUniforms blurUniforms = new BlurUniforms();
   private static final DynamicUniformStorage<BlurUniforms> dynamicUniformStorage = new DynamicUniformStorage<>("Skiddy - BlurSample UBO", SIZE, 256);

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
      float screenWidth,
      float screenHeight,
      float opacity
   ) {
      blurUniforms.x1 = x1;
      blurUniforms.y1 = y1;
      blurUniforms.x2 = x2;
      blurUniforms.y2 = y2;
      blurUniforms.radiusTopLeft = radiusTopLeft;
      blurUniforms.radiusTopRight = radiusTopRight;
      blurUniforms.radiusBottomLeft = radiusBottomLeft;
      blurUniforms.radiusBottomRight = radiusBottomRight;
      blurUniforms.screenWidth = screenWidth;
      blurUniforms.screenHeight = screenHeight;
      blurUniforms.opacity = opacity;
      return dynamicUniformStorage.write(blurUniforms);
   }
}
