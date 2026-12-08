package dev.skiddy.render.text;

public enum FontType {
   Regular,
   Bold,
   Italic,
   BoldItalic;

   public static FontType fromName(String name) {
      return switch (name) {
         case "Bold" -> Bold;
         case "Italic" -> Italic;
         case "Bold Italic", "BoldItalic" -> BoldItalic;
         default -> Regular;
      };
   }

   @Override
   public String toString() {
      return switch (this) {
         case Bold -> "Bold";
         case Italic -> "Italic";
         case BoldItalic -> "Bold Italic";
         default -> "Regular";
      };
   }
}
