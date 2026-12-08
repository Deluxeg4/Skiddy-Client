package dev.skiddy.module.impl;

import dev.skiddy.event.Render3DEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.ColorPaletteSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.world.LightScanTask;
import dev.skiddy.util.world.LightSection;
import dev.skiddy.util.world.LightSectionCache;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry;
import java.util.Arrays;
import net.minecraft.util.math.ChunkSectionPos;

public class LightFinder extends Module {
   private static final int[] DIRECTION_X = new int[]{0, 0, 0, 0, -1, 1};
   private static final int[] DIRECTION_Y = new int[]{1, -1, 0, 0, 0, 0};
   private static final int[] DIRECTION_Z = new int[]{0, 0, -1, 1, 0, 0};
   private static final byte[] FACE_BITS = new byte[]{2, 4, 8, 16, 32, 64};
   private ColorPaletteSetting color;
   private NumberSetting alpha;
   private NumberSetting renderDistance;
   private BooleanSetting shadeByLevel;
   private final Color[] levelColors = new Color[16];
   private final Long2ObjectOpenHashMap<LightScanTask> tasks = new Long2ObjectOpenHashMap<>();

   @Override
   public void init() {
      this.setModuleInfo(157, -1, ModuleCategory.BASEFINDING);
      this.color = new ColorPaletteSetting(40, 255, 255, 51);
      this.alpha = new NumberSetting(130, 0.0, 255.0, 76.0, 1.0);
      this.renderDistance = new NumberSetting(87, 1.0, 32.0, 8.0, 1.0);
      this.shadeByLevel = new BooleanSetting(200, true);
      Setting[] settings = new Setting[]{this.color, this.alpha, this.renderDistance, this.shadeByLevel};
      this.addSettings(settings);
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.tasks.clear();
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.world != null && this.client.player != null) {
         int chunkX = this.client.player.getBlockX() >> 4;
         int chunkZ = this.client.player.getBlockZ() >> 4;
         int radius = this.renderDistance.getInt();
         this.tasks.keySet().removeIf(posx -> isStale(chunkX, chunkZ, radius, posx));
         int limit = (int)this.getDataValue(0L);
         int updated = 0;

         for (Entry<LightSection> entry : LightSectionCache.sections().long2ObjectEntrySet()) {
            if (updated >= limit) {
               break;
            }

            long pos = entry.getLongKey();
            if (ChunkSectionPos.unpackY(pos) < 0 && isInRange(pos, chunkX, chunkZ, radius)) {
               LightSection section = entry.getValue();
               LightScanTask cached = this.tasks.get(pos);
               if (cached == null || cached.version != section.version() || cached.dirty) {
                  this.tasks.put(pos, new LightScanTask(section.version(), findLights(pos, section.data())));
                  updated++;
                  if (cached == null || cached.version != section.version()) {
                     for (int dir = 0; dir < 6; dir++) {
                        LightScanTask neighbour = this.tasks.get(ChunkSectionPos.offset(pos, DIRECTION_X[dir], DIRECTION_Y[dir], DIRECTION_Z[dir]));
                        if (neighbour != null) {
                           neighbour.dirty = true;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @Subscribe
   public void onRender3D(Render3DEvent event) {
      if (this.client.world != null && this.client.player != null) {
         this.updateColors();

         for (Entry<LightScanTask> entry : this.tasks.long2ObjectEntrySet()) {
            long pos = entry.getLongKey();
            int baseX = ChunkSectionPos.unpackX(pos) << 4;
            int baseY = ChunkSectionPos.unpackY(pos) << 4;
            int baseZ = ChunkSectionPos.unpackZ(pos) << 4;

            for (int packed : entry.getValue().lights) {
               int local = packed & 4095;
               int x = baseX + (local & 15);
               int z = baseZ + (local >> 4 & 15);
               int y = baseY + (local >> 8);
               event.renderer.filledBlock(x, y, z, this.levelColors[packed >> 12 & 15], packed >> 16);
            }
         }
      }
   }

   private static boolean isInRange(long pos, int chunkX, int chunkZ, int radius) {
      return Math.abs(ChunkSectionPos.unpackX(pos) - chunkX) <= radius && Math.abs(ChunkSectionPos.unpackZ(pos) - chunkZ) <= radius;
   }

   private static int[] findLights(long pos, byte[] data) {
      int sectionY = ChunkSectionPos.unpackY(pos);
      int[] result = new int[256];
      int count = 0;

      for (int y = 0; y < 16; y++) {
         for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
               int light = LightSectionCache.nibble(data, x, y, z);
               if (light != 0) {
                  int faces = 0;

                  for (int dir = 0; dir < 6; dir++) {
                     if (isLit(pos, data, x + DIRECTION_X[dir], y + DIRECTION_Y[dir], z + DIRECTION_Z[dir], sectionY)) {
                        faces |= FACE_BITS[dir];
                     }
                  }

                  if (faces != 126) {
                     if (count == result.length) {
                        result = Arrays.copyOf(result, count * 2);
                     }

                     result[count++] = x | z << 4 | y << 8 | light << 12 | faces << 16;
                  }
               }
            }
         }
      }

      return count == result.length ? result : Arrays.copyOf(result, count);
   }

   private static boolean isLit(long pos, byte[] data, int x, int y, int z, int sectionY) {
      if ((x | y | z) >= 0 && x < 16 && y < 16 && z < 16) {
         return LightSectionCache.nibble(data, x, y, z) > 0;
      }

      int sectionDx = x >> 4;
      int sectionDy = y >> 4;
      int sectionDz = z >> 4;
      if (sectionY + sectionDy >= 0) {
         return false;
      }

      LightSection neighbour = LightSectionCache.get(ChunkSectionPos.offset(pos, sectionDx, sectionDy, sectionDz));
      return neighbour == null ? false : LightSectionCache.nibble(neighbour.data(), x & 15, y & 15, z & 15) > 0;
   }

   private void updateColors() {
      int red = this.color.getRed();
      int green = this.color.getGreen();
      int blue = this.color.getBlue();
      int alpha = this.alpha.getInt();
      boolean fade = this.shadeByLevel.isValue();

      for (int level = 1; level < this.levelColors.length; level++) {
         float factor = fade ? 0.25F + 0.75F * (level / 15.0F) : 1.0F;
         Color color = this.levelColors[level];
         if (color == null) {
            this.levelColors[level] = new Color((int)(red * factor), (int)(green * factor), (int)(blue * factor), alpha);
         } else {
            color.set((int)(red * factor), (int)(green * factor), (int)(blue * factor), alpha);
         }
      }
   }

   private static boolean isStale(int chunkX, int chunkZ, int radius, long pos) {
      return LightSectionCache.get(pos) == null ? true : !isInRange(pos, chunkX, chunkZ, radius);
   }
}
