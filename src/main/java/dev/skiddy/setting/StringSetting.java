package dev.skiddy.setting;

public class StringSetting extends Setting {
   private final String defaultValue;
   public String value;

   public StringSetting(int id, String defaultValue) {
      super(id);
      this.defaultValue = defaultValue;
      this.value = defaultValue;
   }

   public String getDefaultValue() {
      return this.defaultValue;
   }

   public String getValue() {
      return this.value;
   }

   public void setValue(String value) {
      this.value = value;
      this.fireChanged();
   }

   @Override
   public void reset() {
      this.setValue(this.defaultValue);
   }

   public StringSetting withoutSharing() {
      super.excludeFromSharing();
      return this;
   }

   @Override
   public Setting excludeFromSharing() {
      return this.withoutSharing();
   }
}
