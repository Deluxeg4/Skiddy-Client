package dev.skiddy.render;

import com.mojang.blaze3d.textures.GpuTextureView;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.glass.GlassBatchRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.GpuSampler;
import net.minecraft.util.math.MathHelper;

public class Renderer2D {
   public static Renderer2D COLORED;
   public static Renderer2D TEXTURED;
   private static final Color SCRATCH = new Color();
   private static final Color SCRATCH_EDGE = new Color();
   public final MeshBuilder mesh;
   public final MeshBuilder lines;
   private final boolean textured;
   private int batchDepth;
   private int vertexCount;
   private double minX;
   private double minY;
   private double maxX;
   private double maxY;

   public Renderer2D(boolean textured) {
      this.textured = textured;
      this.mesh = new MeshBuilder(textured ? RenderPipelines.UI_TEXTURED : RenderPipelines.UI_COLORED);
      this.lines = new MeshBuilder(RenderPipelines.UI_COLORED_LINES);
   }

   public static void init() {
      COLORED = new Renderer2D(false);
      TEXTURED = new Renderer2D(true);
   }

   public static void fillBox(double x1, double y1, double x2, double y2, int argb) {
      if (Color.alpha(argb) != 0) {
         int red = Color.red(argb);
         int green = Color.green(argb);
         int blue = Color.blue(argb);
         int alpha = Color.alpha(argb);
         Color color = SCRATCH.set(red, green, blue, alpha);
         boolean wasBatching = COLORED.isBatching();
         if (!wasBatching) {
            COLORED.begin();
         }

         COLORED.rect(x1, y1, x2 - x1, y2 - y1, color);
         if (!wasBatching) {
            COLORED.draw();
         }
      }
   }

   public static void fillBox(double x1, double y1, double x2, double y2, Color color) {
      int argb = color.getPacked();
      fillBox(x1, y1, x2, y2, argb);
   }

   public static void fillRoundedRect(Color color, double x1, double y1, double x2, double y2, double radius) {
      fillRoundedRect(color, x1, y1, x2, y2, radius, radius, radius, radius);
   }

