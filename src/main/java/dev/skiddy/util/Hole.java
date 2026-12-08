package dev.skiddy.util;

public record Hole(int x, int z, int startY, int endY, int width, int length) {
   public int getStartY() {
      return this.startY;
   }

   public int getEndY() {
      return this.endY;
   }

   public int getWidth() {
      return this.width;
   }

   public int getLength() {
      return this.length;
   }
}
