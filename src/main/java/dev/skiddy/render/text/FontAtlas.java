package dev.skiddy.render.text;

import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.TextureFormat;
import dev.skiddy.render.MeshBuilder;
import dev.skiddy.render.WritableTexture;
import dev.skiddy.render.color.Color;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.stb.STBTTFontinfo;
import org.lwjgl.stb.STBTTPackContext;
import org.lwjgl.stb.STBTTPackRange;
import org.lwjgl.stb.STBTTPackedchar;
import org.lwjgl.stb.STBTruetype;
import org.lwjgl.stb.STBTTPackedchar.Buffer;
import org.lwjgl.system.MemoryStack;

public class FontAtlas {
   private final int height;
   public final WritableTexture texture;
   private final int size;
   private final float scale;
   private final float ascent;
   private final Int2ObjectOpenHashMap<Glyph> glyphs = new Int2ObjectOpenHashMap<>();

   public FontAtlas(ByteBuffer fontData, int size) {
      this.size = size;
      this.height = size > 54 ? 4096 : 2048;
      STBTTFontinfo fontInfo = STBTTFontinfo.create();
      if (!STBTruetype.stbtt_InitFont(fontInfo, fontData)) {
         throw new IllegalArgumentException("Invalid font data");
      }

      ByteBuffer pixels = BufferUtils.createByteBuffer(this.height * this.height);
      Buffer[] charData = new Buffer[]{
         STBTTPackedchar.create(95),
         STBTTPackedchar.create(96),
         STBTTPackedchar.create(128),
         STBTTPackedchar.create(144),
         STBTTPackedchar.create(256),
         STBTTPackedchar.create(1),
         STBTTPackedchar.create(23)
      };
      STBTTPackContext packContext = STBTTPackContext.create();
      STBTruetype.stbtt_PackBegin(packContext, pixels, this.height, this.height, 0, 1);
      STBTruetype.stbtt_PackSetOversampling(packContext, 2, 2);
      org.lwjgl.stb.STBTTPackRange.Buffer ranges = STBTTPackRange.create(charData.length);
      ranges.put(STBTTPackRange.create().set(size, 32, null, 95, charData[0], (byte)2, (byte)2));
      ranges.put(STBTTPackRange.create().set(size, 160, null, 96, charData[1], (byte)2, (byte)2));
      ranges.put(STBTTPackRange.create().set(size, 256, null, 128, charData[2], (byte)2, (byte)2));
      ranges.put(STBTTPackRange.create().set(size, 880, null, 144, charData[3], (byte)2, (byte)2));
      ranges.put(STBTTPackRange.create().set(size, 1024, null, 256, charData[4], (byte)2, (byte)2));
      ranges.put(STBTTPackRange.create().set(size, 8734, null, 1, charData[5], (byte)2, (byte)2));
      ranges.put(STBTTPackRange.create().set(size, 8208, null, 23, charData[6], (byte)2, (byte)2));
      ranges.flip();
      boolean packed = STBTruetype.stbtt_PackFontRanges(packContext, fontData, 0, ranges);
      STBTruetype.stbtt_PackEnd(packContext);
      if (!packed) {
         throw new IllegalArgumentException("Font atlas does not fit: " + size);
      }

      this.texture = new WritableTexture(this.height, this.height, TextureFormat.RED8, FilterMode.LINEAR, FilterMode.LINEAR);

      try {
         this.texture.upload(pixels);
      } catch (RuntimeException e) {
         this.texture.close();
         throw e;
      }

      this.scale = STBTruetype.stbtt_ScaleForPixelHeight(fontInfo, size);

      try (MemoryStack stack = MemoryStack.stackPush()) {
         IntBuffer ascentBuffer = stack.mallocInt(1);
         STBTruetype.stbtt_GetFontVMetrics(fontInfo, ascentBuffer, null, null);
         this.ascent = ascentBuffer.get(0);
      }

      for (int range = 0; range < charData.length; range++) {
         Buffer chars = charData[range];
         int firstCodepoint = ranges.get(range).first_unicode_codepoint_in_range();

         for (int i = 0; i < chars.capacity(); i++) {
            STBTTPackedchar packedChar = chars.get(i);
            float invWidth = 1.0F / this.height;
            float invHeight = 1.0F / this.height;
            this.glyphs
               .put(
                  i + firstCodepoint,
                  new Glyph(
                     packedChar.xoff(),
                     packedChar.yoff(),
                     packedChar.xoff2(),
                     packedChar.yoff2(),
                     packedChar.x0() * invWidth,
                     packedChar.y0() * invHeight,
                     packedChar.x1() * invWidth,
                     packedChar.y1() * invHeight,
                     packedChar.xadvance()
                  )
               );
         }
      }
   }

   public double getWidth(String text, int length) {
      double width = 0.0;
      int index = 0;

      while (index < length) {
         int codepoint = text.codePointAt(index);
         index += Character.charCount(codepoint);
         Glyph glyph = this.glyphs.get(codepoint);
         if (glyph == null) {
            glyph = this.glyphs.get(63);
         }

         width += glyph.xAdvance();
      }

      return width;
   }

   public int getHeight() {
      return this.size;
   }

   public double baseline() {
      Glyph glyph = this.glyphs.get(72);
      return this.ascent * this.scale + (glyph.y0() + glyph.y1()) * 0.5;
   }

   public double centerOffset(String text) {
      double minY = Double.POSITIVE_INFINITY;
      double maxY = Double.NEGATIVE_INFINITY;
      int index = 0;

      while (index < text.length()) {
         int codepoint = text.codePointAt(index);
         index += Character.charCount(codepoint);
         Glyph glyph = this.glyphs.get(codepoint);
         if (glyph == null) {
            glyph = this.glyphs.get(63);
         }

         if (glyph.u0() != glyph.u1() && glyph.v0() != glyph.v1()) {
            minY = Math.min(minY, glyph.y0());
            maxY = Math.max(maxY, glyph.y1());
         }
      }

      return Double.isFinite(minY) ? this.ascent * this.scale + (minY + maxY) * 0.5 : this.baseline();
   }

   public double render(MeshBuilder mesh, String text, double x, double y, Color color, double glyphScale) {
      double baseY = y + this.ascent * this.scale * glyphScale;
      int length = text.length();
      mesh.reserve(Math.multiplyExact(length, 4), Math.multiplyExact(length, 6));
      int index = 0;

      while (index < length) {
         int codepoint = text.codePointAt(index);
         index += Character.charCount(codepoint);
         Glyph glyph = this.glyphs.get(codepoint);
         if (glyph == null) {
            glyph = this.glyphs.get(63);
         }

         int topLeft = mesh.vec2(x + glyph.x0() * glyphScale, baseY + glyph.y0() * glyphScale).vec2(glyph.u0(), glyph.v0()).color(color).next();
         int bottomLeft = mesh.vec2(x + glyph.x0() * glyphScale, baseY + glyph.y1() * glyphScale).vec2(glyph.u0(), glyph.v1()).color(color).next();
         int bottomRight = mesh.vec2(x + glyph.x1() * glyphScale, baseY + glyph.y1() * glyphScale).vec2(glyph.u1(), glyph.v1()).color(color).next();
         int topRight = mesh.vec2(x + glyph.x1() * glyphScale, baseY + glyph.y0() * glyphScale).vec2(glyph.u1(), glyph.v0()).color(color).next();
         mesh.quad(topLeft, bottomLeft, bottomRight, topRight);
         x += glyph.xAdvance() * glyphScale;
      }

      return x;
   }
}
