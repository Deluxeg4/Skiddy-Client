package dev.skiddy.util;

import dev.skiddy.module.impl.ClickGUI;
import dev.skiddy.render.color.Color;

public class ColorUtil {
   private static final Color[] SCRATCH = new Color[64];
   private static final float[] HSV = new float[3];
   private static int scratchIndex;

   public static Color accent(int alpha, int index) {
      Color base = ClickGUI.accentColor.getColor();
      int red = base.r;
      int green = base.g;
      int blue = base.b;
      if (ClickGUI.rgb.isValue()) {
         return rainbow(index, alpha);
      } else {
         return ClickGUI.breathing.isValue() ? breathing(nextScratch().set(red, green, blue, alpha), index) : nextScratch().set(red, green, blue, alpha);
      }
   }

   public static Color rainbow(int index, int alpha) {
      float hue = (float)((System.currentTimeMillis() * 3L + index * 175) % 7200L) / 7200.0F;
      int rgb = Color.hsbToRgb(hue, 0.6F, 1.0F);
      return nextScratch().set(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, alpha);
   }

   private static Color breathing(Color color, int index) {
      return breathing(color, index, 20);
   }

   public static Color breathing(Color color, int index, int count) {
      Color.rgbToHsv(color.r, color.g, color.b, HSV);
      float phase = Math.abs(((float)(System.currentTimeMillis() % 2000L) / 1000.0F + (float)index / count * 2.0F) % 2.0F - 1.0F);
      HSV[2] = 0.25F + 0.75F * phase % 2.0F;
      int rgb = Color.hsbToRgb(HSV[0], HSV[1], HSV[2]);
      return color.set(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, color.a);
   }

   public static Color approach(float speed, Color target, Color current) {
      int alpha = (int)NumberUtil.stepTowards(speed, current.a, target.a);
      int blue = (int)NumberUtil.stepTowards(speed, current.b, target.b);
      int green = (int)NumberUtil.stepTowards(speed, current.g, target.g);
      int red = (int)NumberUtil.stepTowards(speed, current.r, target.r);
      return nextScratch().set(red, green, blue, alpha);
   }

   public static Color approachAlpha(float speed, int targetAlpha, Color color) {
      int alpha = (int)NumberUtil.stepTowards(speed, color.a, targetAlpha);
      return color.setA(alpha);
   }

   public static Color lerp(Color from, Color to, float t) {
      int red = clamp(Math.round(from.r + t * (to.r - from.r)), 0, 255);
      int green = clamp(Math.round(from.g + t * (to.g - from.g)), 0, 255);
      int blue = clamp(Math.round(from.b + t * (to.b - from.b)), 0, 255);
      int alpha = clamp(Math.round(from.a + t * (to.a - from.a)), 0, 255);
      return nextScratch().set(red, green, blue, alpha);
   }

   private static int clamp(int value, int min, int max) {
      return Math.max(min, Math.min(max, value));
   }

   private static Color nextScratch() {
      Color color = SCRATCH[scratchIndex];
      scratchIndex = scratchIndex + 1 & 63;
      return color;
   }

   public static int lerp(int from, int to, float t) {
      int fromAlpha = from >> 24 & 0xFF;
      int toAlpha = to >> 24 & 0xFF;
      int fromRed = from >> 16 & 0xFF;
      int toRed = to >> 16 & 0xFF;
      int fromGreen = from >> 8 & 0xFF;
      int toGreen = to >> 8 & 0xFF;
      int fromBlue = from & 0xFF;
      int toBlue = to & 0xFF;
      int alpha = clamp(Math.round(fromAlpha + t * (toAlpha - fromAlpha)), 0, 255);
      int red = clamp(Math.round(fromRed + t * (toRed - fromRed)), 0, 255);
      int green = clamp(Math.round(fromGreen + t * (toGreen - fromGreen)), 0, 255);
      int blue = clamp(Math.round(fromBlue + t * (toBlue - fromBlue)), 0, 255);
      return alpha << 24 | red << 16 | green << 8 | blue;
   }

   static {
      for (int i = 0; i < SCRATCH.length; i++) {
         SCRATCH[i] = new Color();
      }
   }
}
