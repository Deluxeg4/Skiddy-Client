package dev.skiddy.setting;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Window;

public class PositionSetting extends Setting {
   private final int defaultX = -1;
   private final int defaultY = -1;
   private int x = -1;
   private int y = -1;
   private int screenWidth;
   private int screenHeight;
   private int elementWidth;
   private int elementHeight;

   public PositionSetting(int id) {
      super(id);
   }

   public int getX() {
      return this.x;
   }

   public int getY() {
      return this.y;
   }

   public int getDefaultX() {
      return this.defaultX;
   }

   public int getDefaultY() {
      return this.defaultY;
   }

   public boolean isSet() {
      return this.x >= 0 && this.y >= 0;
   }

   public boolean hasScreenSize() {
      return this.screenWidth > 0 && this.screenHeight > 0;
   }

   public int resolveX(int screenWidth, int width) {
      return (int)Math.round(this.resolveX((double)screenWidth, (double)width));
   }

   public int resolveY(int screenHeight, int height) {
      return (int)Math.round(this.resolveY((double)screenHeight, (double)height));
   }

   public double resolveX(double min, double max) {
      return scale(this.x, this.screenWidth, this.elementWidth, min, max);
   }

   public double resolveY(double min, double max) {
      return scale(this.y, this.screenHeight, this.elementHeight, min, max);
   }

   private static double scale(int position, int screenSize, int elementSize, double min, double max) {
      if (screenSize <= 0) {
         return position;
      } else {
         int span = screenSize - elementSize;
         double range = Math.max(0.0, max - min);
         if (span <= 0) {
            return 0.0;
         } else if (position <= 0) {
            return 0.0;
         } else if (position >= span) {
            return range;
         } else if (Math.abs(2L * position - span) <= 1L) {
            return range / 2.0;
         } else {
            return max == screenSize ? position : (double)position / span * range;
         }
      }
   }

   public void set(int x, int y, int elementWidth, int elementHeight) {
      Window window = MinecraftClient.getInstance() != null ? MinecraftClient.getInstance().getWindow() : null;
      int width = window != null ? window.getScaledWidth() : 0;
      int height = window != null ? window.getScaledHeight() : 0;
      this.set(x, y, width, height, elementWidth, elementHeight);
   }

   public void set(int x, int y) {
      this.set(x, y, 0, 0, 0, 0);
   }

   private void set(int x, int y, int screenWidth, int screenHeight, int elementWidth, int elementHeight) {
      this.x = x;
      this.y = y;
      this.screenWidth = screenWidth;
      this.screenHeight = screenHeight;
      this.elementWidth = elementWidth;
      this.elementHeight = elementHeight;
      this.fireChanged();
   }

   @Override
   public void reset() {
      this.set(this.defaultX, this.defaultY, 0, 0, 0, 0);
   }
}
