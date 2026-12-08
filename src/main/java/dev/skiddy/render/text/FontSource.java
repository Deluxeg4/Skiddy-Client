package dev.skiddy.render.text;

import java.io.InputStream;

public abstract class FontSource {
   public final FontInfo info;

   public FontSource(FontInfo fontInfo) {
      this.info = fontInfo;
   }

   public abstract InputStream open();

   @Override
   public String toString() {
      return this.info.toString();
   }
}
