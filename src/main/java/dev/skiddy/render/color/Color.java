package dev.skiddy.render.color;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Style;
import net.minecraft.text.TextColor;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;
import org.joml.Vector4f;

public class Color {
   public static final Color WHITE = new Color(255, 255, 255);
   public static final Color LIGHT_GRAY = new Color(192, 192, 192);
   public static final Color GRAY = new Color(128, 128, 128);
   public static final Color DARK_GRAY = new Color(64, 64, 64);
   public static final Color BLACK = new Color(0, 0, 0);
   public static final Color RED = new Color(255, 0, 0);
   public static final Color PINK = new Color(255, 175, 175);
   public static final Color ORANGE = new Color(255, 200, 0);
   public static final Color YELLOW = new Color(255, 255, 0);
   public static final Color GREEN = new Color(0, 255, 0);
   public static final Color MAGENTA = new Color(255, 0, 255);
   public static final Color CYAN = new Color(0, 255, 255);
   public static final Color BLUE = new Color(0, 0, 255);
   public int r;
   public int g;
   public int b;
   public int a;

   public Color() {
      this(255, 255, 255, 255);
   }

   public Color(int red, int green, int blue) {
      this.r = red;
      this.g = green;
      this.b = blue;
      this.a = 255;
      this.validate();
   }

   public Color(int red, int green, int blue, int alpha) {
      this.r = red;
      this.g = green;
      this.b = blue;
      this.a = alpha;
      this.validate();
   }

   public Color(float red, float green, float blue, float alpha) {
      this.r = (int)(red * 255.0F);
      this.g = (int)(green * 255.0F);
      this.b = (int)(blue * 255.0F);
      this.a = (int)(alpha * 255.0F);
      this.validate();
   }

   public Color(int argb) {
      this.r = red(argb);
      this.g = green(argb);
      this.b = blue(argb);
      this.a = alpha(argb);
   }

   public Color(Color other) {
      this.r = other.r;
      this.g = other.g;
      this.b = other.b;
      this.a = other.a;
   }

   public Color(Formatting formatting) {
      if (formatting.isColor()) {
         this.r = red(formatting.getColorValue());
         this.g = green(formatting.getColorValue());
         this.b = blue(formatting.getColorValue());
         this.a = alpha(formatting.getColorValue());
      } else {
         this.r = 255;
         this.g = 255;
         this.b = 255;
         this.a = 255;
      }
   }

   public Color(TextColor textColor) {
      this.r = red(textColor.getRgb());
      this.g = green(textColor.getRgb());
      this.b = blue(textColor.getRgb());
      this.a = alpha(textColor.getRgb());
   }

   public Color(Style style) {
      TextColor textColor = style.getColor();
      if (textColor == null) {
         this.r = 255;
         this.g = 255;
         this.b = 255;
         this.a = 255;
      } else {
         this.r = red(textColor.getRgb());
         this.g = green(textColor.getRgb());
         this.b = blue(textColor.getRgb());
         this.a = alpha(textColor.getRgb());
      }
   }

   public static int fromRGBA(int red, int green, int blue, int alpha) {
      return (red << 16) + (green << 8) + blue + (alpha << 24);
   }

   public static int red(int argb) {
      return argb >> 16 & 0xFF;
   }

   public static int green(int argb) {
      return argb >> 8 & 0xFF;
   }

   public static int blue(int argb) {
      return argb & 0xFF;
   }

   public static int alpha(int argb) {
      return argb >> 24 & 0xFF;
   }

   public static Color fromHsv(double hue, double saturation, double value) {
      if (saturation <= 0.0) {
         return new Color(toChannel(value), toChannel(value), toChannel(value), 255);
      }

      double h = hue;
      if (h >= 360.0) {
         h = 0.0;
      }

      double sector = h / 60.0;
      int sectorIndex = (int)sector;
      double fraction = sector - sectorIndex;
      double p = value * (1.0 - saturation);
      double q = value * (1.0 - saturation * fraction);
      double t = value * (1.0 - saturation * (1.0 - fraction));
      double red;
      double green;
      double blue;
      switch (sectorIndex) {
         case 0:
            red = value;
            green = t;
            blue = p;
            break;
         case 1:
            red = q;
            green = value;
            blue = p;
            break;
         case 2:
            red = p;
            green = value;
            blue = t;
            break;
         case 3:
            red = p;
            green = q;
            blue = value;
            break;
         case 4:
            red = t;
            green = p;
            blue = value;
            break;
         default:
            red = value;
            green = p;
            blue = q;
      }

      return new Color(toChannel(red), toChannel(green), toChannel(blue), 255);
   }