   public static void fillRoundedRect(
      Color color,
      double left,
      double top,
      double right,
      double bottom,
      double topLeftRadius,
      double topRightRadius,
      double bottomLeftRadius,
      double bottomRightRadius
   ) {
      if (color.a != 0) {
         if (right < left) {
            double swap = left;
            left = right;
            right = swap;
         }

         if (bottom < top) {
            double swap = top;
            top = bottom;
            bottom = swap;
         }

         double width = right - left;
         double height = bottom - top;
         if (!(width <= 0.0)) {
            if (!(height <= 0.0)) {
               double maxRadius = Math.min(width, height) / 2.0;
               double topLeft = clampRadius(topLeftRadius, maxRadius);
               double topRight = clampRadius(topRightRadius, maxRadius);
               double bottomLeft = clampRadius(bottomLeftRadius, maxRadius);
               double bottomRight = clampRadius(bottomRightRadius, maxRadius);
               Color fill = SCRATCH.set(color.r, color.g, color.b, color.a);
               Color edge = SCRATCH_EDGE.set(color.r, color.g, color.b, color.a);
               int alpha = color.a;
               int firstRow = (int)Math.floor(top);
               int lastRow = (int)Math.ceil(bottom);
               double innerTop = top + Math.max(topLeft, topRight);
               double innerBottom = bottom - Math.max(bottomLeft, bottomRight);
               boolean wasBatching = COLORED.isBatching();
               if (!wasBatching) {
                  COLORED.begin();
               }

               int innerFirstRow = Math.max(firstRow, (int)Math.ceil(top + Math.max(topLeft, topRight)));
               int innerLastRow = Math.min(lastRow, (int)Math.floor(bottom - Math.max(bottomLeft, bottomRight)));
               if (innerLastRow > innerFirstRow) {
                  double innerLeft = Math.ceil(left);
                  double innerRight = Math.floor(right);
                  double innerHeight = innerLastRow - innerFirstRow;
                  if (innerRight > innerLeft) {
                     COLORED.rect(innerLeft, innerFirstRow, innerRight - innerLeft, innerHeight, fill);
                  }

                  if (innerLeft > left) {
                     edge.a = (int)(alpha * (innerLeft - left));
                     COLORED.rect(innerLeft - 1.0, innerFirstRow, 1.0, innerHeight, edge);
                  }

                  if (right > innerRight) {
                     edge.a = (int)(alpha * (right - innerRight));
                     COLORED.rect(innerRight, innerFirstRow, 1.0, innerHeight, edge);
                  }
               }

               for (int row = firstRow; row < lastRow; row++) {
                  if (row >= innerFirstRow && row < innerLastRow) {
                     row = innerLastRow - 1;
                  } else {
                     double y = row + 0.5;
                     fill.a = (int)(alpha * MathHelper.clamp(Math.min(y - top, bottom - y) + 0.5, 0.0, 1.0));
                     double leftX = leftEdgeAt(left, top, bottom, y, topLeft, bottomLeft);
                     double rightX = rightEdgeAt(right, top, bottom, y, topRight, bottomRight);
                     if (!(rightX <= leftX)) {
                        if (!(y < innerTop) && !(y > innerBottom)) {
                           int spanStart = (int)Math.ceil(leftX);
                           int spanEnd = (int)Math.floor(rightX);
                           double leftFraction = spanStart - leftX;
                           if (leftFraction > 0.01 && leftFraction < 0.99) {
                              edge.a = (int)(color.a * leftFraction);
                              COLORED.rect(spanStart - 1, row, 1.0, 1.0, edge);
                           }

                           if (spanEnd > spanStart) {
                              COLORED.rect(spanStart, row, spanEnd - spanStart, 1.0, fill);
                           }

                           double rightFraction = rightX - spanEnd;
                           if (rightFraction > 0.01 && rightFraction < 0.99) {
                              edge.a = (int)(color.a * rightFraction);
                              COLORED.rect(spanEnd, row, 1.0, 1.0, edge);
                           }
                        } else {
                           int leftStart = (int)Math.floor(leftX) - 1;
                           int leftEnd = (int)Math.ceil(leftX) + 2;
                           int rightEnd = (int)Math.ceil(rightX) + 1;
                           int rightStart = (int)Math.floor(rightX) - 2;
                           if (rightStart > leftEnd) {
                              fillEdgePixels(
                                 leftStart, leftEnd, row, y, left, top, right, bottom, topLeft, topRight, bottomLeft, bottomRight, alpha, fill, edge
                              );
                              COLORED.rect(leftEnd, row, rightStart - leftEnd, 1.0, fill);
                              fillEdgePixels(
                                 rightStart, rightEnd, row, y, left, top, right, bottom, topLeft, topRight, bottomLeft, bottomRight, alpha, fill, edge
                              );
                           } else {
                              fillEdgePixels(
                                 leftStart, rightEnd, row, y, left, top, right, bottom, topLeft, topRight, bottomLeft, bottomRight, alpha, fill, edge
                              );
                           }
                        }
                     }
                  }
               }

               if (!wasBatching) {
                  COLORED.draw();
               }
            }
         }
      }
   }

   private static void fillEdgePixels(
      int startX,
      int endX,
      int row,
      double y,
      double left,
      double top,
      double right,
      double bottom,
      double topLeft,
      double topRight,
      double bottomLeft,
      double bottomRight,
      int alpha,
      Color fill,
      Color edge
   ) {
      for (int x = startX; x < endX; x++) {
         double coverage = (
               roundedRectDistance(x + 0.25, y - 0.25, left, top, right, bottom, topLeft, topRight, bottomLeft, bottomRight)
                  + roundedRectDistance(x + 0.75, y - 0.25, left, top, right, bottom, topLeft, topRight, bottomLeft, bottomRight)
                  + roundedRectDistance(x + 0.25, y + 0.25, left, top, right, bottom, topLeft, topRight, bottomLeft, bottomRight)
                  + roundedRectDistance(x + 0.75, y + 0.25, left, top, right, bottom, topLeft, topRight, bottomLeft, bottomRight)
            )
            * 0.25;
         if (!(coverage <= 0.004)) {
            if (coverage >= 0.996) {
               COLORED.rect(x, row, 1.0, 1.0, fill);
            } else {
               edge.a = (int)(alpha * coverage);
               COLORED.rect(x, row, 1.0, 1.0, edge);
            }
         }
      }
   }

