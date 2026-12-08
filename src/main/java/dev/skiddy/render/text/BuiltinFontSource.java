package dev.skiddy.render.text;

import java.io.InputStream;

public class BuiltinFontSource extends FontSource {
   private final String name;

   public BuiltinFontSource(FontInfo fontInfo, String name) {
      super(fontInfo);
      this.name = name;
   }

   @Override
   public InputStream open() {
      InputStream inputStream = Fonts.openBuiltin(this.name);
      if (inputStream == null) {
         throw new RuntimeException("Failed to load builtin font " + this.name + ".");
      } else {
         return inputStream;
      }
   }

   @Override
   public String toString() {
      return super.toString() + " (builtin)";
   }
}
