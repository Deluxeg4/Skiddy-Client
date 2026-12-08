package dev.skiddy.module.impl.mode;

public enum AimTargetPart {
   Head("Head"),
   Chest("Chest"),
   Legs("Legs");

   private final String label;

   AimTargetPart(String label) {
      this.label = label;
   }

   @Override
   public String toString() {
      return this.label;
   }
}