   private static double roundedRectDistance(
      double px, double py, double left, double top, double right, double bottom, double topLeft, double topRight, double bottomLeft, double bottomRight
   ) {
      double halfWidth = (right - left) * 0.5;
      double halfHeight = (bottom - top) * 0.5;
      double dx = px - (left + halfWidth);
      double dy = py - (top + halfHeight);
      double radius = dx < 0.0 ? (dy < 0.0 ? topLeft : bottomLeft) : (dy < 0.0 ? topRight : bottomRight);
      double qx = Math.abs(dx) - (halfWidth - radius);
      double qy = Math.abs(dy) - (halfHeight - radius);
      double outsideX = Math.max(qx, 0.0);
      double outsideY = Math.max(qy, 0.0);
      double distance = Math.sqrt(outsideX * outsideX + outsideY * outsideY) + Math.min(Math.max(qx, qy), 0.0) - radius;
      return MathHelper.clamp(0.5 - distance, 0.0, 1.0);
   }

   public static void drawRoundedOutline(
      Color color,
      double x1,
      double y1,
      double x2,
      double y2,
      double topLeftRadius,
      double topRightRadius,
      double bottomLeftRadius,
      double bottomRightRadius,
      double thickness
   ) {
      if (color.a != 0) {
         if (!(thickness <= 0.0)) {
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

            double width = x2 - x1;
            double height = y2 - y1;
            if (!(width <= 0.0)) {
               if (!(height <= 0.0)) {
                  double border = Math.min(thickness, Math.min(width, height) / 2.0);
                  double maxRadius = Math.min(width, height) / 2.0;
                  double topLeft = clampRadius(topLeftRadius, maxRadius);
                  double topRight = clampRadius(topRightRadius, maxRadius);
                  double bottomLeft = clampRadius(bottomLeftRadius, maxRadius);
                  double bottomRight = clampRadius(bottomRightRadius, maxRadius);
                  double innerX1 = x1 + border;
                  double innerY1 = y1 + border;
                  double innerX2 = x2 - border;
                  double innerY2 = y2 - border;
                  if (!(innerX2 <= innerX1) && !(innerY2 <= innerY1)) {
                     double innerTopLeft = Math.max(0.0, topLeft - border);
                     double innerTopRight = Math.max(0.0, topRight - border);
                     double innerBottomLeft = Math.max(0.0, bottomLeft - border);
                     double innerBottomRight = Math.max(0.0, bottomRight - border);
                     Color fill = SCRATCH.set(color.r, color.g, color.b, color.a);
                     Color edge = SCRATCH_EDGE.set(color.r, color.g, color.b, color.a);
                     int firstRow = (int)Math.ceil(y1);
                     int lastRow = (int)Math.floor(y2);
                     int innerFirstRow = (int)Math.ceil(innerY1);
                     int innerLastRow = (int)Math.floor(innerY2);
                     boolean wasBatching = COLORED.isBatching();
                     if (!wasBatching) {
                        COLORED.begin();
                     }

                     for (int row = firstRow; row < lastRow; row++) {
                        double y = row + 0.5;
                        double outerLeft = leftEdgeAt(x1, y1, y2, y, topLeft, bottomLeft);
                        double outerRight = rightEdgeAt(x2, y1, y2, y, topRight, bottomRight);
                        if (!(outerRight <= outerLeft)) {
                           int outerStart = (int)Math.ceil(outerLeft);
                           int outerEnd = (int)Math.floor(outerRight);
                           double leftFraction = outerStart - outerLeft;
                           double rightFraction = outerRight - outerEnd;
                           if (row >= innerFirstRow && row < innerLastRow) {
                              double innerLeft = leftEdgeAt(innerX1, innerY1, innerY2, y, innerTopLeft, innerBottomLeft);
                              double innerRight = rightEdgeAt(innerX2, innerY1, innerY2, y, innerTopRight, innerBottomRight);
                              int innerLeftPixel = (int)Math.floor(innerLeft);
                              int innerRightPixel = (int)Math.ceil(innerRight);
                              double innerLeftFraction = innerLeft - innerLeftPixel;
                              double innerRightFraction = innerRightPixel - innerRight;
                              if (leftFraction > 0.01 && leftFraction < 0.99) {
                                 edge.a = (int)(color.a * leftFraction);
                                 COLORED.rect(outerStart - 1, row, 1.0, 1.0, edge);
                              }

                              int leftSegmentEnd = Math.min(innerLeftPixel, outerEnd);
                              if (leftSegmentEnd > outerStart) {
                                 COLORED.rect(outerStart, row, leftSegmentEnd - outerStart, 1.0, fill);
                              }

                              if (innerLeftFraction > 0.01 && innerLeftFraction < 0.99 && innerLeftPixel >= outerStart && innerLeftPixel < outerEnd) {
                                 edge.a = (int)(color.a * innerLeftFraction);
                                 COLORED.rect(innerLeftPixel, row, 1.0, 1.0, edge);
                              }

                              if (innerRightFraction > 0.01 && innerRightFraction < 0.99 && innerRightPixel - 1 >= outerStart && innerRightPixel - 1 < outerEnd
                                 )
                               {
                                 edge.a = (int)(color.a * innerRightFraction);
                                 COLORED.rect(innerRightPixel - 1, row, 1.0, 1.0, edge);
                              }

                              int rightSegmentStart = Math.max(innerRightPixel, outerStart);
                              if (outerEnd > rightSegmentStart) {
                                 COLORED.rect(rightSegmentStart, row, outerEnd - rightSegmentStart, 1.0, fill);
                              }

                              if (rightFraction > 0.01 && rightFraction < 0.99) {
                                 edge.a = (int)(color.a * rightFraction);
                                 COLORED.rect(outerEnd, row, 1.0, 1.0, edge);
                              }
                           } else {
                              if (leftFraction > 0.01 && leftFraction < 0.99) {
                                 edge.a = (int)(color.a * leftFraction);
                                 COLORED.rect(outerStart - 1, row, 1.0, 1.0, edge);
                              }

                              if (outerEnd > outerStart) {
                                 COLORED.rect(outerStart, row, outerEnd - outerStart, 1.0, fill);
                              }

                              if (rightFraction > 0.01 && rightFraction < 0.99) {
                                 edge.a = (int)(color.a * rightFraction);
                                 COLORED.rect(outerEnd, row, 1.0, 1.0, edge);
                              }
                           }
                        }
                     }

                     if (!wasBatching) {
                        COLORED.draw();
                     }
                  } else {
                     fillRoundedRect(color, x1, y1, x2, y2, topLeft, topRight, bottomLeft, bottomRight);
                  }
               }
            }
         }
      }
   }

