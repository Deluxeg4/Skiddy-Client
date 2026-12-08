package dev.skiddy.setting;

public class KeybindSetting extends Setting {
   private final boolean moduleKeybind;
   private final int defaultKey;
   private int key;
   private boolean listening;

   public KeybindSetting(int id, int key, boolean moduleKeybind) {
      super(id);
      this.key = key;
      this.defaultKey = key;
      this.moduleKeybind = moduleKeybind;
   }

   public boolean isModuleKeybind() {
      return this.moduleKeybind;
   }

   public boolean isListening() {
      return this.listening;
   }

   public void setListening(boolean listening) {
      this.listening = listening;
   }

   public int getDefaultKey() {
      return this.defaultKey;
   }

   public int getKey() {
      return this.key;
   }

   public void setKey(int key) {
      this.key = key;
      this.fireChanged();
   }

   public void toggleListening() {
      this.listening = !this.listening;
   }

   @Override
   public void reset() {
      this.setKey(this.defaultKey);
   }
}
