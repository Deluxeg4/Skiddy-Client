package dev.skiddy.render.text;

import dev.skiddy.gui.GuiScale;
import dev.skiddy.module.impl.NameProtect;
import dev.skiddy.render.MeshRenderer;
import dev.skiddy.render.RenderPipelines;
import dev.skiddy.render.color.Color;
import java.nio.ByteBuffer;
import java.util.LinkedHashMap;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.BufferUtils;

public class CustomFontTextRenderer implements TextRenderer {
   private static final int[] PIXEL_SIZES = new int[]{12, 18, 24, 36, 54, 96};
   public final FontSource fontSource;
   private final ByteBuffer fontData;
   private final LinkedHashMap<Integer, GlyphCache> atlases = new LinkedHashMap<>(8, 0.75F, true);
   private final Color scratchColor = new Color(0, 0, 0, 0);
   private boolean building;
   private double scale = 1.0;
   private double alpha = 1.0;

   public CustomFontTextRenderer(FontSource fontSource) {
      this.fontSource = fontSource;
      byte[] data = Fonts.readAll(fontSource.open());
      if (data.length == 0) {
         throw new IllegalArgumentException("Empty font");
      }

      this.fontData = BufferUtils.createByteBuffer(data.length).put(data).flip();
   }

   private GlyphCache atlasFor(double scale) {
      double size = Math.max(8.0, Math.min(96.0, 18.0 * scale * GuiScale.getRenderScale()));
      int pixelSize = PIXEL_SIZES[PIXEL_SIZES.length - 1];

      for (int candidate : PIXEL_SIZES) {
         if (size <= candidate) {
            pixelSize = candidate;
            break;
         }
      }

      GlyphCache atlas = this.atlases.get(pixelSize);
      if (atlas != null) {
         return atlas;
      }

      GlyphCache created = new GlyphCache(this.fontData, pixelSize);
      this.atlases.put(pixelSize, created);
      return created;
   }

   public void preload() {
      for (int index = 0; index < PIXEL_SIZES.length - 1; index++) {
         int pixelSize = PIXEL_SIZES[index];
         if (!this.atlases.containsKey(pixelSize)) {
            try {
               this.atlases.put(pixelSize, new GlyphCache(this.fontData, pixelSize));
            } catch (RuntimeException exception) {
               System.err.println("[Skiddy] Atlas warm-up failed at " + pixelSize + "px: " + exception.getMessage());
            }
         }
      }
   }

   @Override
   public void setAlpha(double alpha) {
      this.alpha = Math.max(0.0, Math.min(1.0, alpha));
   }

   @Override
   public void begin(double scale) {
      if (this.building) {
         throw new IllegalStateException("Text batch already open");
      }

      this.scale = scale;
      this.building = true;
   }

   @Override
   public double getWidth(String text, int length2, boolean shadow) {
      int length = Math.max(0, Math.min(text.length(), length2));
      if (length > 0 && length < text.length() && Character.isHighSurrogate(text.charAt(length - 1))) {
         length--;
      }

      return this.getWidth(text.substring(0, length), shadow, this.scale);
   }

   @Override
   public double getWidth(String text, boolean shadow, double scale) {
      if (!text.isEmpty() && !(scale <= 0.0)) {
         String shown = NameProtect.replace(text);
         GlyphCache atlas = this.atlasFor(scale);
         double width = atlas.getWidth(shown);
         return width * (18.0 * scale / atlas.fontAtlas.getHeight()) + (shadow ? Math.max(1.0, scale) : 0.0);
      } else {
         return 0.0;
      }
   }

   @Override
   public double getHeight(boolean shadow) {
      return this.getHeight(shadow, this.scale);
   }

   public double baseline(double scale) {
      GlyphCache atlas = this.atlasFor(scale);
      return atlas.fontAtlas.baseline() * (18.0 * scale / atlas.fontAtlas.getHeight());
   }

   @Override
   public double centerOffset(String text, double scale) {
      GlyphCache atlas = this.atlasFor(scale);
      return atlas.fontAtlas.centerOffset(NameProtect.replace(text)) * (18.0 * scale / atlas.fontAtlas.getHeight());
   }

   @Override
   public double getHeight(boolean shadow, double scale) {
      return 18.0 * scale + (shadow ? Math.max(1.0, scale) : 0.0);
   }

   @Override
   public double draw(String text, double x, double y, Color color, boolean shadow) {
      return this.render(text, x, y, color, shadow);
   }

   public double render(String text, double x, double y, Color color, boolean shadow) {
      return this.render(text, x, y, color, shadow, this.scale);
   }

   @Override
   public double draw(String text, double x, double y, Color color, boolean shadow, double scale) {
      return this.render(text, x, y, color, shadow, scale);
   }

   public double render(String text, double x, double y, Color color, boolean shadow, double scale) {
      if (!text.isEmpty() && !(scale <= 0.0) && color.a > 0) {
         boolean openedHere = !this.building;
         if (openedHere) {
            this.begin();
         }

         double result;
         try {
            GlyphCache atlas = this.atlasFor(scale);
            if (!atlas.dirty) {
               atlas.meshBuilder.begin();
               atlas.dirty = true;
            }

            atlas.meshBuilder.alpha = this.alpha;
            String shown = NameProtect.replace(text);
            double glyphScale = 18.0 * scale / atlas.fontAtlas.getHeight();
            if (shadow) {
               double offset = Math.max(1.0, scale);
               atlas.fontAtlas.render(atlas.meshBuilder, shown, x + offset, y + offset, this.scratchColor.set(0, 0, 0, (int)(color.a * 0.65)), glyphScale);
            }

            result = atlas.fontAtlas.render(atlas.meshBuilder, shown, x, y, color, glyphScale);
         } catch (Throwable exception) {
            if (openedHere) {
               this.end();
            }

            throw exception;
         }

         if (openedHere) {
            this.end();
         }

         return result;
      } else {
         return x;
      }
   }

   @Override
   public boolean isBuilding() {
      return this.building;
   }

   private void uploadAtlases() {
      for (GlyphCache atlas : this.atlases.values()) {
         if (atlas.dirty) {
            try {
               atlas.meshBuilder.end();
               MeshRenderer.begin()
                  .attachments(MinecraftClient.getInstance().getFramebuffer())
                  .pipeline(RenderPipelines.UI_TEXT)
                  .mesh(atlas.meshBuilder)
                  .sampler("u_Texture", atlas.fontAtlas.texture.getGlTextureView(), atlas.fontAtlas.texture.getSampler())
                  .end();
            } finally {
               atlas.dirty = false;
            }
         }
      }
   }

   @Override
   public void end() {
      if (!this.building) {
         throw new IllegalStateException("Text batch is not open");
      }

      try {
         this.uploadAtlases();
      } finally {
         this.building = false;
         this.scale = 1.0;
      }
   }

   public void close() {
      for (GlyphCache value : this.atlases.values()) {
         value.fontAtlas.texture.close();
      }

      this.atlases.clear();
      this.building = false;
   }
}