   public static void fillCircle(Color color, double centerX, double centerY, double radius) {
      if (!(radius <= 0.0) && Double.isFinite(radius)) {
         fillRoundedRect(color, centerX - radius, centerY - radius, centerX + radius, centerY + radius, radius);
      }
   }

   public static void fillRoundedRect(
      int argb, double x1, double y1, double x2, double y2, double topLeftRadius, double topRightRadius, double bottomLeftRadius, double bottomRightRadius
   ) {
      fillRoundedRect(SCRATCH.setPacked(argb), x1, y1, x2, y2, topLeftRadius, topRightRadius, bottomLeftRadius, bottomRightRadius);
   }

   public static void fillCircle(int argb, double centerX, double centerY, double radius) {
      if (!(radius <= 0.0) && Double.isFinite(radius)) {
         fillRoundedRect(SCRATCH.setPacked(argb), centerX - radius, centerY - radius, centerX + radius, centerY + radius, radius);
      }
   }

   private static double leftEdgeAt(double x, double top, double bottom, double y, double topRadius, double bottomRadius) {
      if (topRadius > 0.0 && y < top + topRadius) {
         double centerX = x + topRadius;
         double centerY = top + topRadius;
         double dy = y - centerY;
         double dx = Math.sqrt(Math.max(0.0, topRadius * topRadius - dy * dy));
         return centerX - dx;
      } else if (bottomRadius > 0.0 && y > bottom - bottomRadius) {
         double centerX = x + bottomRadius;
         double centerY = bottom - bottomRadius;
         double dy = y - centerY;
         double dx = Math.sqrt(Math.max(0.0, bottomRadius * bottomRadius - dy * dy));
         return centerX - dx;
      } else {
         return x;
      }
   }

