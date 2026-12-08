package dev.skiddy.gui;

public enum AnimationMode {
   Normal("Normal"),
   Positive("Positive"),
   Off("Off");

   private final String displayName;

   AnimationMode(String displayName) {
      this.displayName = displayName;
   }

   @Override
   public String toString() {
      return this.displayName;
   }
}
