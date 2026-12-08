package dev.skiddy.module.impl;

import dev.skiddy.event.BlockStateChangeEvent;
import dev.skiddy.event.ChunkDataEvent;
import dev.skiddy.event.Render3DEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.SuspiciousBlockType;
import dev.skiddy.module.impl.mode.SuspiciousEntityType;
import dev.skiddy.render.BoxRenderMode;
import dev.skiddy.render.Renderer3D;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.WorldUtils;
import dev.skiddy.util.world.BlockPosMath;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.block.AbstractPlantStemBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CaveVinesBodyBlock;
import net.minecraft.block.CaveVinesHeadBlock;
import net.minecraft.block.KelpBlock;
import net.minecraft.block.TwistingVinesBlock;
import net.minecraft.block.TwistingVinesPlantBlock;
import net.minecraft.block.VineBlock;
import net.minecraft.block.WeepingVinesBlock;
import net.minecraft.block.WeepingVinesPlantBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.PillagerEntity;
import net.minecraft.entity.mob.ZombieVillagerEntity;
import net.minecraft.entity.passive.LlamaEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.passive.WanderingTraderEntity;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Direction.Axis;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

public class SuspiciousESP extends Module {
   private BooleanSetting wanderingTraders;
   private BooleanSetting villagers;
   private BooleanSetting llamas;
   private BooleanSetting pillagers;
   private BooleanSetting deepslate;
   private BooleanSetting rotatedDeepslate;
   private BooleanSetting vines;
   private BooleanSetting kelp;
   private BooleanSetting amethystClusters;
   private NumberSetting alpha;
   private BooleanSetting tracers;
   private NumberSetting renderDistance;
   private NumberSetting deepslateMinY;
   private NumberSetting deepslateMaxY;
   private final Map<BlockPos, SuspiciousBlockType> blocks = new ConcurrentHashMap<>();
   private final Set<ChunkPos> kelpChunks = ConcurrentHashMap.newKeySet();
   private final Set<Integer> seenEntities = ConcurrentHashMap.newKeySet();
   private final Set<ChunkPos> scannedChunks = ConcurrentHashMap.newKeySet();
   private final ExecutorService scanner = Executors.newFixedThreadPool(2);
   private int tickCounter;
   private static final String SCAN_FAILED = "SuspiciousESP scan failed for chunk ";

   @Override
   public void init() {
      this.setModuleInfo(147, -1, ModuleCategory.BASEFINDING);
      this.wanderingTraders = new BooleanSetting(75, true);
      this.villagers = new BooleanSetting(164, true);
      this.llamas = new BooleanSetting(210, true);
      this.pillagers = new BooleanSetting(225, true);
      this.deepslate = new BooleanSetting(3, false);
      this.rotatedDeepslate = new BooleanSetting(5, true);
      this.vines = new BooleanSetting(175, true);
      this.kelp = new BooleanSetting(114, true);
      this.amethystClusters = new BooleanSetting(29, true);
      this.alpha = new NumberSetting(33, 1.0, 255.0, 100.0, 1.0);
      this.tracers = new BooleanSetting(250, false);
      this.renderDistance = new NumberSetting(60, 1.0, 32.0, 8.0, 1.0);
      this.deepslateMinY = new NumberSetting(43, -64.0, 128.0, 16.0, 1.0);
      this.deepslateMaxY = new NumberSetting(188, -64.0, 320.0, 128.0, 1.0);
      this.deepslateMinY.setVisibility(() -> this.deepslateEnabled());
      this.deepslateMaxY.setVisibility(() -> this.deepslateEnabled());
      Setting[] settings = new Setting[]{
         this.renderDistance,
         this.wanderingTraders,
         this.villagers,
         this.llamas,
         this.pillagers,
         this.deepslate,
         this.rotatedDeepslate,
         this.vines,
         this.kelp,
         this.amethystClusters,
         this.alpha,
         this.tracers,
         this.deepslateMinY,
         this.deepslateMaxY
      };
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      if (this.client.player != null) {
         if (this.client.world != null) {
            this.blocks.clear();
            this.kelpChunks.clear();
            this.seenEntities.clear();
            this.scannedChunks.clear();

            for (WorldChunk element : WorldUtils.loadedChunks()) {
               this.onChunkLoad(element);
            }

            super.onEnable();
         }
      }
   }

