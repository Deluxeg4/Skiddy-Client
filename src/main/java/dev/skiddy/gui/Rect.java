package dev.skiddy.gui;

public record Rect(double x, double y, double width, double height) {
   public boolean contains(double px, double py) {
      return px >= this.x && px < this.x + this.width && py >= this.y && py < this.y + this.height;
   }

   public double right() {
      return this.x + this.width;
   }

   public double bottom() {
      return this.y + this.height;
   }
}
