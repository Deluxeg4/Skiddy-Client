package dev.skiddy.module.impl.mode;

public enum TeleportRequestType {
   Tpa("Tpa"),
   Tpahere("Tpa Here");

   private final String label;

   TeleportRequestType(String label) {
      this.label = label;
   }

   @Override
   public String toString() {
      return this.label;
   }
}
