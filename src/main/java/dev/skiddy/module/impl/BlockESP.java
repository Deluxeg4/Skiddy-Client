package dev.skiddy.module.impl;

import dev.skiddy.event.BlockStateChangeEvent;
import dev.skiddy.event.ChunkDataEvent;
import dev.skiddy.event.Render3DEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.render.BoxRenderMode;
import dev.skiddy.render.Renderer3D;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.icon.IconSources;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.ItemColorMapSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.WorldUtils;
import dev.skiddy.util.world.BlockPosMath;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.dimension.DimensionType;

public class BlockESP extends Module {
   private NumberSetting alpha;
   private BooleanSetting tracers;
   private NumberSetting renderDistance;
   private ItemColorMapSetting<Object> blocks;
   private final Map<BlockPos, Block> found = new ConcurrentHashMap<>();
   private final Set<ChunkPos> scanned = ConcurrentHashMap.newKeySet();
   private ExecutorService scanner;
   private DimensionType dimension;
   private int tickCounter;
   private final Map<Block, int[]> defaultColors = new HashMap<>();
   private final Color color = new Color();

   @Override
   public void init() {
      this.setModuleInfo(153, -1, ModuleCategory.RENDER);
      this.alpha = new NumberSetting(69, 1.0, 255.0, 125.0, 1.0);
      this.tracers = new BooleanSetting(144, false);
      this.renderDistance = new NumberSetting(205, 1.0, 32.0, 8.0, 1.0);
      this.blocks = new ItemColorMapSetting<>(20, IconSources.blocksAndItemFrames(), new HashMap<>());
      Setting[] settings = new Setting[]{this.renderDistance, this.alpha, this.tracers, this.blocks};
      this.addSettings(settings);
      this.blocks.onChanged(() -> this.onBlocksChanged());
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.scanner = Executors.newSingleThreadExecutor();
      this.found.clear();
      this.scanned.clear();
      if (this.client.player != null) {
         if (this.client.world != null) {
            this.dimension = this.client.world.getDimension();

            for (WorldChunk element : WorldUtils.loadedChunks()) {
               this.onChunkLoad(element);
            }
         }
      }
   }