   @Override
   public void onDisable() {
      this.blocks.clear();
      this.kelpChunks.clear();
      this.seenEntities.clear();
      this.scannedChunks.clear();
      super.onDisable();
   }

   @Subscribe
   public void onChunkData(ChunkDataEvent event) {
      if (this.client.world != null) {
         int chunkX = event.packet.getChunkX();
         int chunkZ = event.packet.getChunkZ();
         this.scannedChunks.remove(new ChunkPos(chunkX, chunkZ));
         this.onChunkLoad(this.client.world.getChunk(chunkX, chunkZ));
      }
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.world != null && this.client.player != null) {
         if (++this.tickCounter >= 20) {
            this.tickCounter = 0;
            this.removeOutOfRange();

            for (WorldChunk element : WorldUtils.loadedChunks()) {
               this.onChunkLoad(element);
            }
         }
      }
   }

   private void removeOutOfRange() {
      this.blocks.keySet().removeIf(pos -> this.isOutOfRange(pos));
      this.kelpChunks.removeIf(pos -> this.isChunkOutOfRange(pos));
      this.scannedChunks.removeIf(pos -> this.isChunkOutOfRange(pos));
   }

   private void onChunkLoad(WorldChunk chunk) {
      if (chunk != null) {
         ChunkPos chunkPos = chunk.getPos();
         if (BlockPosMath.isChunkInRange(this.renderDistance, chunkPos.x, chunkPos.z)) {
            if (this.scannedChunks.add(chunkPos)) {
               this.scanner.submit(() -> this.scanAsync(chunk));
            }
         }
      }
   }

   @Subscribe
   public void onBlockStateChange(BlockStateChangeEvent event) {
      if (this.client.world != null) {
         BlockPos pos = event.position.toImmutable();
         if (BlockPosMath.isInRange(this.renderDistance, pos)) {
            BlockState state = event.newState;
            Block block = state.getBlock();
            if (this.amethystClusters.isValue() && block == Blocks.AMETHYST_CLUSTER) {
               this.blocks.put(pos, SuspiciousBlockType.AMETHYST_CLUSTER);
            } else {
               if (this.deepslate.isValue() && block == Blocks.DEEPSLATE) {
                  int y = pos.getY();
                  if (y >= this.deepslateMinY.getInt() && y <= this.deepslateMaxY.getInt()) {
                     this.blocks.put(pos, SuspiciousBlockType.DEEPSLATE);
                     return;
                  }
               }

               if (this.rotatedDeepslate.isValue() && this.isRotatedDeepslate(state, pos.getY())) {
                  this.blocks.put(pos, SuspiciousBlockType.ROTATED_DEEPSLATE);
               } else if (this.vines.isValue() && this.isVine(block)) {
                  this.blocks.put(pos, SuspiciousBlockType.VINE);
               } else {
                  this.blocks.remove(pos);
               }
            }
         }
      }
   }

   @Subscribe
   public void onRender3D(Render3DEvent event) {
      this.renderBlocks(event);
      this.renderEntities(event);
   }

   private void scanSafely(WorldChunk chunk) {
      try {
         this.scanChunk(chunk);
      } catch (Throwable exception) {
         System.err.println("SuspiciousESP scan failed for chunk " + (chunk != null ? chunk.getPos() : null));
         exception.printStackTrace();
         if (chunk != null) {
            this.scannedChunks.remove(chunk.getPos());
         }
      }
   }

   private void scanChunk(WorldChunk chunk) {
      if (this.client.world != null && chunk != null) {
         if (!BlockPosMath.isChunkInRange(this.renderDistance, chunk.getPos().x, chunk.getPos().z)) {
            this.scannedChunks.remove(chunk.getPos());
         } else {
            ChunkSection[] sections = chunk.getSectionArray();
            int bottomSection = chunk.getBottomSectionCoord();
            int startX = chunk.getPos().getStartX();
            int startZ = chunk.getPos().getStartZ();
            ChunkPos chunkPos = chunk.getPos();
            HashMap<BlockPos, SuspiciousBlockType> found = new HashMap<>();
            int fullGrownKelp = 0;

            for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
               ChunkSection section = sections[sectionIndex];
               if (section != null && !section.isEmpty()) {
                  int baseY = bottomSection + sectionIndex << 4;

                  for (int x = 0; x < 16; x++) {
                     for (int z = 0; z < 16; z++) {
                        for (int y = 0; y < 16; y++) {
                           BlockState state = section.getBlockState(x, y, z);
                           Block block = state.getBlock();
                           BlockPos pos = new BlockPos(startX + x, baseY + y, startZ + z);
                           if (this.amethystClusters.isValue() && block == Blocks.AMETHYST_CLUSTER) {
                              found.put(pos, SuspiciousBlockType.AMETHYST_CLUSTER);
                           }

                           if (this.deepslate.isValue() && block == Blocks.DEEPSLATE) {
                              int blockY = pos.getY();
                              if (blockY >= this.deepslateMinY.getInt() && blockY <= this.deepslateMaxY.getInt()) {
                                 found.put(pos, SuspiciousBlockType.DEEPSLATE);
                              }
                           }

                           if (this.rotatedDeepslate.isValue() && this.isRotatedDeepslate(state, pos.getY())) {
                              found.put(pos, SuspiciousBlockType.ROTATED_DEEPSLATE);
                           }

                           if (this.vines.isValue() && this.isVine(block)) {
                              found.put(pos, SuspiciousBlockType.VINE);
                           }

                           if (this.kelp.isValue() && block instanceof KelpBlock && state.get(AbstractPlantStemBlock.AGE) == 25) {
                              fullGrownKelp++;
                           }
                        }
                     }
                  }
               }
            }

            this.blocks.entrySet().removeIf(entry -> isUnconfirmed(chunkPos, found, (Entry<BlockPos, SuspiciousBlockType>)entry));
            this.blocks.putAll(found);
            long kelpThreshold = this.getDataValue(Long.MAX_VALUE);
            if (this.kelp.isValue() && fullGrownKelp >= kelpThreshold) {
               this.kelpChunks.add(chunkPos);
            } else {
               this.kelpChunks.remove(chunkPos);
            }
         }
      }
   }

   private boolean isRotatedDeepslate(BlockState state, int y) {
      if (y < this.deepslateMinY.getInt() || y > this.deepslateMaxY.getInt()) {
         return false;
      }

      if (!state.contains(Properties.AXIS)) {
         return false;
      }

      if (state.get(Properties.AXIS) == Axis.Y) {
         return false;
      }

      Block block = state.getBlock();
      return block == Blocks.DEEPSLATE
         || block == Blocks.POLISHED_DEEPSLATE
         || block == Blocks.DEEPSLATE_BRICKS
         || block == Blocks.DEEPSLATE_TILES
         || block == Blocks.CHISELED_DEEPSLATE;
   }

   private boolean isVine(Block block) {
      return block instanceof VineBlock
         || block instanceof CaveVinesHeadBlock
         || block instanceof CaveVinesBodyBlock
         || block instanceof TwistingVinesBlock
         || block instanceof TwistingVinesPlantBlock
         || block instanceof WeepingVinesBlock
         || block instanceof WeepingVinesPlantBlock;
   }

   private Color blockColor(SuspiciousBlockType type, int alpha) {
      return switch (type) {
         case DEEPSLATE -> new Color(0, 200, 255, alpha);
         case ROTATED_DEEPSLATE -> new Color(255, 0, 255, alpha);
         case VINE -> new Color(0, 255, 0, alpha);
         case AMETHYST_CLUSTER -> new Color(180, 0, 255, alpha);
      };
   }

   private Color entityColor(SuspiciousEntityType type, int alpha) {
      return switch (type) {
         case WANDERING_TRADER -> new Color(0, 255, 0, alpha);
         case VILLAGER -> new Color(0, 255, 0, alpha);
         case ZOMBIE_VILLAGER -> new Color(255, 0, 0, alpha);
         case LLAMA -> new Color(255, 165, 0, alpha);
         case PILLAGER -> new Color(255, 0, 0, alpha);
      };
   }

   private void renderBlocks(Render3DEvent event) {
      if (this.client.world != null && this.client.player != null) {
         if (!this.blocks.isEmpty() || !this.kelpChunks.isEmpty()) {
            int playerChunkX = this.client.player.getBlockX() >> 4;
            int playerChunkZ = this.client.player.getBlockZ() >> 4;
            int range = Math.min(this.renderDistance.getInt(), this.client.options.getClampedViewDistance());

            for (Entry<BlockPos, SuspiciousBlockType> entry : this.blocks.entrySet()) {
               BlockPos pos = entry.getKey();
               int chunkX = pos.getX() >> 4;
               int chunkZ = pos.getZ() >> 4;
               if (Math.abs(chunkX - playerChunkX) <= range && Math.abs(chunkZ - playerChunkZ) <= range) {
                  SuspiciousBlockType type = entry.getValue();
                  Color color = this.blockColor(type, this.alpha.getInt());
                  event.renderer
                     .box(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1.0F, pos.getY() + 1.0F, pos.getZ() + 1.0F, color, color, BoxRenderMode.Sides, 0);
                  if (this.tracers.isValue()) {
                     event.renderer
                        .gradientLine(
                           Renderer3D.cameraOrigin.x,
                           Renderer3D.cameraOrigin.y,
                           Renderer3D.cameraOrigin.z,
                           (float)(pos.getX() + 0.5),
                           (float)(pos.getY() + 0.5),
                           (float)(pos.getZ() + 0.5),
                           this.blockColor(type, 255),
                           this.blockColor(type, 255)
                        );
                  }
               }
            }

            if (this.kelp.isValue()) {
               Color kelpColor = new Color(0, 255, 255, this.alpha.getInt());

               for (ChunkPos chunkPos : this.kelpChunks) {
                  if (Math.abs(chunkPos.x - playerChunkX) <= range && Math.abs(chunkPos.z - playerChunkZ) <= range) {
                     event.renderer
                        .box(
                           chunkPos.getStartX(),
                           63.0,
                           chunkPos.getStartZ(),
                           chunkPos.getStartX() + 16,
                           63.0,
                           chunkPos.getStartZ() + 16,
                           kelpColor,
                           kelpColor,
                           BoxRenderMode.Sides,
                           0
                        );
                  }
               }
            }
         }
      }
   }

   private void renderEntities(Render3DEvent event) {
      if (this.client.world != null && this.client.player != null) {
         this.seenEntities.clear();

         for (Entity entity : this.client.world.getEntities()) {
            SuspiciousEntityType type = null;
            if (this.wanderingTraders.isValue() && entity instanceof WanderingTraderEntity) {
               type = SuspiciousEntityType.WANDERING_TRADER;
            } else if (this.villagers.isValue() && entity instanceof VillagerEntity) {
               type = SuspiciousEntityType.VILLAGER;
            } else if (this.villagers.isValue() && entity instanceof ZombieVillagerEntity) {
               type = SuspiciousEntityType.ZOMBIE_VILLAGER;
            } else if (this.llamas.isValue() && entity instanceof LlamaEntity) {
               type = SuspiciousEntityType.LLAMA;
            } else if (this.pillagers.isValue() && entity instanceof PillagerEntity) {
               type = SuspiciousEntityType.PILLAGER;
            }

            if (type != null) {
               this.seenEntities.add(entity.getId());
               if (BlockPosMath.isInRange(this.renderDistance, entity.getX(), entity.getZ())) {
                  Box box = entity.getBoundingBox();
                  Color color = this.entityColor(type, this.alpha.getInt());
                  event.renderer.box(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, color, color, BoxRenderMode.Sides, 0);
                  if (this.tracers.isValue()) {
                     Vec3d center = entity.getEntityPos().add(0.0, entity.getHeight() / 2.0F, 0.0);
                     event.renderer
                        .line(
                           Renderer3D.cameraOrigin.x,
                           Renderer3D.cameraOrigin.y,
                           Renderer3D.cameraOrigin.z,
                           center.x,
                           center.y,
                           center.z,
                           this.entityColor(type, 255)
                        );
                  }
               }
            }
         }
      }
   }

   private static boolean isUnconfirmed(ChunkPos chunkPos, Map<BlockPos, SuspiciousBlockType> found, Entry<BlockPos, SuspiciousBlockType> entry) {
      return new ChunkPos(entry.getKey()).equals(chunkPos) && !found.containsKey(entry.getKey());
   }

   private void scanAsync(WorldChunk chunk) {
      this.scanSafely(chunk);
   }

   private boolean isChunkOutOfRange(ChunkPos chunkPos) {
      return !BlockPosMath.isChunkInRange(this.renderDistance, chunkPos.x, chunkPos.z);
   }

   private boolean isOutOfRange(BlockPos pos) {
      return !BlockPosMath.isInRange(this.renderDistance, pos);
   }

   private boolean deepslateEnabled() {
      return this.deepslate.isValue() || this.rotatedDeepslate.isValue();
   }
}
