package dev.skiddy.util.world;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.world.chunk.ChunkNibbleArray;

public class LightSectionCache {
   private static final Long2ObjectOpenHashMap<LightSection> sections = new Long2ObjectOpenHashMap<>();
   private static int version;

   private LightSectionCache() {
   }

   public static void update(long sectionPos, ChunkNibbleArray light) {
      if (light != null && !light.isUninitialized()) {
         sections.put(sectionPos, new LightSection((byte[])light.asByteArray().clone(), ++version));
      } else {
         sections.remove(sectionPos);
      }
   }

   public static void removeChunk(int chunkX, int chunkZ) {
      sections.keySet().removeIf(sectionPos -> isInChunk(chunkX, chunkZ, sectionPos));
   }

   public static void clear() {
      sections.clear();
   }

   public static LightSection get(long sectionPos) {
      return sections.get(sectionPos);
   }

   public static Long2ObjectMap<LightSection> sections() {
      return sections;
   }

   public static int nibble(byte[] data, int x, int y, int z) {
      int index = y << 8 | z << 4 | x;
      return data[index >> 1] >> ((index & 1) << 2) & 15;
   }

   private static boolean isInChunk(int chunkX, int chunkZ, long sectionPos) {
      return ChunkSectionPos.unpackX(sectionPos) != chunkX ? false : ChunkSectionPos.unpackZ(sectionPos) == chunkZ;
   }
}
