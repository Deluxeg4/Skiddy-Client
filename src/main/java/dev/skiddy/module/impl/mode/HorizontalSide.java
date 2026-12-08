package dev.skiddy.module.impl.mode;

public enum HorizontalSide {
   Left("Left"),
   Right("Right");

   private final String label;

   HorizontalSide(String label) {
      this.label = label;
   }

   @Override
   public String toString() {
      return this.label;
   }
}