   private static int toChannel(double channel) {
      return (int)Math.round(Math.max(0.0, Math.min(1.0, channel)) * 255.0);
   }

   public static float[] rgbToHsv(int red, int green, int blue, float[] out) {
      if (out == null) {
         out = new float[3];
      }

      int max = Math.max(red, Math.max(green, blue));
      int min = Math.min(red, Math.min(green, blue));
      float value = max / 255.0F;
      float saturation = max == 0 ? 0.0F : (float)(max - min) / max;
      float hue;
      if (saturation == 0.0F) {
         hue = 0.0F;
      } else {
         float redDistance = (float)(max - red) / (max - min);
         float greenDistance = (float)(max - green) / (max - min);
         float blueDistance = (float)(max - blue) / (max - min);
         if (red == max) {
            hue = blueDistance - greenDistance;
         } else if (green == max) {
            hue = 2.0F + redDistance - blueDistance;
         } else {
            hue = 4.0F + greenDistance - redDistance;
         }

         hue /= 6.0F;
         if (hue < 0.0F) {
            hue++;
         }
      }

      out[0] = hue;
      out[1] = saturation;
      out[2] = value;
      return out;
   }

   public static int hsbToRgb(float hue, float saturation, float brightness) {
      int red = 0;
      int green = 0;
      int blue = 0;
      if (saturation == 0.0F) {
         int grey = (int)(brightness * 255.0F + 0.5F);
         red = grey;
         green = grey;
         blue = grey;
      } else {
         float sector = (hue - (float)Math.floor(hue)) * 6.0F;
         float fraction = sector - (float)Math.floor(sector);
         float p = brightness * (1.0F - saturation);
         float q = brightness * (1.0F - saturation * fraction);
         float t = brightness * (1.0F - saturation * (1.0F - fraction));
         switch ((int)sector) {
            case 0:
               red = (int)(brightness * 255.0F + 0.5F);
               green = (int)(t * 255.0F + 0.5F);
               blue = (int)(p * 255.0F + 0.5F);
               break;
            case 1:
               red = (int)(q * 255.0F + 0.5F);
               green = (int)(brightness * 255.0F + 0.5F);
               blue = (int)(p * 255.0F + 0.5F);
               break;
            case 2:
               red = (int)(p * 255.0F + 0.5F);
               green = (int)(brightness * 255.0F + 0.5F);
               blue = (int)(t * 255.0F + 0.5F);
               break;
            case 3:
               red = (int)(p * 255.0F + 0.5F);
               green = (int)(q * 255.0F + 0.5F);
               blue = (int)(brightness * 255.0F + 0.5F);
               break;
            case 4:
               red = (int)(t * 255.0F + 0.5F);
               green = (int)(p * 255.0F + 0.5F);
               blue = (int)(brightness * 255.0F + 0.5F);
               break;
            case 5:
               red = (int)(brightness * 255.0F + 0.5F);
               green = (int)(p * 255.0F + 0.5F);
               blue = (int)(q * 255.0F + 0.5F);
         }
      }

      return 0xFF000000 | red << 16 | green << 8 | blue;
   }

