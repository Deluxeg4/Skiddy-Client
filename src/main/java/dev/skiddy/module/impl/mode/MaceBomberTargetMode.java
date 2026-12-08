package dev.skiddy.module.impl.mode;

public enum MaceBomberTargetMode {
   Nearest("Nearest"),
   Named("Named");

   private final String label;

   MaceBomberTargetMode(String label) {
      this.label = label;
   }

   @Override
   public String toString() {
      return this.label;
   }
}
