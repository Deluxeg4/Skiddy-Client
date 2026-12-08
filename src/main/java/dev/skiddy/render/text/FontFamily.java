package dev.skiddy.render.text;

import java.util.ArrayList;
import java.util.List;

public class FontFamily {
   private final String name;
   private final List<FontSource> sources = new ArrayList<>();

   public FontFamily(String name) {
      this.name = name;
   }

   public boolean addSource(FontSource source) {
      return this.sources.add(source);
   }

   public boolean has(FontType type) {
      return this.get(type) != null;
   }

   public FontSource get(FontType type) {
      if (type == null) {
         return null;
      }

      for (FontSource source : this.sources) {
         if (source.info.type().equals(type)) {
            return source;
         }
      }

      return null;
   }

   public String getName() {
      return this.name;
   }
}
