package dev.skiddy.render;

public enum BoxRenderMode {
   Lines("Lines"),
   Sides("Sides"),
   Both("Both");

   private final String displayName;

   BoxRenderMode(String displayName) {
      this.displayName = displayName;
   }

   public boolean hasLines() {
      return this == Lines || this == Both;
   }

   public boolean hasSides() {
      return this == Sides || this == Both;
   }

   @Override
   public String toString() {
      return this.displayName;
   }
}
