package dev.skiddy.module.impl.mode;

public enum InventoryTotemTriggerMode {
   ALWAYS("Always"),
   ON_POP("On Pop");

   private final String label;

   InventoryTotemTriggerMode(String label) {
      this.label = label;
   }

   @Override
   public String toString() {
      return this.label;
   }
}
