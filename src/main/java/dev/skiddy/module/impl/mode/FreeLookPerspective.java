package dev.skiddy.module.impl.mode;

public enum FreeLookPerspective {
   Player("Player"),
   Camera("Camera");

   private final String label;

   FreeLookPerspective(String label) {
      this.label = label;
   }

   @Override
   public String toString() {
      return this.label;
   }
}
