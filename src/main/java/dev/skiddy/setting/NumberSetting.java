package dev.skiddy.setting;

public class NumberSetting extends Setting {
   private final double minimum;
   private final double maximum;
   private final double step;
   private final double defaultValue;
   private double value;

   public NumberSetting(int id, double minimum, double maximum, double defaultValue, double step) {
      super(id);
      this.minimum = minimum;
      this.maximum = maximum;
      this.value = defaultValue;
      this.step = step;
      this.defaultValue = defaultValue;
   }

   public double getValue() {
      return this.value;
   }

   public void setValue(double newValue) {
      if (!Double.isFinite(newValue)) {
         newValue = this.defaultValue;
      }

      double scale = 1.0 / this.step;
      this.value = Math.max(this.minimum, Math.min(this.maximum, Math.round(Math.max(this.minimum, Math.min(this.maximum, newValue)) * scale) / scale));
      this.fireChanged();
   }

   public double getDefaultValue() {
      return this.defaultValue;
   }

   public double getStep() {
      return this.step;
   }

   public double getMinimum() {
      return this.minimum;
   }

   public double getMaximum() {
      return this.maximum;
   }

   public int getInt() {
      return (int)this.value;
   }

   public float getFloat() {
      return (float)this.value;
   }

   public long getLongValue() {
      return (long)this.value;
   }

   @Override
   public void reset() {
      this.setValue(this.defaultValue);
   }
}
