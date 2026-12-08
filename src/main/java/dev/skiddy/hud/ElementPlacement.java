package dev.skiddy.hud;

import java.util.Objects;

public final class ElementPlacement {
   public final String id;
   public final float x;
   public final float y;
   public final float width;
   public final boolean custom;

   public ElementPlacement(String id, float x, float y, float width, boolean custom) {
      this.id = id;
      this.x = x;
      this.y = y;
      this.width = width;
      this.custom = custom;
   }

   @Override
   public String toString() {
      return "ArmorEntry[id=" + this.id + ", x=" + this.x + ", y=" + this.y + ", width=" + this.width + ", custom=" + this.custom + "]";
   }

   @Override
   public int hashCode() {
      int result = 0;
      result = 31 * result + Objects.hashCode(this.id);
      result = 31 * result + Float.hashCode(this.x);
      result = 31 * result + Float.hashCode(this.y);
      result = 31 * result + Float.hashCode(this.width);
      return 31 * result + Boolean.hashCode(this.custom);
   }

   @Override
   public boolean equals(Object that) {
      if (this == that) {
         return true;
      } else {
         return !(that instanceof ElementPlacement other)
            ? false
            : Objects.equals(this.id, other.id)
               && Float.compare(this.x, other.x) == 0
               && Float.compare(this.y, other.y) == 0
               && Float.compare(this.width, other.width) == 0
               && this.custom == other.custom;
      }
   }

   public String id() {
      return this.id;
   }

   public float x() {
      return this.x;
   }

   public float y() {
      return this.y;
   }

   public float width() {
      return this.width;
   }

   public boolean custom() {
      return this.custom;
   }
}
