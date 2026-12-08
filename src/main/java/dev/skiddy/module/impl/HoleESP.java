package dev.skiddy.module.impl;

import dev.skiddy.event.ChunkDataEvent;
import dev.skiddy.event.Render3DEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldJoinEvent;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.render.BoxRenderMode;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.Hole;
import dev.skiddy.util.world.BlockPosMath;
import dev.skiddy.util.world.BlockStateChecks;
import dev.skiddy.util.world.ChunkLightReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;

public class HoleESP extends Module {
   private NumberSetting renderDistance;
   private NumberSetting minDepth;
   private BooleanSetting n1x1Holes;
   private BooleanSetting n3x1Holes;
   private NumberSetting alpha;
   private final Map<ChunkPos, List<Hole>> singleHoles = new ConcurrentHashMap<>();
   private final Map<ChunkPos, List<Hole>> wideHoles = new ConcurrentHashMap<>();
   private final Set<ChunkPos> single = ConcurrentHashMap.newKeySet();
   private ExecutorService scanner;
   private RegistryKey<World> registryKey;
   private volatile int generation;
   private int tickCounter;

   @Override
   public void init() {
      this.setModuleInfo(226, -1, ModuleCategory.BASEFINDING);
      this.renderDistance = new NumberSetting(154, 1.0, 32.0, 8.0, 1.0);
      this.minDepth = new NumberSetting(81, 1.0, 20.0, 4.0, 1.0);
      this.n1x1Holes = new BooleanSetting(231, true);
      this.n3x1Holes = new BooleanSetting(99, true);
      this.alpha = new NumberSetting(249, 1.0, 255.0, 120.0, 1.0);
      Setting[] settings = new Setting[]{this.renderDistance, this.minDepth, this.n1x1Holes, this.n3x1Holes, this.alpha};
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      this.clearResults();
      this.scanner = Executors.newSingleThreadExecutor();
      this.registryKey = this.client.world != null ? this.client.world.getRegistryKey() : null;
      this.queueLoadedChunk();
      super.onEnable();
   }

   @Override
   public void onDisable() {
      if (this.scanner != null) {
         this.scanner.shutdownNow();
         this.scanner = null;
      }

      this.clearResults();
      this.registryKey = null;
      super.onDisable();
   }

   @Subscribe
   public void onWorldJoin(WorldJoinEvent event) {
      this.clearResults();
      this.registryKey = null;
   }

