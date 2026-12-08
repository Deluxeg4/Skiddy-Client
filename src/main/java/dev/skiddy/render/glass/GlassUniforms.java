package dev.skiddy.render.glass;

import com.mojang.blaze3d.buffers.Std140Builder;
import dev.skiddy.render.color.Color;
import java.nio.ByteBuffer;
import net.minecraft.client.gl.DynamicUniformStorage.Uploadable;

public class GlassUniforms implements Uploadable {
   public float x1;
   public float y1;
   public float x2;
   public float y2;
   public float radiusTopLeft;
   public float radiusTopRight;
   public float radiusBottomLeft;
   public float radiusBottomRight;
   public Color fill;
   public Color border;
   public Color highlight;
   public float borderWidth;
   public float screenWidth;
   public float screenHeight;
   public float blur;
   public float opacity;
   public float softness;
   public float uvScaleX;
   public float uvScaleY;
   public float texelWidth;
   public float texelHeight;

   @Override
   public void write(ByteBuffer buffer) {
      Std140Builder.intoBuffer(buffer)
         .putVec4(this.x1, this.y1, this.x2, this.y2)
         .putVec4(this.radiusTopLeft, this.radiusTopRight, this.radiusBottomLeft, this.radiusBottomRight)
         .putVec4(this.fill.r / 255.0F, this.fill.g / 255.0F, this.fill.b / 255.0F, this.fill.a / 255.0F)
         .putVec4(this.border.r / 255.0F, this.border.g / 255.0F, this.border.b / 255.0F, this.border.a / 255.0F)
         .putVec4(this.highlight.r / 255.0F, this.highlight.g / 255.0F, this.highlight.b / 255.0F, this.highlight.a / 255.0F)
         .putVec4(this.borderWidth, this.screenWidth, this.screenHeight, this.blur)
         .putVec4(this.opacity, this.softness, 0.0F, 0.0F)
         .putVec4(this.uvScaleX, this.uvScaleY, this.texelWidth, this.texelHeight);
   }

   @Override
   public boolean equals(Object other) {
      return false;
   }
}
