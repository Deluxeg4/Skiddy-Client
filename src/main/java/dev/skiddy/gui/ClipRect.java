package dev.skiddy.gui;

public class ClipRect {
   public double x;
   public double y;
   public double width;
   public double height;

   public ClipRect set(double x, double y, double width, double height) {
      this.x = x;
      this.y = y;
      this.width = width;
      this.height = height;
      return this;
   }
}
