package dev.skiddy.module.impl.mode;

public enum ActivationMode {
   AUTO("Auto"),
   WHILE_HOLDING("While Holding");

   private final String label;

   ActivationMode(String label) {
      this.label = label;
   }

   @Override
   public String toString() {
      return this.label;
   }
}