   private static double rightEdgeAt(double x, double top, double bottom, double y, double topRadius, double bottomRadius) {
      if (topRadius > 0.0 && y < top + topRadius) {
         double centerX = x - topRadius;
         double centerY = top + topRadius;
         double dy = y - centerY;
         double dx = Math.sqrt(Math.max(0.0, topRadius * topRadius - dy * dy));
         return centerX + dx;
      } else if (bottomRadius > 0.0 && y > bottom - bottomRadius) {
         double centerX = x - bottomRadius;
         double centerY = bottom - bottomRadius;
         double dy = y - centerY;
         double dx = Math.sqrt(Math.max(0.0, bottomRadius * bottomRadius - dy * dy));
         return centerX + dx;
      } else {
         return x;
      }
   }

   private static double clampRadius(double radius, double max) {
      return Double.isNaN(radius) ? 0.0 : MathHelper.clamp(radius, 0.0, max);
   }

   public void setAlpha(double alpha) {
      this.mesh.alpha = alpha;
   }

   public void begin() {
      this.mesh.begin();
      this.lines.begin();
      this.vertexCount = 0;
   }

   private void extendBounds(double x, double y) {
      if (this.vertexCount++ == 0) {
         this.maxX = x;
         this.minX = x;
         this.maxY = y;
         this.minY = y;
      } else {
         if (x < this.minX) {
            this.minX = x;
         } else if (x > this.maxX) {
            this.maxX = x;
         }

         if (y < this.minY) {
            this.minY = y;
         } else if (y > this.maxY) {
            this.maxY = y;
         }
      }
   }

   public void flush() {
      if (this.batchDepth != 0) {
         if (this == COLORED) {
            GlassBatchRenderer.flush();
         }

         if (this.vertexCount > 0) {
            this.draw();
            this.begin();
         }

         if (this == COLORED) {
            VertexBatch.flush();
         }
      }
   }

   public void flushIfOverlapping(double x1, double y1, double x2, double y2) {
      if (this.batchDepth != 0) {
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

         boolean overlaps = this.vertexCount > 0 && !(x2 < this.minX) && !(x1 > this.maxX) && !(y2 < this.minY) && !(y1 > this.maxY);
         if (overlaps || this == COLORED && (VertexBatch.overlaps(x1, y1, x2, y2) || GlassBatchRenderer.overlaps(x1, y1, x2, y2))) {
            this.flush();
         }
      }
   }

   public void flushIfOverlappingShapes(double x1, double y1, double x2, double y2) {
      if (this.batchDepth != 0) {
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

         boolean overlaps = this.vertexCount > 0 && !(x2 < this.minX) && !(x1 > this.maxX) && !(y2 < this.minY) && !(y1 > this.maxY);
         if (overlaps || this == COLORED && VertexBatch.overlaps(x1, y1, x2, y2)) {
            this.flush();
         }
      }
   }

   private void flushIfShapesOverlap(double x1, double y1, double x2, double y2) {
      if (this == COLORED && VertexBatch.overlaps(x1, y1, x2, y2)) {
         this.flush();
      }
   }

   public void endMeshes() {
      this.mesh.end();
      this.lines.end();
   }

