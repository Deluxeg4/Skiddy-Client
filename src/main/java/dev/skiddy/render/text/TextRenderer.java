package dev.skiddy.render.text;

import dev.skiddy.render.color.Color;

public interface TextRenderer {
   static TextRenderer get() {
      return FontManager.getRenderer();
   }

   void setAlpha(double var1);

   void begin(double var1);

   default void beginScaled(double scale) {
      this.begin(scale);
   }

   default void begin() {
      this.begin(1.0);
   }

   default void beginUnscaled() {
      this.begin(1.0);
   }

   double getWidth(String var1, int var2, boolean var3);

   default double getWidth(String text, boolean shadow) {
      return this.getWidth(text, text.length(), shadow);
   }

   default double getWidth(String text) {
      return this.getWidth(text, text.length(), false);
   }

   double getHeight(boolean var1);

   default double getHeight() {
      return this.getHeight(false);
   }

   double draw(String var1, double var2, double var4, Color var6, boolean var7);

   default double draw(String text, double x, double y, Color color) {
      return this.draw(text, x, y, color, false);
   }

   double draw(String var1, double var2, double var4, Color var6, boolean var7, double var8);

   double getWidth(String var1, boolean var2, double var3);

   double getHeight(boolean var1, double var2);

   default double centerOffset(double scale) {
      return this.getHeight(false, scale) / 2.0;
   }

   default double centerOffset(String text, double scale) {
      return this.centerOffset(scale);
   }

   boolean isBuilding();

   void end();
}
