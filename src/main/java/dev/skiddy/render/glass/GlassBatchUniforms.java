package dev.skiddy.render.glass;

import com.mojang.blaze3d.buffers.Std140Builder;
import java.nio.ByteBuffer;
import net.minecraft.client.gl.DynamicUniformStorage.Uploadable;

public class GlassBatchUniforms implements Uploadable {
   public float screenWidth;
   public float screenHeight;
   public float uvScaleX;
   public float uvScaleY;
   public float texelWidth;
   public float texelHeight;

   @Override
   public void write(ByteBuffer buffer) {
      Std140Builder.intoBuffer(buffer)
         .putVec4(this.screenWidth, this.screenHeight, 0.0F, 0.0F)
         .putVec4(this.uvScaleX, this.uvScaleY, this.texelWidth, this.texelHeight);
   }

   @Override
   public boolean equals(Object other) {
      return false;
   }
}
