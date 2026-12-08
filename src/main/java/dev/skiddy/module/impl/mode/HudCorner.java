package dev.skiddy.module.impl.mode;

public enum HudCorner {
   TOP_LEFT("Top Left"),
   TOP_RIGHT("Top Right"),
   BOTTOM_LEFT("Bottom Left"),
   BOTTOM_RIGHT("Bottom Right");

   private final String displayName;

   HudCorner(String label) {
      this.displayName = label;
   }

   @Override
   public String toString() {
      return this.displayName;
   }
}
