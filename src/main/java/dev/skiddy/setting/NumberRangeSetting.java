package dev.skiddy.setting;

import java.util.concurrent.ThreadLocalRandom;

public class NumberRangeSetting extends Setting {
   private final double minimum;
   private final double maximum;
   private final double step;
   private final double defaultLower;
   private final double defaultUpper;
   private double lower;
   private double upper;

   public NumberRangeSetting(int id, double minimum, double maximum, double step, double defaultLower, double defaultUpper) {
      super(id);
      this.minimum = minimum;
      this.maximum = maximum;
      this.step = step;
      this.lower = defaultLower;
      this.upper = defaultUpper;
      this.defaultLower = defaultLower;
      this.defaultUpper = defaultUpper;
   }

   public int getLowerInt() {
      return (int)this.lower;
   }

   public float getLowerFloat() {
      return (float)this.lower;
   }

   public long getLowerLong() {
      return (long)this.lower;
   }

   public int getUpperInt() {
      return (int)this.upper;
   }

   public float getUpperFloat() {
      return (float)this.upper;
   }

   public long getUpperLong() {
      return (long)this.upper;
   }

   public double getMinimum() {
      return this.minimum;
   }

   public double getMaximum() {
      return this.maximum;
   }

   public double getLower() {
      return this.lower;
   }

   public void setLower(double value) {
      double scale = 1.0 / this.step;
      this.lower = Math.round(Math.max(this.minimum, Math.min(this.maximum, value)) * scale) / scale;
      this.fireChanged();
   }

   public double getUpper() {
      return this.upper;
   }

   public void setUpper(double value) {
      double scale = 1.0 / this.step;
      this.upper = Math.round(Math.max(this.minimum, Math.min(this.maximum, value)) * scale) / scale;
      this.fireChanged();
   }

   public double getDefaultLower() {
      return this.defaultLower;
   }

   public double getDefaultUpper() {
      return this.defaultUpper;
   }

   public double getStep() {
      return this.step;
   }

   @Override
   public void reset() {
      this.setLower(Double.valueOf(this.defaultLower));
      this.setUpper(Double.valueOf(this.defaultUpper));
   }

   public double random() {
      return this.getUpper() > this.getLower() ? ThreadLocalRandom.current().nextDouble(this.getLower(), this.getUpper()) : this.getLower();
   }

   public int randomInt() {
      return this.getUpper() > this.getLower() ? ThreadLocalRandom.current().nextInt(this.getLowerInt(), this.getUpperInt()) : this.getLowerInt();
   }

   public float randomFloat() {
      return this.getUpper() > this.getLower() ? ThreadLocalRandom.current().nextFloat(this.getLowerFloat(), this.getUpperFloat()) : this.getLowerFloat();
   }

   public long randomLong() {
      return this.getUpper() > this.getLower() ? ThreadLocalRandom.current().nextLong(this.getLowerLong(), this.getUpperLong()) : this.getLowerLong();
   }
}
