package dev.skiddy.gui;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import dev.skiddy.SkiddyClient;
import dev.skiddy.render.BlurRenderer;
import dev.skiddy.render.MeshBuilder;
import dev.skiddy.render.MeshRenderer;
import dev.skiddy.render.RenderPipelines;
import dev.skiddy.render.Renderer2D;
import dev.skiddy.render.VertexBatch;
import dev.skiddy.render.VertexFormats;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.glass.GlassBatchRenderer;
import dev.skiddy.render.glass.GlassUniformBuffer;

public class GlassRenderer {
   public static final Color FILL = new Color(18, 18, 22, 180);
   public static final Color BORDER = new Color(255, 255, 255, 140);
   public static final Color HIGHLIGHT = new Color(255, 255, 255, 25);
   public static int BLUR_PASSES = 4;
   public static float BLUR_RADIUS = 4.0F;
   private static MeshBuilder mesh;

   private GlassRenderer() {
   }

   public static void drawPanel(double x1, double y1, double x2, double y2, double radius) {
      drawPanel(x1, y1, x2, y2, radius, radius, radius, radius, FILL, BORDER, HIGHLIGHT, 2.0, true);
   }

   public static void drawPanel(double x1, double y1, double x2, double y2, double radius, Color fill) {
      drawPanel(x1, y1, x2, y2, radius, radius, radius, radius, fill, BORDER, HIGHLIGHT, 2.0, true);
   }

   public static void drawPanel(
      double x1,
      double y1,
      double x2,
      double y2,
      double radiusTopLeft,
      double radiusTopRight,
      double radiusBottomLeft,
      double radiusBottomRight,
      Color fill,
      Color border,
      Color highlight,
      double borderWidth,
      boolean blur
   ) {
      drawPanel(x1, y1, x2, y2, radiusTopLeft, radiusTopRight, radiusBottomLeft, radiusBottomRight, fill, border, highlight, borderWidth, blur, false, 1.0);
   }

   public static void drawPanel(
      double x1,
      double y1,
      double x2,
      double y2,
      double radiusTopLeft,
      double radiusTopRight,
      double radiusBottomLeft,
      double radiusBottomRight,
      Color fill,
      Color border,
      Color highlight,
      double borderWidth
   ) {
      drawPanel(x1, y1, x2, y2, radiusTopLeft, radiusTopRight, radiusBottomLeft, radiusBottomRight, fill, border, highlight, borderWidth, true, true, 1.0);
   }

   public static void drawPanel(double x1, double y1, double x2, double y2, double radius, Color fill, double opacity) {
      drawPanel(x1, y1, x2, y2, radius, radius, radius, radius, fill, Theme.GLASS_HIGHLIGHT, Theme.GLASS_EDGE, 1.0, true, true, opacity);
   }

   public static void drawGlass(double x1, double y1, double x2, double y2, double radius, Color color, boolean blur, double softness) {
      drawGlass(x1, y1, x2, y2, radius, color, blur, softness, 1.0);
   }

   public static void drawGlass(double x1, double y1, double x2, double y2, double radius, Color color, boolean blur, double softness, double opacity) {
      drawGlassRectangle(x1, y1, x2, y2, radius, radius, radius, radius, color, color, color, 0.0, blur, opacity, softness);
   }

   public static void drawGlass(
      double x1,
      double y1,
      double x2,
      double y2,
      double radiusTopLeft,
      double radiusTopRight,
      double radiusBottomLeft,
      double radiusBottomRight,
      Color color,
      boolean blur,
      double softness,
      double opacity
   ) {
      drawGlassRectangle(x1, y1, x2, y2, radiusTopLeft, radiusTopRight, radiusBottomLeft, radiusBottomRight, color, color, color, 0.0, blur, opacity, softness);
   }

   private static void drawPanel(
      double x1,
      double y1,
      double x2,
      double y2,
      double radiusTopLeft,
      double radiusTopRight,
      double radiusBottomLeft,
      double radiusBottomRight,
      Color fill,
      Color border,
      Color highlight,
      double borderWidth,
      boolean blur,
      boolean unused,
      double opacity
   ) {
      drawGlassRectangle(
         x1, y1, x2, y2, radiusTopLeft, radiusTopRight, radiusBottomLeft, radiusBottomRight, fill, border, highlight, borderWidth, blur, opacity, 0.0
      );
   }

