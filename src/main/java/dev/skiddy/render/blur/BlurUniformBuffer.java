package dev.skiddy.render.blur;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import net.minecraft.client.gl.DynamicUniformStorage;

public class BlurUniformBuffer {
   public static final int SIZE = new Std140SizeCalculator().putVec2().putFloat().putVec2().putVec2().putVec2().get();
   private static final BlurPassUniforms blurPassUniforms = new BlurPassUniforms();
   private static final DynamicUniformStorage<BlurPassUniforms> dynamicUniformStorage = new DynamicUniformStorage<>("Skiddy - Blur UBO", SIZE, 64);

   public static void clear() {
      dynamicUniformStorage.clear();
   }

   public static GpuBufferSlice write(
      float halfTexelX,
      float halfTexelY,
      float radius,
      float targetScaleX,
      float targetScaleY,
      float sourceScaleX,
      float sourceScaleY,
      float sourceTexelX,
      float sourceTexelY
   ) {
      blurPassUniforms.halfTexelX = halfTexelX;
      blurPassUniforms.halfTexelY = halfTexelY;
      blurPassUniforms.radius = radius;
      blurPassUniforms.targetScaleX = targetScaleX;
      blurPassUniforms.targetScaleY = targetScaleY;
      blurPassUniforms.sourceScaleX = sourceScaleX;
      blurPassUniforms.sourceScaleY = sourceScaleY;
      blurPassUniforms.sourceTexelX = sourceTexelX;
      blurPassUniforms.sourceTexelY = sourceTexelY;
      return dynamicUniformStorage.write(blurPassUniforms);
   }
}
