package dev.skiddy.render;

import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

public abstract class VertexFormats {
   public static final VertexFormat POS2 = VertexFormat.builder().add("Position", VertexElements.POSITION_2D).build();
   public static final VertexFormat POS2_COLOR = VertexFormat.builder()
      .add("Position", VertexElements.POSITION_2D)
      .add("Color", VertexFormatElement.COLOR)
      .build();
   public static final VertexFormat POS2_TEXTURE_COLOR = VertexFormat.builder()
      .add("Position", VertexElements.POSITION_2D)
      .add("Texture", VertexFormatElement.UV)
      .add("Color", VertexFormatElement.COLOR)
      .build();
   public static final VertexFormat ROUNDED_RECT = VertexFormat.builder()
      .add("Position", VertexElements.POSITION_2D)
      .add("Rect", VertexElements.RECT)
      .add("Corners", VertexElements.CORNERS)
      .add("Tint", VertexElements.TINT)
      .add("Opacity", VertexElements.OPACITY)
      .build();
   public static final VertexFormat POSITION_TEXTURE_COLOR = VertexFormat.builder()
      .add("Position", VertexFormatElement.POSITION)
      .add("Texture", VertexFormatElement.UV)
      .add("Color", VertexFormatElement.COLOR)
      .build();

   private VertexFormats() {
   }
}
