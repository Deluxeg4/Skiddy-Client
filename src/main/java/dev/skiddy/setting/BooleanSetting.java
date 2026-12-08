package dev.skiddy.setting;

public class BooleanSetting extends Setting {
   private final boolean defaultValue;
   private boolean value;

   public BooleanSetting(int id, boolean value) {
      super(id);
      this.value = value;
      this.defaultValue = value;
   }

   public void toggle() {
      this.setValue(!this.value);
   }

   public boolean isDefaultValue() {
      return this.defaultValue;
   }

   public boolean isValue() {
      return this.value;
   }

   public void setValue(boolean value) {
      this.value = value;
      this.fireChanged();
   }

   @Override
   public void reset() {
      this.setValue(this.defaultValue);
   }
}
