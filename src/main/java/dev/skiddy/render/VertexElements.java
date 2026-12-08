package dev.skiddy.render;

import com.mojang.blaze3d.vertex.VertexFormatElement;
import com.mojang.blaze3d.vertex.VertexFormatElement.Type;
import com.mojang.blaze3d.vertex.VertexFormatElement.Usage;

public abstract class VertexElements {
   public static final VertexFormatElement POSITION_2D = VertexFormatElement.register(nextFreeId(), 0, Type.FLOAT, Usage.POSITION, 2);
   public static final VertexFormatElement RECT = VertexFormatElement.register(nextFreeId(), 1, Type.FLOAT, Usage.UV, 4);
   public static final VertexFormatElement CORNERS = VertexFormatElement.register(nextFreeId(), 2, Type.FLOAT, Usage.UV, 4);
   public static final VertexFormatElement TINT = VertexFormatElement.register(nextFreeId(), 3, Type.FLOAT, Usage.UV, 4);
   public static final VertexFormatElement OPACITY = VertexFormatElement.register(nextFreeId(), 4, Type.FLOAT, Usage.UV, 1);
   private static final String TOO_MANY_ELEMENTS = "Too many mods registering VertexFormatElements";

   private VertexElements() {
   }

   private static int nextFreeId() {
      int id = 0;

      while (VertexFormatElement.byId(id) != null) {
         if (++id >= 32) {
            throw new RuntimeException("Too many mods registering VertexFormatElements");
         }
      }

      return id;
   }
}
