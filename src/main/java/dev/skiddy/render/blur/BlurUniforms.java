package dev.skiddy.render.blur;

import com.mojang.blaze3d.buffers.Std140Builder;
import java.nio.ByteBuffer;
import net.minecraft.client.gl.DynamicUniformStorage.Uploadable;

public class BlurUniforms implements Uploadable {
   public float x1;
   public float y1;
   public float x2;
   public float y2;
   public float radiusTopLeft;
   public float radiusTopRight;
   public float radiusBottomLeft;
   public float radiusBottomRight;
   public float screenWidth;
   public float screenHeight;
   public float opacity;

   @Override
   public void write(ByteBuffer buffer) {
      Std140Builder.intoBuffer(buffer)
         .putVec4(this.x1, this.y1, this.x2, this.y2)
         .putVec4(this.radiusTopLeft, this.radiusTopRight, this.radiusBottomLeft, this.radiusBottomRight)
         .putVec4(this.screenWidth, this.screenHeight, this.opacity, 0.0F);
   }

   @Override
   public boolean equals(Object other) {
      return false;
   }
}
