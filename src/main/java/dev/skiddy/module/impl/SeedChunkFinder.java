package dev.skiddy.module.impl;

import dev.skiddy.event.ChunkDataEvent;
import dev.skiddy.event.Render3DEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldJoinEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.notification.Notifications;
import dev.skiddy.render.BoxRenderMode;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.Setting;
import dev.skiddy.setting.StringSetting;
import dev.skiddy.util.WorldUtils;
import dev.skiddy.util.world.CachedBlockReader;
import java.util.HashSet;
import java.util.Iterator;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.RandomSplitter;
import net.minecraft.util.math.random.Xoroshiro128PlusPlusRandom;
import net.minecraft.world.chunk.WorldChunk;

public class SeedChunkFinder extends Module {
   private StringSetting serverSeed;
   private final double[] chances = new double[]{1.0, 0.875, 0.75, 0.625, 0.5, 0.375, 0.25, 0.125};
   private RandomSplitter deepslate;
   private ExecutorService scanner;
   private HashSet<ChunkPos> found;

   @Override
   public void init() {
      this.setModuleInfo(152, -1, ModuleCategory.BASEFINDING);
      this.serverSeed = new StringSetting(42, "");
      Setting[] settings = new Setting[]{this.serverSeed};
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      String seedText = this.serverSeed.getValue().trim();
      if (seedText.isEmpty()) {
         this.disableWithMessage("Set a Server Seed before enabling.");
      } else {
         long seedValue;
         try {
            seedValue = Long.parseLong(seedText);
         } catch (NumberFormatException e) {
            this.disableWithMessage("Server Seed must be a valid 64-bit number.");
            return;
         }

         this.scanner = Executors.newSingleThreadExecutor();
         this.deepslate = new Xoroshiro128PlusPlusRandom(seedValue).nextSplitter().split("minecraft:deepslate").nextSplitter();
         this.found = new HashSet<>();
         if (this.client.player != null && this.client.world != null) {
            this.scanLoaded();
         }

         super.onEnable();
      }
   }

   @Override
   public void onDisable() {
      if (this.scanner != null && !this.scanner.isShutdown()) {
         this.scanner.shutdownNow();
      }

      super.onDisable();
   }

   @Subscribe
   public void onWorldJoin(WorldJoinEvent event) {
      this.found.clear();
   }

   @Subscribe
   public void onChunkData(ChunkDataEvent event) {
      WorldChunk chunk = this.client.world.getChunk(event.packet.getChunkX(), event.packet.getChunkZ());
      this.queueScan(chunk);
   }

   @Subscribe
   public void onRender3D(Render3DEvent event) {
      Iterator<ChunkPos> iterator = this.found.iterator();

      while (iterator.hasNext()) {
         ChunkPos pos = iterator.next();
         if (!this.client.world.isChunkLoaded(pos.x, pos.z)) {
            iterator.remove();
         } else {
            double minX = pos.getStartX();
            double minZ = pos.getStartZ();
            double maxX = minX + 16.0;
            double maxZ = minZ + 16.0;
            Color color = new Color(0, 255, 0, 100);
            event.renderer.box(minX, 63.0, minZ, maxX, 63.1F, maxZ, color, color, BoxRenderMode.Sides, 0);
         }
      }
   }

   private void scanLoaded() {
      for (WorldChunk chunk : WorldUtils.loadedChunks()) {
         this.queueScan(chunk);
      }
   }

   private void queueScan(WorldChunk chunk) {
      this.scanner.submit(() -> this.scan(chunk));
   }

   private boolean isExpectedDeepslate(int x, int y, int z) {
      if (y >= 8) {
         return false;
      } else {
         return y <= 0 ? true : this.deepslate.split(x, y, z).nextFloat() < this.chances[y];
      }
   }

   private void scan(WorldChunk chunk) {
      ChunkPos pos = chunk.getPos();
      int startX = pos.getStartX();
      int startZ = pos.getStartZ();
      int maxY = (int)this.getDataValue(0L);
      CachedBlockReader reader = new CachedBlockReader();

      for (int x = startX; x < startX + 16; x++) {
         for (int z = startZ; z < startZ + 16; z++) {
            for (int y = 1; y < maxY; y++) {
               Block block = reader.getBlockState(x, y, z).getBlock();
               if (!this.isExpectedDeepslate(x, y, z) && block == Blocks.DEEPSLATE) {
                  if (this.found.add(pos)) {
                     Notifications.success("ChunkFinder", "X: " + startX + " Z: " + startZ);
                  }

                  return;
               }
            }
         }
      }
   }
}
