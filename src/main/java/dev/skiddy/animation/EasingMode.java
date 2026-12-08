package dev.skiddy.animation;

public enum EasingMode {
   Normal("Normal"),
   Smoothstep("Smoothstep"),
   EaseOut("Ease Out");

   private final String label;

   EasingMode(String label) {
      this.label = label;
   }

   @Override
   public String toString() {
      return this.label;
   }
}