   public void beginBatch() {
      if (this.batchDepth++ == 0) {
         this.begin();
      }
   }

   public void endBatch() {
      if (this.batchDepth != 0) {
         if (--this.batchDepth == 0) {
            if (this == COLORED) {
               GlassBatchRenderer.flush();
            }

            this.draw();
            if (this == COLORED) {
               VertexBatch.flush();
            }
         }
      }
   }

   public boolean isBatching() {
      return this.batchDepth > 0;
   }

   public void draw() {
      this.draw(null, null, null);
   }

   public void flushTextured(GpuTextureView texture, GpuSampler sampler) {
      if (!this.textured) {
         throw new IllegalStateException("Tried to render with a texture with a non-textured Renderer2D");
      }

      this.draw("u_Texture", texture, sampler);
   }

   public void draw(String samplerName, GpuTextureView texture, GpuSampler sampler) {
      if (this.lines.isBuilding()) {
         this.lines.end();
      }

      if (this.mesh.isBuilding()) {
         this.mesh.end();
      }

      MeshRenderer.begin().attachments(MinecraftClient.getInstance().getFramebuffer()).pipeline(RenderPipelines.UI_COLORED_LINES).mesh(this.lines).end();
      MeshRenderer.begin()
         .attachments(MinecraftClient.getInstance().getFramebuffer())
         .pipeline(this.textured ? RenderPipelines.UI_TEXTURED : RenderPipelines.UI_COLORED)
         .mesh(this.mesh)
         .sampler(samplerName, texture, sampler)
         .end();
   }

   public void triangle(double x1, double y1, double x2, double y2, double x3, double y3, Color color) {
      this.flushIfShapesOverlap(Math.min(x1, Math.min(x2, x3)), Math.min(y1, Math.min(y2, y3)), Math.max(x1, Math.max(x2, x3)), Math.max(y1, Math.max(y2, y3)));
      this.mesh.reserveTriangle();
      this.extendBounds(x1, y1);
      this.extendBounds(x2, y2);
      this.extendBounds(x3, y3);
      int first = this.mesh.vec2(x1, y1).color(color).next();
      int second = this.mesh.vec2(x2, y2).color(color).next();
      int third = this.mesh.vec2(x3, y3).color(color).next();
      this.mesh.triangle(first, second, third);
   }

   public void line(double x1, double y1, double x2, double y2, Color color) {
      this.flushIfShapesOverlap(x1, y1, x2, y2);
      this.lines.reserveLine();
      this.extendBounds(x1, y1);
      this.extendBounds(x2, y2);
      int start = this.lines.vec2(x1, y1).color(color).next();
      int end = this.lines.vec2(x2, y2).color(color).next();
      this.lines.line(start, end);
   }

   public void rectOutline(double x, double y, double width, double height, Color color) {
      this.flushIfShapesOverlap(x, y, x + width, y + height);
      this.lines.reserve(4, 8);
      this.extendBounds(x, y);
      this.extendBounds(x + width, y + height);
      int topLeft = this.lines.vec2(x, y).color(color).next();
      int bottomLeft = this.lines.vec2(x, y + height).color(color).next();
      int bottomRight = this.lines.vec2(x + width, y + height).color(color).next();
      int topRight = this.lines.vec2(x + width, y).color(color).next();
      this.lines.line(topLeft, bottomLeft);
      this.lines.line(bottomLeft, bottomRight);
      this.lines.line(bottomRight, topRight);
      this.lines.line(topRight, topLeft);
   }

   public void gradientRect(
      double x, double y, double width, double height, Color topLeftColor, Color topRightColor, Color bottomRightColor, Color bottomLeftColor
   ) {
      this.flushIfShapesOverlap(x, y, x + width, y + height);
      this.mesh.reserveQuad();
      this.extendBounds(x, y);
      this.extendBounds(x + width, y + height);
      int topLeft = this.mesh.vec2(x, y).color(topLeftColor).next();
      int bottomLeft = this.mesh.vec2(x, y + height).color(bottomLeftColor).next();
      int bottomRight = this.mesh.vec2(x + width, y + height).color(bottomRightColor).next();
      int topRight = this.mesh.vec2(x + width, y).color(topRightColor).next();
      this.mesh.quad(topLeft, bottomLeft, bottomRight, topRight);
   }

