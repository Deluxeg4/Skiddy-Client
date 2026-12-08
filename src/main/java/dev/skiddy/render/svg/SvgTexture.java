package dev.skiddy.render.svg;

import dev.skiddy.render.WritableTexture;
import java.util.Objects;

public final class SvgTexture {
   public final WritableTexture writableTexture;

   public SvgTexture(WritableTexture writableTexture) {
      this.writableTexture = writableTexture;
   }

   @Override
   public String toString() {
      return "SvgTexture[writableTexture=" + this.writableTexture + "]";
   }

   @Override
   public int hashCode() {
      int result = 0;
      return 31 * result + Objects.hashCode(this.writableTexture);
   }

   @Override
   public boolean equals(Object that) {
      if (this == that) {
         return true;
      } else {
         return that instanceof SvgTexture other ? Objects.equals(this.writableTexture, other.writableTexture) : false;
      }
   }

   public WritableTexture getWritableTexture() {
      return this.writableTexture;
   }
}