   public static Color fromHsb(float hue, float saturation, float brightness) {
      int rgb = hsbToRgb(hue, saturation, brightness);
      return new Color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, 255);
   }

   public Color set(int red, int green, int blue, int alpha) {
      this.r = red;
      this.g = green;
      this.b = blue;
      this.a = alpha;
      this.validate();
      return this;
   }

   public Color setR(int red) {
      this.r = red;
      this.validate();
      return this;
   }

   public Color setG(int green) {
      this.g = green;
      this.validate();
      return this;
   }

   public Color setB(int blue) {
      this.b = blue;
      this.validate();
      return this;
   }

   public Color setA(int alpha) {
      this.a = alpha;
      this.validate();
      return this;
   }

   public Color setPacked(int argb) {
      return this.set(red(argb), green(argb), blue(argb), alpha(argb));
   }

   public Color set(Color other) {
      this.r = other.r;
      this.g = other.g;
      this.b = other.b;
      this.a = other.a;
      this.validate();
      return this;
   }

   public boolean parse(String text) {
      String[] parts = text.split(",");
      if (parts.length != 3 && parts.length != 4) {
         return false;
      }

      try {
         int red = Integer.parseInt(parts[0]);
         int green = Integer.parseInt(parts[1]);
         int blue = Integer.parseInt(parts[2]);
         int alpha = parts.length == 4 ? Integer.parseInt(parts[3]) : this.a;
         this.r = red;
         this.g = green;
         this.b = blue;
         this.a = alpha;
         return true;
      } catch (NumberFormatException ex) {
         return false;
      }
   }

   public Color copy() {
      return new Color(this.r, this.g, this.b, this.a);
   }

   public TextColor toTextColor() {
      return TextColor.fromRgb(this.pack());
   }

   public Style toStyle() {
      return Style.EMPTY.withColor(this.toTextColor());
   }

   public Style applyTo(Style style) {
      return style.withColor(this.toTextColor());
   }

   public int getR() {
      return this.r;
   }

   public int getG() {
      return this.g;
   }

   public int getB() {
      return this.b;
   }

   public int getA() {
      return this.a;
   }

   public int getPacked() {
      return this.pack();
   }

   public Color brighter() {
      int minimum = 3;
      int red = this.r;
      int green = this.g;
      int blue = this.b;
      if (red == 0 && green == 0 && blue == 0) {
         return new Color(minimum, minimum, minimum, this.a);
      }

      if (red > 0 && red < minimum) {
         red = minimum;
      }

      if (green > 0 && green < minimum) {
         green = minimum;
      }

      if (blue > 0 && blue < minimum) {
         blue = minimum;
      }

      return new Color(Math.min((int)(red / 0.7), 255), Math.min((int)(green / 0.7), 255), Math.min((int)(blue / 0.7), 255), this.a);
   }

   public Color darker() {
      return new Color(Math.max((int)(this.r * 0.7), 0), Math.max((int)(this.g * 0.7), 0), Math.max((int)(this.b * 0.7), 0), this.a);
   }

   public void validate() {
      if (this.r < 0) {
         this.r = 0;
      } else if (this.r > 255) {
         this.r = 255;
      }

      if (this.g < 0) {
         this.g = 0;
      } else if (this.g > 255) {
         this.g = 255;
      }

      if (this.b < 0) {
         this.b = 0;
      } else if (this.b > 255) {
         this.b = 255;
      }

      if (this.a < 0) {
         this.a = 0;
      } else if (this.a > 255) {
         this.a = 255;
      }
   }

   public Vec3d getVec3d() {
      return new Vec3d(this.r / 255.0, this.g / 255.0, this.b / 255.0);
   }

   public Vector3f getVec3f() {
      return new Vector3f(this.r / 255.0F, this.g / 255.0F, this.b / 255.0F);
   }

   public Vector4f getVec4f() {
      return new Vector4f(this.r / 255.0F, this.g / 255.0F, this.b / 255.0F, this.a / 255.0F);
   }

   public int pack() {
      return fromRGBA(this.r, this.g, this.b, this.a);
   }

   public NbtCompound toTag() {
      NbtCompound tag = new NbtCompound();
      tag.putInt("r", this.r);
      tag.putInt("g", this.g);
      tag.putInt("b", this.b);
      tag.putInt("a", this.a);
      return tag;
   }

   public Color fromTag(NbtCompound tag) {
      this.r = tag.getInt("r", 0);
      this.g = tag.getInt("g", 0);
      this.b = tag.getInt("b", 0);
      this.a = tag.getInt("a", 0);
      this.validate();
      return this;
   }

   @Override
   public String toString() {
      return this.r + " " + this.g + " " + this.b + " " + this.a;
   }

   @Override
   public boolean equals(Object that) {
      if (this == that) {
         return true;
      } else if (that != null && this.getClass() == that.getClass()) {
         Color other = (Color)that;
         return this.r == other.r && this.g == other.g && this.b == other.b && this.a == other.a;
      } else {
         return false;
      }
   }

   @Override
   public int hashCode() {
      int hash = this.r;
      hash = 31 * hash + this.g;
      hash = 31 * hash + this.b;
      return 31 * hash + this.a;
   }
}