   @Subscribe
   public void onChunkData(ChunkDataEvent event) {
      if (this.client.world != null) {
         int chunkX = event.packet.getChunkX();
         int chunkZ = event.packet.getChunkZ();
         if (this.isInRange(chunkX, chunkZ)) {
            ChunkPos chunkPos = new ChunkPos(chunkX, chunkZ);
            this.forget(chunkPos);
            this.scheduleScan(chunkPos);
         }
      }
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.world != null && this.client.player != null) {
         RegistryKey<World> dimension = this.client.world.getRegistryKey();
         if (dimension != this.registryKey) {
            this.clearResults();
            this.registryKey = dimension;
         }

         int ticks = this.tickCounter + 1;
         this.tickCounter = ticks;
         if (ticks >= 20) {
            this.tickCounter = 0;
            this.removeOutOfRange();
            this.queueLoadedChunk();
         }
      }
   }

   @Subscribe
   public void onRender3D(Render3DEvent event) {
      if (this.client.world != null && this.client.player != null) {
         int boxAlpha = this.alpha.getInt();
         Color singleColor = new Color(255, 0, 0, boxAlpha);
         Color wideColor = new Color(255, 165, 0, boxAlpha);
         if (this.n1x1Holes.isValue()) {
            for (Entry<ChunkPos, List<Hole>> entry : this.singleHoles.entrySet()) {
               ChunkPos chunkPos = entry.getKey();
               if (this.isInRange(chunkPos.x, chunkPos.z)) {
                  for (Hole hole : entry.getValue()) {
                     event.renderer
                        .box(hole.x(), hole.startY(), hole.z(), hole.x() + 1, hole.endY(), hole.z() + 1, singleColor, singleColor, BoxRenderMode.Sides, 0);
                  }
               }
            }
         }

         if (this.n3x1Holes.isValue()) {
            for (Entry<ChunkPos, List<Hole>> entry : this.wideHoles.entrySet()) {
               ChunkPos chunkPos = entry.getKey();
               if (this.isInRange(chunkPos.x, chunkPos.z)) {
                  for (Hole hole : entry.getValue()) {
                     event.renderer
                        .box(
                           hole.x(),
                           hole.startY(),
                           hole.z(),
                           hole.x() + hole.width(),
                           hole.endY(),
                           hole.z() + hole.length(),
                           wideColor,
                           wideColor,
                           BoxRenderMode.Sides,
                           0
                        );
                  }
               }
            }
         }
      }
   }

   private void clearResults() {
      this.generation++;
      this.singleHoles.clear();
      this.wideHoles.clear();
      this.single.clear();
      this.tickCounter = 0;
   }

   private boolean isInRange(int chunkX, int chunkZ) {
      return BlockPosMath.isChunkInRange(this.renderDistance, chunkX, chunkZ);
   }

   private void queueLoadedChunk() {
      if (this.client.world != null && this.client.player != null) {
         int range = this.renderDistance.getInt();
         int playerChunkX = this.client.player.getBlockX() >> 4;
         int playerChunkZ = this.client.player.getBlockZ() >> 4;

         for (int chunkX = playerChunkX - range; chunkX <= playerChunkX + range; chunkX++) {
            for (int chunkZ = playerChunkZ - range; chunkZ <= playerChunkZ + range; chunkZ++) {
               if (this.client.world.isChunkLoaded(chunkX, chunkZ)) {
                  this.scheduleScan(new ChunkPos(chunkX, chunkZ));
               }
            }
         }
      }
   }

   private void removeOutOfRange() {
      this.single.removeIf(chunkPos -> this.isOutOfRange(chunkPos));
      this.singleHoles.keySet().removeIf(chunkPos -> this.isOutOfRange(chunkPos));
      this.wideHoles.keySet().removeIf(chunkPos -> this.isOutOfRange(chunkPos));
   }

   private void forget(ChunkPos chunkPos) {
      this.single.remove(chunkPos);
      this.singleHoles.remove(chunkPos);
      this.wideHoles.remove(chunkPos);
   }

   private void scheduleScan(ChunkPos chunkPos) {
      ExecutorService executor = this.scanner;
      if (executor != null && !executor.isShutdown()) {
         if (this.single.add(chunkPos)) {
            int generation = this.generation;
            executor.submit(() -> this.scanChunk(generation, chunkPos));
         }
      }
   }

   private void scanSingle(List<Hole> holes, ChunkLightReader world, int x, int z, int minY, int maxY, int minHeight) {
      int height = 0;
      int startY = 0;

      for (int y = minY; y < maxY; y++) {
         if (BlockStateChecks.isShaft1x1(world, x, y, z)) {
            height++;
            if (startY == 0) {
               startY = y;
            }
         } else {
            if (height >= minHeight) {
               holes.add(new Hole(x, z, startY, startY + height, 1, 1));
            }

            height = 0;
            startY = 0;
         }
      }

      if (height >= minHeight) {
         holes.add(new Hole(x, z, startY, startY + height, 1, 1));
      }
   }

   private void scanWideX(List<Hole> holes, ChunkLightReader world, int x, int z, int minY, int maxY, int minHeight) {
      int height = 0;
      int startY = 0;

      for (int y = minY; y < maxY; y++) {
         if (BlockStateChecks.isShaft3x1(world, x, y, z)) {
            height++;
            if (startY == 0) {
               startY = y;
            }
         } else {
            if (height >= minHeight) {
               holes.add(new Hole(x, z, startY, startY + height, 3, 1));
            }

            height = 0;
            startY = 0;
         }
      }

      if (height >= minHeight) {
         holes.add(new Hole(x, z, startY, startY + height, 3, 1));
      }
   }

   private void scanWideZ(List<Hole> holes, ChunkLightReader world, int x, int z, int minY, int maxY, int minHeight) {
      int height = 0;
      int startY = 0;

      for (int y = minY; y < maxY; y++) {
         if (BlockStateChecks.isShaft1x3(world, x, y, z)) {
            height++;
            if (startY == 0) {
               startY = y;
            }
         } else {
            if (height >= minHeight) {
               holes.add(new Hole(x, z, startY, startY + height, 1, 3));
            }

            height = 0;
            startY = 0;
         }
      }

      if (height >= minHeight) {
         holes.add(new Hole(x, z, startY, startY + height, 1, 3));
      }
   }

   private void scanChunk(int generation, ChunkPos chunkPos) {
      if (generation == this.generation) {
         if (this.client.world != null) {
            if (this.isEnabled()) {
               if (!this.isInRange(chunkPos.x, chunkPos.z)) {
                  this.single.remove(chunkPos);
               } else {
                  int startX = chunkPos.getStartX();
                  int startZ = chunkPos.getStartZ();
                  int bottomY = this.client.world.getBottomY();
                  int worldHeight = this.client.world.getHeight();
                  ChunkLightReader world = new ChunkLightReader(this.client.world);
                  int minHeight = this.minDepth.getInt();
                  int width = (int)this.getDataValue(0L);
                  ArrayList<Hole> singleHoles = new ArrayList<>();
                  ArrayList<Hole> wideHoles = new ArrayList<>();

                  for (int x = startX; x < startX + width; x++) {
                     for (int z = startZ; z < startZ + 16; z++) {
                        if (this.n1x1Holes.isValue()) {
                           this.scanSingle(singleHoles, world, x, z, bottomY, worldHeight, minHeight);
                        }

                        if (this.n3x1Holes.isValue()) {
                           this.scanWideX(wideHoles, world, x, z, bottomY, worldHeight, minHeight);
                           this.scanWideZ(wideHoles, world, x, z, bottomY, worldHeight, minHeight);
                        }
                     }
                  }

                  if (generation == this.generation) {
                     if (!singleHoles.isEmpty()) {
                        this.singleHoles.put(chunkPos, singleHoles);
                     }

                     if (!wideHoles.isEmpty()) {
                        this.wideHoles.put(chunkPos, wideHoles);
                     }
                  }
               }
            }
         }
      }
   }

   private boolean isOutOfRange(ChunkPos chunkPos) {
      return !this.isInRange(chunkPos.x, chunkPos.z);
   }
}
