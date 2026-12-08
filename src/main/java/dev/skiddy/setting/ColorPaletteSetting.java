package dev.skiddy.setting;

import dev.skiddy.render.color.Color;

public class ColorPaletteSetting extends Setting {
   private final Color defaultColor;
   private final Color color;
   private double hue = 0.0;

   public ColorPaletteSetting(int id, Color color) {
      super(id);
      this.color = color.copy();
      this.defaultColor = color.copy();
      float[] hsv = Color.rgbToHsv(color.r, color.g, color.b, null);
      this.hue = hsv[0] * 360.0F;
   }

   public ColorPaletteSetting(int id, int red, int green, int blue) {
      this(id, new Color(red, green, blue, 255));
   }

   public ColorPaletteSetting(int id, int red, int green, int blue, int alpha) {
      this(id, new Color(red, green, blue, alpha));
   }

   public Color getColor() {
      return this.color;
   }

   public void setColor(Color color) {
      this.color.set(color);
      this.fireChanged();
   }

   public void setColor(int red, int green, int blue, int alpha) {
      this.color.set(red, green, blue, alpha);
      this.fireChanged();
   }

   public Color getDefaultColor() {
      return this.defaultColor;
   }

   public int getRed() {
      return this.color.r;
   }

   public int getGreen() {
      return this.color.g;
   }

   public int getBlue() {
      return this.color.b;
   }

   public int getAlpha() {
      return this.color.a;
   }

   public int getPacked() {
      return this.color.pack();
   }

   public Color copyColor() {
      return new Color(this.color.r, this.color.g, this.color.b, this.color.a);
   }

   public double getHue() {
      return this.hue;
   }

   public void setHue(double hue) {
      this.hue = hue;
   }

   @Override
   public void reset() {
      this.setColor(this.defaultColor.r, this.defaultColor.g, this.defaultColor.b, this.defaultColor.a);
   }
}
