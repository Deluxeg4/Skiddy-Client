package dev.skiddy.module.impl.mode;

public enum TotemTriggerMode {
   ALWAYS("Always"),
   ON_POP("On Pop");

   private final String label;

   TotemTriggerMode(String label) {
      this.label = label;
   }

   @Override
   public String toString() {
      return this.label;
   }
}
