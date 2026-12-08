package dev.skiddy.render.text;

import java.io.InputStream;
import java.nio.file.Path;

public class SystemFontSource extends FontSource {
   private final Path path;

   public SystemFontSource(FontInfo fontInfo, Path path) {
      super(fontInfo);
      this.path = path;
   }

   @Override
   public InputStream open() {
      if (!this.path.toFile().exists()) {
         throw new RuntimeException("Tried to load font that no longer exists.");
      } else {
         InputStream inputStream = Fonts.open(this.path.toFile());
         if (inputStream == null) {
            throw new RuntimeException("Failed to load font from " + this.path + ".");
         } else {
            return inputStream;
         }
      }
   }

   @Override
   public String toString() {
      return super.toString() + " (" + this.path.toString() + ")";
   }
}
