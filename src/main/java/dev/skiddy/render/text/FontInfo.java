package dev.skiddy.render.text;

public record FontInfo(String family, FontType type) {
   @Override
   public String toString() {
      return this.family + " " + this.type;
   }

   public boolean matches(FontInfo other) {
      if (this == other) {
         return true;
      } else {
         return other != null && this.family != null && this.type != null ? this.family.equals(other.family) && this.type == other.type : false;
      }
   }

   public String getFamily() {
      return this.family;
   }
}
