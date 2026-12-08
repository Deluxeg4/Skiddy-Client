package dev.skiddy.render.blur;

import com.mojang.blaze3d.buffers.Std140Builder;
import java.nio.ByteBuffer;
import net.minecraft.client.gl.DynamicUniformStorage.Uploadable;

public class BlurPassUniforms implements Uploadable {
   public float halfTexelX;
   public float halfTexelY;
   public float radius;
   public float targetScaleX;
   public float targetScaleY;
   public float sourceScaleX;
   public float sourceScaleY;
   public float sourceTexelX;
   public float sourceTexelY;

   @Override
   public void write(ByteBuffer buffer) {
      Std140Builder.intoBuffer(buffer)
         .putVec2(this.halfTexelX, this.halfTexelY)
         .putFloat(this.radius)
         .putVec2(this.targetScaleX, this.targetScaleY)
         .putVec2(this.sourceScaleX, this.sourceScaleY)
         .putVec2(this.sourceTexelX, this.sourceTexelY);
   }

   @Override
   public boolean equals(Object other) {
      return false;
   }
}