   @Override
   public void onDisable() {
      this.found.clear();
      this.scanned.clear();
      if (this.scanner != null && !this.scanner.isShutdown()) {
         this.scanner.shutdownNow();
      }

      super.onDisable();
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.world != null) {
         DimensionType currentDimension = this.client.world.getDimension();
         if (this.dimension != currentDimension) {
            this.onEnable();
         } else {
            this.dimension = currentDimension;
            if (this.client.player != null) {
               if (++this.tickCounter >= 20) {
                  this.tickCounter = 0;
                  this.removeOutOfRange();

                  for (WorldChunk element : WorldUtils.loadedChunks()) {
                     this.onChunkLoad(element);
                  }
               }
            }
         }
      }
   }

   private void removeOutOfRange() {
      this.found.keySet().removeIf(pos -> this.isOutOfRange(pos));
      this.scanned.removeIf(pos -> this.isOutOfRange(pos));
   }

   @Subscribe
   public void onChunkData(ChunkDataEvent event) {
      ChunkPos chunkPos = new ChunkPos(event.packet.getChunkX(), event.packet.getChunkZ());
      if (BlockPosMath.isChunkInRange(this.renderDistance, chunkPos.x, chunkPos.z)) {
         this.scanned.remove(chunkPos);
         this.onChunkLoad(this.client.world.getChunk(chunkPos.x, chunkPos.z));
      }
   }

   @Subscribe
   public void onBlockStateChange(BlockStateChangeEvent event) {
      Set<Object> selected = this.blocks.getEntries();
      if (!selected.isEmpty()) {
         if (BlockPosMath.isInRange(this.renderDistance, event.position)) {
            int x = event.position.getX();
            int y = event.position.getY();
            int z = event.position.getZ();
            Block oldBlock = event.oldState.getBlock();
            Block newBlock = event.newState.getBlock();
            boolean added = selected.contains(newBlock) && !selected.contains(oldBlock);
            boolean removed = !added && !selected.contains(newBlock) && selected.contains(oldBlock);
            if (added || removed) {
               this.scanner.submit(() -> this.onBlockChanged(x, y, z, added, newBlock));
            }
         }
      }
   }

   @Subscribe
   public void onRender3D(Render3DEvent event) {
      this.render(event);
      this.renderBlocks(event);
   }

   private void onChunkLoad(WorldChunk chunk) {
      ChunkPos chunkPos = chunk.getPos();
      if (BlockPosMath.isChunkInRange(this.renderDistance, chunkPos.x, chunkPos.z)) {
         if (this.scanned.add(chunkPos)) {
            this.scanner.submit(() -> this.scanChunk(chunkPos, chunk));
         }
      }
   }

   private void refresh(int chunkX, int chunkZ) {
      ChunkPos chunkPos = new ChunkPos(chunkX, chunkZ);
      if (this.scanned.contains(chunkPos)) {
         for (Entry<BlockPos, Block> entry : this.found.entrySet()) {
            BlockPos pos = entry.getKey();
            if (pos.getX() >> 4 == chunkX && pos.getZ() >> 4 == chunkZ) {
               this.found.put(pos, entry.getValue());
            }
         }
      }
   }

   private Color colorFor(Block block, int alpha) {
      Color configured = this.blocks.getColor(block);
      if (configured != null) {
         return this.color.set(configured).setA(alpha);
      }

      int[] rgb = this.defaultColors.get(block);
      if (rgb == null) {
         Random random = new Random(Registries.BLOCK.getId(block).hashCode());
         rgb = new int[]{100 + random.nextInt(156), 100 + random.nextInt(156), 100 + random.nextInt(156)};
         this.defaultColors.put(block, rgb);
      }

      return this.color.set(rgb[0], rgb[1], rgb[2], alpha);
   }

   private void render(Render3DEvent event) {
      if (this.client.world != null && this.client.player != null && !this.found.isEmpty()) {
         int range = Math.min(this.renderDistance.getInt(), this.client.options.getClampedViewDistance());
         int playerChunkX = this.client.player.getBlockX() >> 4;
         int playerChunkZ = this.client.player.getBlockZ() >> 4;
         int alpha = this.alpha.getInt();
         boolean drawTracers = this.tracers.isValue();

         for (Entry<BlockPos, Block> entry : this.found.entrySet()) {
            BlockPos pos = entry.getKey();
            int chunkX = pos.getX() >> 4;
            int chunkZ = pos.getZ() >> 4;
            if (Math.abs(chunkX - playerChunkX) <= range && Math.abs(chunkZ - playerChunkZ) <= range) {
               Block block = entry.getValue();
               Color color = this.colorFor(block, alpha);
               event.renderer.box(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1, color, color, BoxRenderMode.Sides, 0);
               if (drawTracers) {
                  event.renderer
                     .line(
                        Renderer3D.cameraOrigin.x,
                        Renderer3D.cameraOrigin.y,
                        Renderer3D.cameraOrigin.z,
                        pos.getX() + 0.5,
                        pos.getY() + 0.5,
                        pos.getZ() + 0.5,
                        this.colorFor(block, 255)
                     );
               }
            }
         }
      }
   }

   private void renderBlocks(Render3DEvent event) {
      if (this.client.world != null && this.client.player != null) {
         if (this.blocks.contains(EntityType.ITEM_FRAME) || this.blocks.contains(EntityType.GLOW_ITEM_FRAME)) {
            int range = Math.min(this.renderDistance.getInt(), this.client.options.getClampedViewDistance());
            int playerChunkX = this.client.player.getBlockX() >> 4;
            int playerChunkZ = this.client.player.getBlockZ() >> 4;
            int alpha = this.alpha.getInt();
            boolean drawTracers = this.tracers.isValue();

            for (Entity entity : this.client.world.getEntities()) {
               if (entity instanceof ItemFrameEntity) {
                  Color configured = this.blocks.getColor(entity.getType());
                  if (configured != null
                     && Math.abs((entity.getBlockX() >> 4) - playerChunkX) <= range
                     && Math.abs((entity.getBlockZ() >> 4) - playerChunkZ) <= range) {
                     Color color = this.color.set(configured).setA(alpha);
                     Box box = entity.getBoundingBox().expand(0.02);
                     event.renderer.box(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, color, color, BoxRenderMode.Sides, 0);
                     if (drawTracers) {
                        event.renderer
                           .line(
                              Renderer3D.cameraOrigin.x,
                              Renderer3D.cameraOrigin.y,
                              Renderer3D.cameraOrigin.z,
                              entity.getX(),
                              entity.getY(),
                              entity.getZ(),
                              this.color.set(configured).setA(255)
                           );
                     }
                  }
               }
            }
         }
      }
   }

   private void scanChunk(ChunkPos chunkPos, WorldChunk chunk) {
      Set<Object> selected = this.blocks.getEntries();
      boolean anyBlockSelected = selected.stream().anyMatch(BlockESP::isBlock);
      if (this.isEnabled() && anyBlockSelected && BlockPosMath.isChunkInRange(this.renderDistance, chunkPos.x, chunkPos.z)) {
         ChunkSection[] sections = chunk.getSectionArray();
         int bottomSection = chunk.getBottomSectionCoord();
         int startX = chunkPos.getStartX();
         int startZ = chunkPos.getStartZ();

         for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
            ChunkSection section = sections[sectionIndex];
            if (section != null && !section.isEmpty()) {
               int baseY = bottomSection + sectionIndex << 4;

               for (int x = 0; x < 16; x++) {
                  for (int y = 0; y < 16; y++) {
                     for (int z = 0; z < 16; z++) {
                        BlockState state = section.getBlockState(x, y, z);
                        Block block = state.getBlock();
                        if (selected.contains(block)) {
                           this.found.put(new BlockPos(startX + x, baseY + y, startZ + z), block);
                        }
                     }
                  }
               }
            }
         }

         this.refresh(chunkPos.x - 1, chunkPos.z);
         this.refresh(chunkPos.x + 1, chunkPos.z);
         this.refresh(chunkPos.x, chunkPos.z - 1);
         this.refresh(chunkPos.x, chunkPos.z + 1);
      } else {
         this.scanned.remove(chunkPos);
      }
   }

   private static boolean isBlock(Object entry) {
      return entry instanceof Block;
   }

   private void onBlockChanged(int x, int y, int z, boolean added, Block block) {
      BlockPos pos = new BlockPos(x, y, z);
      if (added) {
         this.found.put(pos, block);
      } else {
         this.found.remove(pos);
      }

      for (int dx = -1; dx <= 1; dx++) {
         for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -1; dz <= 1; dz++) {
               if (dx != 0 || dy != 0 || dz != 0) {
                  BlockPos neighbour = new BlockPos(x + dx, y + dy, z + dz);
                  if (this.found.containsKey(neighbour)) {
                     Block neighbourBlock = this.found.get(neighbour);
                     this.found.put(neighbour, neighbourBlock);
                  }
               }
            }
         }
      }
   }

   private boolean isOutOfRange(ChunkPos chunkPos) {
      return !BlockPosMath.isChunkInRange(this.renderDistance, chunkPos.x, chunkPos.z);
   }

   private boolean isOutOfRange(BlockPos pos) {
      return !BlockPosMath.isInRange(this.renderDistance, pos);
   }

   private void onBlocksChanged() {
      if (this.isEnabled()) {
         this.onEnable();
      }
   }
}
