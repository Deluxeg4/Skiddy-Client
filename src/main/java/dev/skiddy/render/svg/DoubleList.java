package dev.skiddy.render.svg;

import java.util.Arrays;

public class DoubleList {
   private double[] values = new double[64];
   private int size;

   public void add(double value) {
      if (this.size == this.values.length) {
         this.values = Arrays.copyOf(this.values, this.size * 2);
      }

      this.values[this.size++] = value;
   }

   public int size() {
      return this.size;
   }

   public double[] toArray() {
      return Arrays.copyOf(this.values, this.size);
   }
}
