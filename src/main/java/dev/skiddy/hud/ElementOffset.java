package dev.skiddy.hud;

public final class ElementOffset {
   public final int x;
   public final int y;
   public final float offset;

   public ElementOffset(int x, int y, float offset) {
      this.x = x;
      this.y = y;
      this.offset = offset;
   }

   @Override
   public String toString() {
      return "HudColorStop[x=" + this.x + ", y=" + this.y + ", offset=" + this.offset + "]";
   }

   @Override
   public int hashCode() {
      int result = 0;
      result = 31 * result + Integer.hashCode(this.x);
      result = 31 * result + Integer.hashCode(this.y);
      return 31 * result + Float.hashCode(this.offset);
   }

   @Override
   public boolean equals(Object that) {
      if (this == that) {
         return true;
      } else {
         return !(that instanceof ElementOffset other) ? false : this.x == other.x && this.y == other.y && Float.compare(this.offset, other.offset) == 0;
      }
   }

   public int x() {
      return this.x;
   }

   public int y() {
      return this.y;
   }

   public float offset() {
      return this.offset;
   }
}
