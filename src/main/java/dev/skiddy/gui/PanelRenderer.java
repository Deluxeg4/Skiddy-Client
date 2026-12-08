package dev.skiddy.gui;

import dev.skiddy.render.BlurRenderer;
import dev.skiddy.render.color.Color;

public class PanelRenderer {
   private static final Color blurredFill = new Color(0, 0, 0, 0);

   private PanelRenderer() {
   }

   public static void drawPanel(double x, double y, double width, double height, double radius, Color color) {
      draw(x, y, width, height, radius, color, false);
   }

   public static void drawGlass(double x, double y, double width, double height, double radius, Color color) {
      draw(x, y, width, height, radius, color, true);
   }

   public static void drawGlass(double x, double y, double width, double height, double radius, Color color, double intensity) {
      draw(x, y, width, height, radius, color, true, intensity);
   }

   private static void draw(double x, double y, double width, double height, double radius, Color color, boolean glass) {
      draw(x, y, width, height, radius, color, glass, 1.0);
   }

   private static void draw(double x, double y, double width, double height, double radius, Color color, boolean glass, double intensity) {
      if (color.a > 0 && Double.isFinite(intensity) && !(intensity <= 0.0)) {
         boolean blurEnabled = BlurRenderer.isEnabled();
         Color fill = blurEnabled ? blurredFill.set(color).setA((int)(color.a * 0.72)) : color;
         if (glass) {
            GlassRenderer.drawGlass(x, y, width, height, radius, fill, blurEnabled, 1.25, intensity);
         } else {
            GlassRenderer.drawPanel(x, y, width, height, radius, fill, intensity);
         }
      }
   }
}
