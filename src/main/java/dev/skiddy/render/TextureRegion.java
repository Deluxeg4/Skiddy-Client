package dev.skiddy.render;

public class TextureRegion {
   public double u0;
   public double v0;
   public double u1;
   public double v1;
   public double diagonal;

   public TextureRegion(double x, double y) {
      this.diagonal = Math.sqrt(x * x + y * y);
   }
}
