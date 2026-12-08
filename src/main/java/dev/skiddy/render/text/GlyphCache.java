package dev.skiddy.render.text;

import dev.skiddy.render.MeshBuilder;
import dev.skiddy.render.RenderPipelines;
import java.nio.ByteBuffer;
import java.util.LinkedHashMap;

public class GlyphCache {
   public final FontAtlas fontAtlas;
   public final MeshBuilder meshBuilder = new MeshBuilder(RenderPipelines.UI_TEXT);
   public final LinkedHashMap<String, Double> widthCache = new LinkedHashMap<>(128, 0.75F, true);
   public boolean dirty;

   public GlyphCache(ByteBuffer fontData, int size) {
      this.fontAtlas = new FontAtlas(fontData, size);
   }

   public double getWidth(String text) {
      if (text.length() > 128) {
         return this.fontAtlas.getWidth(text, text.length());
      }

      Double cached = this.widthCache.get(text);
      if (cached != null) {
         return cached;
      }

      double width = this.fontAtlas.getWidth(text, text.length());
      if (this.widthCache.size() >= 512) {
         this.widthCache.remove(this.widthCache.keySet().iterator().next());
      }

      this.widthCache.put(text, width);
      return width;
   }
}