   public void rect(double x, double y, double width, double height, Color color) {
      this.gradientRect(x, y, width, height, color, color, color, color);
   }

   public void texturedRect(double x, double y, double width, double height, Color color) {
      this.mesh.reserveQuad();
      this.extendBounds(x, y);
      this.extendBounds(x + width, y + height);
      int topLeft = this.mesh.vec2(x, y).vec2(0.0, 0.0).color(color).next();
      int bottomLeft = this.mesh.vec2(x, y + height).vec2(0.0, 1.0).color(color).next();
      int bottomRight = this.mesh.vec2(x + width, y + height).vec2(1.0, 1.0).color(color).next();
      int topRight = this.mesh.vec2(x + width, y).vec2(1.0, 0.0).color(color).next();
      this.mesh.quad(topLeft, bottomLeft, bottomRight, topRight);
   }

   public void texturedRect(double x, double y, double width, double height, TextureRegion region, Color color) {
      this.mesh.reserveQuad();
      this.extendBounds(x, y);
      this.extendBounds(x + width, y + height);
      int topLeft = this.mesh.vec2(x, y).vec2(region.u0, region.v0).color(color).next();
      int bottomLeft = this.mesh.vec2(x, y + height).vec2(region.u0, region.v1).color(color).next();
      int bottomRight = this.mesh.vec2(x + width, y + height).vec2(region.u1, region.v1).color(color).next();
      int topRight = this.mesh.vec2(x + width, y).vec2(region.u1, region.v0).color(color).next();
      this.mesh.quad(topLeft, bottomLeft, bottomRight, topRight);
   }

   public void rotatedTexturedRect(double x, double y, double width, double height, double angle, double u1, double v1, double u2, double v2, Color color) {
      this.mesh.reserveQuad();
      double radians = Math.toRadians(angle);
      double cos = Math.cos(radians);
      double sin = Math.sin(radians);
      double centerX = x + width / 2.0;
      double centerY = y + height / 2.0;
      double topLeftX = (x - centerX) * cos - (y - centerY) * sin + centerX;
      double topLeftY = (y - centerY) * cos + (x - centerX) * sin + centerY;
      this.extendBounds(topLeftX, topLeftY);
      int topLeft = this.mesh.vec2(topLeftX, topLeftY).vec2(u1, v1).color(color).next();
      double bottomLeftX = (x - centerX) * cos - (y + height - centerY) * sin + centerX;
      double bottomLeftY = (y + height - centerY) * cos + (x - centerX) * sin + centerY;
      this.extendBounds(bottomLeftX, bottomLeftY);
      int bottomLeft = this.mesh.vec2(bottomLeftX, bottomLeftY).vec2(u1, v2).color(color).next();
      double bottomRightX = (x + width - centerX) * cos - (y + height - centerY) * sin + centerX;
      double bottomRightY = (y + height - centerY) * cos + (x + width - centerX) * sin + centerY;
      this.extendBounds(bottomRightX, bottomRightY);
      int bottomRight = this.mesh.vec2(bottomRightX, bottomRightY).vec2(u2, v2).color(color).next();
      double topRightX = (x + width - centerX) * cos - (y - centerY) * sin + centerX;
      double topRightY = (y - centerY) * cos + (x + width - centerX) * sin + centerY;
      this.extendBounds(topRightX, topRightY);
      int topRight = this.mesh.vec2(topRightX, topRightY).vec2(u2, v1).color(color).next();
      this.mesh.quad(topLeft, bottomLeft, bottomRight, topRight);
   }

   public void rotatedTexturedRect(double x, double y, double width, double height, double angle, TextureRegion region, Color color) {
      this.rotatedTexturedRect(x, y, width, height, angle, region.u0, region.v0, region.u1, region.v1, color);
   }
}
