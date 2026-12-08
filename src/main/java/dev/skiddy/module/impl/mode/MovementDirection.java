package dev.skiddy.module.impl.mode;

public enum MovementDirection {
   Forward("Forward"),
   Backward("Backward"),
   Left("Left"),
   Right("Right");

   private final String label;

   MovementDirection(String label) {
      this.label = label;
   }

   @Override
   public String toString() {
      return this.label;
   }
}
