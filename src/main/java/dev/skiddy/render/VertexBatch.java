package dev.skiddy.render;

import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import dev.skiddy.SkiddyClient;
import dev.skiddy.render.color.Color;

public class VertexBatch {
   private static MeshBuilder meshBuilder;
   private static int count;
   private static double minX;
   private static double minY;
   private static double maxX;
   private static double maxY;
   private static final double[] bounds = new double[256];

   private VertexBatch() {
   }

   public static boolean overlaps(double x1, double y1, double x2, double y2) {
      if (count == 0) {
         return false;
      }

      if (x2 < x1) {
         double swap = x1;
         x1 = x2;
         x2 = swap;
      }

      if (y2 < y1) {
         double swap = y1;
         y1 = y2;
         y2 = swap;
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

   public static void fillRoundedRect(
      double x1, double y1, double x2, double y2, double shape0, double shape1, double shape2, double shape3, double expand, Color color, float extra
   ) {
      fillGradientRoundedRect(x1, y1, x2, y2, shape0, shape1, shape2, shape3, expand, color, color, extra);
   }

   public static void drawRoundedOutline(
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
      float alpha,
      double width
   ) {
      int steps = (int)Math.max(1L, Math.min(4096L, Math.round(width * 64.0)));
      fillGradientRoundedRect(x1, y1, x2, y2, shape0, shape1, shape2, shape3, expand, color, color, Math.min(1.0F, alpha) + 10.0F * steps);
   }

   public static void fillGradientRoundedRect(
      double x1,
      double y1,
      double x2,
      double y2,
      double shape0,
      double shape1,
      double shape2,
      double shape3,
      double expand,
      Color startColor,
      Color endColor,
      float extra
   ) {
      if (meshBuilder == null) {
         meshBuilder = new MeshBuilder(VertexFormats.ROUNDED_RECT, DrawMode.TRIANGLES, 256, 384);
      }

      if (!meshBuilder.isBuilding()) {
         meshBuilder.begin();
      }

      meshBuilder.reserveQuad();
      float fx1 = (float)x1;
      float fy1 = (float)y1;
      float fx2 = (float)x2;
      float fy2 = (float)y2;
      float fShape0 = (float)shape0;
      float fShape1 = (float)shape1;
      float fShape2 = (float)shape2;
      float fShape3 = (float)shape3;
      float startR = startColor.r / 255.0F;
      float startG = startColor.g / 255.0F;
      float startB = startColor.b / 255.0F;
      float startA = startColor.a / 255.0F;
      float endR = endColor.r / 255.0F;
      float endG = endColor.g / 255.0F;
      float endB = endColor.b / 255.0F;
      float endA = endColor.a / 255.0F;
      double left = x1 - expand;
      double top = y1 - expand;
      double right = x2 + expand;
      double bottom = y2 + expand;
      int topLeft = putVertex(left, top, fx1, fy1, fx2, fy2, fShape0, fShape1, fShape2, fShape3, startR, startG, startB, startA, extra);
      int bottomLeft = putVertex(left, bottom, fx1, fy1, fx2, fy2, fShape0, fShape1, fShape2, fShape3, startR, startG, startB, startA, extra);
      int bottomRight = putVertex(right, bottom, fx1, fy1, fx2, fy2, fShape0, fShape1, fShape2, fShape3, endR, endG, endB, endA, extra);
      int topRight = putVertex(right, top, fx1, fy1, fx2, fy2, fShape0, fShape1, fShape2, fShape3, endR, endG, endB, endA, extra);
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
         MeshRenderer.begin().attachments(SkiddyClient.minecraftClient.getFramebuffer()).pipeline(RenderPipelines.ROUNDED_SOLID_BATCH).mesh(meshBuilder).end();
      }
   }
}