   private static void drawGlassRectangle(
      double x1,
      double y1,
      double x2,
      double y2,
      double radiusTopLeft,
      double radiusTopRight,
      double radiusBottomLeft,
      double radiusBottomRight,
      Color fill,
      Color border,
      Color highlight,
      double borderWidth,
      boolean blur,
      double opacity,
      double softness
   ) {
      double clampedSoftness = Double.isFinite(softness) ? Math.max(0.0, Math.min(2.0, softness)) : 0.0;
      if (Double.isFinite(x1 + y1 + x2 + y2)) {
         if (Double.isFinite(opacity)) {
            if (!(opacity <= 0.0)) {
               if (x2 < x1) {
                  double swap = x1;
                  x1 = x2;
                  x2 = swap;
                  swap = radiusTopLeft;
                  radiusTopLeft = radiusTopRight;
                  radiusTopRight = swap;
                  swap = radiusBottomLeft;
                  radiusBottomLeft = radiusBottomRight;
                  radiusBottomRight = swap;
               }

               if (y2 < y1) {
                  double swap = y1;
                  y1 = y2;
                  y2 = swap;
                  swap = radiusTopLeft;
                  radiusTopLeft = radiusBottomLeft;
                  radiusBottomLeft = swap;
                  swap = radiusTopRight;
                  radiusTopRight = radiusBottomRight;
                  radiusBottomRight = swap;
               }

               double width = x2 - x1;
               double height = y2 - y1;
               if (!(width <= 0.0) && !(height <= 0.0)) {
                  double maxRadius = Math.min(width, height) * 0.5;
                  double topLeft = clampCornerRadius(radiusTopLeft, maxRadius);
                  double topRight = clampCornerRadius(radiusTopRight, maxRadius);
                  double bottomLeft = clampCornerRadius(radiusBottomLeft, maxRadius);
                  double bottomRight = clampCornerRadius(radiusBottomRight, maxRadius);
                  float screenWidth = (float)(SkiddyClient.minecraftClient.getFramebuffer().textureWidth / GuiScale.pixelScale());
                  float screenHeight = (float)(SkiddyClient.minecraftClient.getFramebuffer().textureHeight / GuiScale.pixelScale());
                  if (!(screenWidth <= 0.0F) && !(screenHeight <= 0.0F)) {
                     double padding = Math.max(1.0, clampedSoftness) / GuiScale.pixelScale();
                     if (!(x2 + padding <= 0.0) && !(y2 + padding <= 0.0) && !(x1 - padding >= screenWidth) && !(y1 - padding - screenHeight >= 0.0)) {
                        if (!blur && borderWidth == 0.0 && clampedSoftness == 0.0 && Renderer2D.COLORED.isBatching()) {
                           VertexBatch.fillRoundedRect(x1, y1, x2, y2, topLeft, topRight, bottomLeft, bottomRight, padding, fill, (float)Math.min(1.0, opacity));
                        } else if (borderWidth == 0.0 && Renderer2D.COLORED.isBatching()) {
                           Renderer2D.COLORED.flushIfOverlappingShapes(x1 - padding, y1 - padding, x2 + padding, y2 + padding);
                           GlassBatchRenderer.add(
                              x1, y1, x2, y2, topLeft, topRight, bottomLeft, bottomRight, padding, fill, blur, clampedSoftness, (float)Math.min(1.0, opacity)
                           );
                        } else {
                           Renderer2D.COLORED.flushIfOverlapping(x1 - padding, y1 - padding, x2 + padding, y2 + padding);
                           GpuTextureView blurTexture = null;
                           if (blur) {
                              blurTexture = BlurRenderer.blur();
                           }

                           boolean hasBlur = blurTexture != null;
                           if (blurTexture == null) {
                              blurTexture = BlurRenderer.flatFallback();
                           }

                           if (mesh == null) {
                              mesh = new MeshBuilder(VertexFormats.POS2, DrawMode.TRIANGLES, 4, 6);
                           }

                           mesh.begin();
                           int topLeftVertex = mesh.vec2(x1 - padding, y1 - padding).next();
                           int bottomLeftVertex = mesh.vec2(x1 - padding, y2 + padding).next();
                           int bottomRightVertex = mesh.vec2(x2 + padding, y2 + padding).next();
                           int topRightVertex = mesh.vec2(x2 + padding, y1 - padding).next();
                           mesh.quad(topLeftVertex, bottomLeftVertex, bottomRightVertex, topRightVertex);
                           mesh.end();
                           GpuBufferSlice glassData = GlassUniformBuffer.write(
                              (float)x1,
                              (float)y1,
                              (float)x2,
                              (float)y2,
                              (float)topLeft,
                              (float)topRight,
                              (float)bottomLeft,
                              (float)bottomRight,
                              fill,
                              border,
                              highlight,
                              (float)clampCornerRadius(borderWidth, maxRadius),
                              screenWidth,
                              screenHeight,
                              hasBlur,
                              (float)Math.min(1.0, opacity),
                              (float)clampedSoftness
                           );
                           if (!blur && borderWidth == 0.0 && clampedSoftness == 0.0) {
                              MeshRenderer.begin()
                                 .attachments(SkiddyClient.minecraftClient.getFramebuffer())
                                 .pipeline(RenderPipelines.ROUNDED_SOLID)
                                 .mesh(mesh)
                                 .uniform("GlassData", glassData)
                                 .end();
                           } else if (blurTexture != null) {
                              MeshRenderer.begin()
                                 .attachments(SkiddyClient.minecraftClient.getFramebuffer())
                                 .pipeline(RenderPipelines.ROUNDED_GLASS)
                                 .mesh(mesh)
                                 .uniform("GlassData", glassData)
                                 .sampler("u_BlurTex", blurTexture, BlurRenderer.getSampler())
                                 .end();
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static double clampCornerRadius(double radius, double max) {
      return Double.isFinite(radius) ? Math.max(0.0, Math.min(max, radius)) : 0.0;
   }
}
