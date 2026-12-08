package dev.skiddy.module.impl;

import dev.skiddy.event.ChunkDataEvent;
import dev.skiddy.event.Render3DEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldJoinEvent;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.GrowableType;
import dev.skiddy.module.impl.support.BlockGroup;
import dev.skiddy.render.BoxRenderMode;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.ColorPaletteSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.WorldUtils;
import dev.skiddy.util.world.BlockStateChecks;
import dev.skiddy.util.world.ChunkScanMask;
import dev.skiddy.util.world.ChunkSectionScan;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryKey;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

public class SusChunkFinder extends Module {
   private static final GrowableType[] TYPES = GrowableType.values();
   private NumberSetting simulationDistance;
   private NumberSetting sensitivity;
   private BooleanSetting smartAdjustment;
   private BooleanSetting separateDetections;
   private BooleanSetting kelp;
   private ColorPaletteSetting kelpColor;
   private BooleanSetting caveVines;
   private ColorPaletteSetting caveVinesColor;
   private BooleanSetting vines;
   private ColorPaletteSetting vinesColor;
   private BooleanSetting amethyst;
   private ColorPaletteSetting amethystColor;
   private BooleanSetting bamboo;
   private ColorPaletteSetting bambooColor;
   private BooleanSetting cocoa;
   private ColorPaletteSetting cocoaColor;
   private BooleanSetting beeNest;
   private ColorPaletteSetting beeNestColor;
   private NumberSetting alpha;
   private ColorPaletteSetting combinedColor;
   private BooleanSetting holeFilter;
   private NumberSetting holeDistance;
   private BooleanSetting[] typeToggles;
   private ColorPaletteSetting[] typeColors;
   private final Map<GrowableType, ConcurrentHashMap<ChunkPos, Integer>> countsByType = new EnumMap<>(GrowableType.class);
   private final Map<GrowableType, ConcurrentHashMap<ChunkPos, Integer>> flagsByType = new EnumMap<>(GrowableType.class);
   private final Set<ChunkPos> scanned = ConcurrentHashMap.newKeySet();
   private final ConcurrentHashMap<ChunkPos, ChunkSectionScan> heat = new ConcurrentHashMap<>();
   private final Set<ChunkPos> rotatedBlocks = ConcurrentHashMap.newKeySet();
   private final Object lock = new Object();
   private volatile List<BlockGroup> groups = List.of();
   private ExecutorService scanner;
   private RegistryKey<World> registryKey;
   private volatile int generation;
   private int tickCounter;
   private static final String SERVER_BRAND = "DonutFolia";

   public SusChunkFinder() {
      for (GrowableType type : TYPES) {
         this.countsByType.put(type, new ConcurrentHashMap<>());
         this.flagsByType.put(type, new ConcurrentHashMap<>());
      }
   }

   @Override
   public void init() {
      this.setModuleInfo(31, -1, ModuleCategory.BASEFINDING);
      this.simulationDistance = new NumberSetting(253, 2.0, 16.0, 4.0, 1.0);
      this.sensitivity = new NumberSetting(86, 1.0, 20.0, 3.0, 1.0);
      this.smartAdjustment = new BooleanSetting(108, false);
      this.separateDetections = new BooleanSetting(72, false);
      this.kelp = new BooleanSetting(11, true);
      this.kelpColor = new ColorPaletteSetting(118, 0, 170, 255);
      this.caveVines = new BooleanSetting(127, true);
      this.caveVinesColor = new ColorPaletteSetting(133, 255, 160, 0);
      this.vines = new BooleanSetting(0, true);
      this.vinesColor = new ColorPaletteSetting(147, 0, 200, 60);
      this.amethyst = new BooleanSetting(124, true);
      this.amethystColor = new ColorPaletteSetting(161, 170, 90, 255);
      this.bamboo = new BooleanSetting(208, true);
      this.bambooColor = new ColorPaletteSetting(175, 200, 230, 60);
      this.cocoa = new BooleanSetting(142, true);
      this.cocoaColor = new ColorPaletteSetting(189, 150, 90, 40);
      this.beeNest = new BooleanSetting(156, true);
      this.beeNestColor = new ColorPaletteSetting(217, 255, 220, 0);
      this.alpha = new NumberSetting(236, 10.0, 255.0, 80.0, 1.0);
      this.combinedColor = new ColorPaletteSetting(37, 255, 0, 0);
      this.holeFilter = new BooleanSetting(228, false);
      this.holeDistance = new NumberSetting(242, 0.0, 8.0, 1.0, 1.0);
      this.typeToggles = new BooleanSetting[]{this.kelp, this.caveVines, this.vines, this.amethyst, this.bamboo, this.cocoa, this.beeNest};
      this.typeColors = new ColorPaletteSetting[]{
         this.kelpColor, this.caveVinesColor, this.vinesColor, this.amethystColor, this.bambooColor, this.cocoaColor, this.beeNestColor
      };
      Setting[] settings = new Setting[]{
         this.simulationDistance,
         this.sensitivity,
         this.smartAdjustment,
         this.separateDetections,
         this.kelp,
         this.kelpColor,
         this.caveVines,
         this.caveVinesColor,
         this.vines,
         this.vinesColor,
         this.amethyst,
         this.amethystColor,
         this.bamboo,
         this.bambooColor,
         this.cocoa,
         this.cocoaColor,
         this.beeNest,
         this.beeNestColor,
         this.alpha,
         this.combinedColor,
         this.holeFilter,
         this.holeDistance
      };
      this.addSettings(settings);

      for (GrowableType type : TYPES) {
         BooleanSetting typeEnabled = this.typeToggles[type.ordinal()];
         ColorPaletteSetting typeColor = this.typeColors[type.ordinal()];
         Supplier<Boolean> colorVisible = () -> this.isSeparateAndEnabled(typeEnabled);
         typeColor.setVisibility(colorVisible);
      }

      this.combinedColor.setVisibility(this::isCombined);
      this.holeDistance.setVisibility(this.holeFilter::isValue);
      this.holeFilter.onChanged(() -> this.onHoleFilterChanged());
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.reset();
      this.scanner = Executors.newSingleThreadExecutor();
      this.registryKey = this.client.world != null ? this.client.world.getRegistryKey() : null;
      this.tickScan();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      if (this.scanner != null) {
         this.scanner.shutdownNow();
         this.scanner = null;
      }

      this.reset();
      this.registryKey = null;
   }

   @Subscribe
   public void onWorldJoin(WorldJoinEvent event) {
      this.reset();
      this.registryKey = null;
   }

   @Subscribe
   public void onChunkData(ChunkDataEvent event) {
      this.scheduleScan(new ChunkPos(event.packet.getChunkX(), event.packet.getChunkZ()));
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.world != null && this.client.player != null) {
         RegistryKey<World> dimension = this.client.world.getRegistryKey();
         if (dimension != this.registryKey) {
            this.reset();
            this.registryKey = dimension;
         }

         this.rebuildGroups();
         if (++this.tickCounter >= 20) {
            this.tickCounter = 0;
            this.queueChunks();
         }
      }
   }

   private void reset() {
      synchronized (this.lock) {
         this.generation++;

         for (GrowableType type : TYPES) {
            this.countsByType.get(type).clear();
            this.flagsByType.get(type).clear();
         }

         this.scanned.clear();
         this.heat.clear();
         this.rotatedBlocks.clear();
      }

      this.groups = List.of();
      this.tickCounter = 0;
   }

   private void tickScan() {
      if (this.isEnabled()) {
         if (this.client.player != null && this.client.world != null) {
            this.reset();

            for (WorldChunk element : WorldUtils.loadedChunks()) {
               this.scheduleScan(element.getPos());
            }
         }
      }
   }

   private void queueChunks() {
      int range = this.client.options.getClampedViewDistance() + 2 * this.simulationDistance.getInt() + 2;
      int playerChunkX = this.client.player.getBlockX() >> 4;
      int playerChunkZ = this.client.player.getBlockZ() >> 4;

      for (ChunkPos pos : this.heat.keySet()) {
         if (Math.abs(pos.x - playerChunkX) > range || Math.abs(pos.z - playerChunkZ) > range) {
            this.removeScan(pos);
         }
      }
   }

   private void scheduleScan(ChunkPos pos) {
      ExecutorService executor = this.scanner;
      if (executor != null && !executor.isShutdown()) {
         if (this.rotatedBlocks.add(pos)) {
            int generation = this.generation;
            executor.submit(() -> this.onScanFinished(pos, generation));
         }
      }
   }

   private void scanChunk(ChunkPos pos, WorldChunk chunk, int generation) {
      this.removeScan(pos);
      ChunkScanMask result = this.scan(pos, chunk);
      synchronized (this.lock) {
         if (generation == this.generation) {
            int radius = this.simulationDistance.getInt();
            this.scanned.add(pos);
            this.heat.put(pos, new ChunkSectionScan(result.counts(), result.flagged(), radius, result.special()));

            for (GrowableType type : TYPES) {
               int count = result.counts()[type.ordinal()];
               boolean flagged = result.flagged()[type.ordinal()];
               if (count > 0 || flagged) {
                  Map<ChunkPos, Integer> counts = this.countsByType.get(type);
                  Map<ChunkPos, Integer> flags = this.flagsByType.get(type);

                  for (int dx = -radius; dx <= radius; dx++) {
                     for (int dz = -radius; dz <= radius; dz++) {
                        ChunkPos target = new ChunkPos(pos.x + dx, pos.z + dz);
                        if (count > 0) {
                           counts.merge(target, count, Integer::sum);
                        }

                        if (flagged) {
                           flags.merge(target, 1, Integer::sum);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void removeScan(ChunkPos pos) {
      synchronized (this.lock) {
         ChunkSectionScan stored = this.heat.remove(pos);
         this.scanned.remove(pos);
         if (stored != null) {
            int radius = stored.radius();

            for (GrowableType type : TYPES) {
               int count = stored.counts()[type.ordinal()];
               boolean flagged = stored.flagged()[type.ordinal()];
               if (count > 0 || flagged) {
                  Map<ChunkPos, Integer> counts = this.countsByType.get(type);
                  Map<ChunkPos, Integer> flags = this.flagsByType.get(type);

                  for (int dx = -radius; dx <= radius; dx++) {
                     for (int dz = -radius; dz <= radius; dz++) {
                        ChunkPos target = new ChunkPos(pos.x + dx, pos.z + dz);
                        if (count > 0) {
                           this.decrement(counts, target, count);
                        }

                        if (flagged) {
                           this.decrement(flags, target, 1);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void decrement(Map<ChunkPos, Integer> map, ChunkPos pos, int amount) {
      map.compute(pos, (target, value) -> decrementValue(amount, target, value));
   }

   private boolean isFlagged(ChunkPos pos, GrowableType type) {
      if (type != null) {
         return this.flagsByType.get(type).containsKey(pos);
      }

      for (GrowableType other : TYPES) {
         if (this.typeToggles[other.ordinal()].isValue() && this.flagsByType.get(other).containsKey(pos)) {
            return true;
         }
      }

      return false;
   }

   private boolean hasEnoughNeighbours(Map<ChunkPos, Integer> counts, ChunkPos pos, int count, int radius) {
      for (int dx = -radius; dx <= radius; dx++) {
         for (int dz = -radius; dz <= radius; dz++) {
            if (dx != 0 || dz != 0) {
               Integer other = counts.get(new ChunkPos(pos.x + dx, pos.z + dz));
               if (other != null && other > count) {
                  return false;
               }
            }
         }
      }

      return true;
   }

   private void rebuildGroups() {
      int sensitivity = this.sensitivity.getInt();
      boolean kelpEnabled = this.smartAdjustment.isValue();
      int simulationDistance = this.simulationDistance.getInt();
      int minScannedNeighbours = (int)this.getDataValue(9L);
      ArrayList<BlockGroup> groups = new ArrayList<>();
      if (this.separateDetections.isValue()) {
         for (GrowableType type : TYPES) {
            if (this.typeToggles[type.ordinal()].isValue()) {
               Set<ChunkPos> chunks = this.suspiciousChunks(
                  this.countsByType.get(type), type, sensitivity, kelpEnabled, simulationDistance, minScannedNeighbours
               );
               if (!chunks.isEmpty()) {
                  groups.add(new BlockGroup(chunks, this.typeColors[type.ordinal()], type.ordinal() * 0.3));
               }
            }
         }
      } else {
         Set<ChunkPos> chunks = this.suspiciousChunks(this.mergedCounts(), null, sensitivity, kelpEnabled, simulationDistance, minScannedNeighbours);
         if (!chunks.isEmpty()) {
            groups.add(new BlockGroup(chunks, this.combinedColor, 0.0));
         }
      }

      this.groups = groups;
   }

   private Map<ChunkPos, Integer> mergedCounts() {
      Map<ChunkPos, Integer> merged = new HashMap<>();

      for (GrowableType type : TYPES) {
         if (this.typeToggles[type.ordinal()].isValue()) {
            for (Entry<ChunkPos, Integer> entry : this.countsByType.get(type).entrySet()) {
               merged.merge(entry.getKey(), entry.getValue(), Integer::sum);
            }
         }
      }

      return merged;
   }

   private Set<ChunkPos> suspiciousChunks(
      Map<ChunkPos, Integer> counts, GrowableType type, int sensitivity, boolean kelpEnabled, int simulationDistance, int minScannedNeighbours
   ) {
      Set<ChunkPos> result = new HashSet<>();

      for (Entry<ChunkPos, Integer> entry : counts.entrySet()) {
         if (this.shouldFlag(counts, entry.getKey(), entry.getValue(), type, sensitivity, kelpEnabled, simulationDistance, minScannedNeighbours)) {
            result.add(entry.getKey());
         }
      }

      if (this.holeFilter.isValue()) {
         this.removeHoles(result);
      }

      return result;
   }

   private boolean shouldFlag(
      Map<ChunkPos, Integer> counts,
      ChunkPos pos,
      int count,
      GrowableType type,
      int sensitivity,
      boolean kelpEnabled,
      int simulationDistance,
      int minScannedNeighbours
   ) {
      if (count < sensitivity) {
         return false;
      }

      if (this.isFlagged(pos, type)) {
         return false;
      }

      if (!this.client.world.isChunkLoaded(pos.x, pos.z)) {
         return false;
      }

      int scannedNeighbours = 0;

      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            if ((dx != 0 || dz != 0) && this.scanned.contains(new ChunkPos(pos.x + dx, pos.z + dz))) {
               scannedNeighbours++;
            }
         }
      }

      if (scannedNeighbours < minScannedNeighbours) {
         return false;
      } else {
         return !kelpEnabled ? true : this.hasEnoughNeighbours(counts, pos, count, simulationDistance);
      }
   }

   private void removeHoles(Set<ChunkPos> chunks) {
      int range = this.holeDistance.getInt();
      Set<ChunkPos> visited = new HashSet<>();
      Set<ChunkPos> toRemove = new HashSet<>();
      Deque<ChunkPos> queue = new ArrayDeque<>();
      List<ChunkPos> cluster = new ArrayList<>();

      for (ChunkPos start : chunks) {
         if (visited.add(start)) {
            cluster.clear();
            queue.add(start);
            boolean nearFlagged = false;

            while (!queue.isEmpty()) {
               ChunkPos current = queue.poll();
               cluster.add(current);
               if (!nearFlagged && this.isNearScanned(current, range)) {
                  nearFlagged = true;
               }

               for (int dx = -1; dx <= 1; dx++) {
                  for (int dz = -1; dz <= 1; dz++) {
                     if (dx != 0 || dz != 0) {
                        ChunkPos neighbour = new ChunkPos(current.x + dx, current.z + dz);
                        if (chunks.contains(neighbour) && visited.add(neighbour)) {
                           queue.add(neighbour);
                        }
                     }
                  }
               }
            }

            if (nearFlagged) {
               toRemove.addAll(cluster);
            }
         }
      }

      chunks.removeAll(toRemove);
   }

   private boolean isNearScanned(ChunkPos pos, int range) {
      for (int dx = -range; dx <= range; dx++) {
         for (int dz = -range; dz <= range; dz++) {
            ChunkSectionScan entry = this.heat.get(new ChunkPos(pos.x + dx, pos.z + dz));
            if (entry != null && entry.special()) {
               return true;
            }
         }
      }

      return false;
   }

   private ChunkScanMask scan(ChunkPos pos, WorldChunk chunk) {
      ChunkSection[] sections = chunk.getSectionArray();
      int bottomSection = chunk.getBottomSectionCoord();
      int startX = pos.getStartX();
      int startZ = pos.getStartZ();
      int[] counts = new int[TYPES.length];
      int[] flags = new int[TYPES.length];
      boolean brandMatches = this.isTargetServer();
      boolean foundBud = false;
      boolean foundCluster = false;

      for (int index = 0; index < sections.length; index++) {
         ChunkSection section = sections[index];
         if (section != null && !section.isEmpty()) {
            int baseY = bottomSection + index << 4;
            if (brandMatches) {
               if (!foundBud && section.hasAny(statex -> isAmethystBud(statex))) {
                  foundBud = true;
               }

               if (!foundCluster && section.hasAny(statex -> isAmethystCluster(statex))) {
                  foundCluster = true;
               }
            }

            for (int x = 0; x < 16; x++) {
               for (int y = 0; y < 16; y++) {
                  for (int z = 0; z < 16; z++) {
                     BlockState state = section.getBlockState(x, y, z);
                     int worldX = startX + x;
                     int worldY = baseY + y;
                     int worldZ = startZ + z;
                     if (state.isOf(Blocks.KELP) && state.contains(Properties.AGE_25)) {
                        int age = state.get(Properties.AGE_25);
                        BlockPos above = new BlockPos(worldX, worldY + 1, worldZ);
                        boolean waterAbove = this.client.world.getBlockState(above).isOf(Blocks.WATER);
                        if (age != 25 && waterAbove) {
                           flags[GrowableType.KELP.ordinal()]++;
                        } else {
                           counts[GrowableType.KELP.ordinal()]++;
                        }
                     }

                     if (state.isOf(Blocks.CAVE_VINES) && state.contains(Properties.AGE_25)) {
                        int age = state.get(Properties.AGE_25);
                        BlockPos below = new BlockPos(worldX, worldY - 1, worldZ);
                        boolean airBelow = this.client.world.getBlockState(below).isAir();
                        if (age != 25 && airBelow) {
                           flags[GrowableType.CAVE_VINES.ordinal()]++;
                        } else {
                           counts[GrowableType.CAVE_VINES.ordinal()]++;
                        }
                     }

                     if (state.isOf(Blocks.VINE)) {
                        BlockPos blockPos = new BlockPos(worldX, worldY, worldZ);
                        BlockState below = this.client.world.getBlockState(blockPos.down());
                        if (!below.isOf(Blocks.VINE)) {
                           if (!below.isAir()) {
                              counts[GrowableType.VINES.ordinal()]++;
                           } else {
                              boolean attached = state.get(Properties.NORTH)
                                 || state.get(Properties.EAST)
                                 || state.get(Properties.SOUTH)
                                 || state.get(Properties.WEST);
                              if (attached) {
                                 flags[GrowableType.VINES.ordinal()]++;
                              } else {
                                 counts[GrowableType.VINES.ordinal()]++;
                              }
                           }
                        }
                     }

                     if (!brandMatches) {
                        if (state.isOf(Blocks.AMETHYST_CLUSTER)) {
                           counts[GrowableType.AMETHYST.ordinal()]++;
                        } else if ((state.isOf(Blocks.SMALL_AMETHYST_BUD) || state.isOf(Blocks.MEDIUM_AMETHYST_BUD) || state.isOf(Blocks.LARGE_AMETHYST_BUD))
                           && state.contains(Properties.FACING)) {
                           Direction facing = state.get(Properties.FACING);
                           BlockPos support = new BlockPos(worldX, worldY, worldZ).offset(facing.getOpposite());
                           boolean budding = this.client.world.getBlockState(support).isOf(Blocks.BUDDING_AMETHYST);
                           if (budding) {
                              flags[GrowableType.AMETHYST.ordinal()]++;
                           } else {
                              counts[GrowableType.AMETHYST.ordinal()]++;
                           }
                        }
                     }

                     if (state.isOf(Blocks.BAMBOO) && state.contains(Properties.STAGE)) {
                        BlockPos above = new BlockPos(worldX, worldY + 1, worldZ);
                        BlockState aboveState = this.client.world.getBlockState(above);
                        if (!aboveState.isOf(Blocks.BAMBOO)) {
                           int stage = state.get(Properties.STAGE);
                           if (stage == 1) {
                              counts[GrowableType.BAMBOO.ordinal()]++;
                           } else if (aboveState.isAir()) {
                              flags[GrowableType.BAMBOO.ordinal()]++;
                           }
                        }
                     }

                     if (state.isOf(Blocks.COCOA) && state.contains(Properties.AGE_2)) {
                        int age = state.get(Properties.AGE_2);
                        if (age == 2) {
                           counts[GrowableType.COCOA.ordinal()]++;
                        } else {
                           flags[GrowableType.COCOA.ordinal()]++;
                        }
                     }

                     if (state.isOf(Blocks.BEE_NEST) && state.contains(Properties.HONEY_LEVEL)) {
                        int honey = state.get(Properties.HONEY_LEVEL);
                        if (honey == 5) {
                           counts[GrowableType.BEE_NEST.ordinal()]++;
                        } else {
                           flags[GrowableType.BEE_NEST.ordinal()]++;
                        }
                     }
                  }
               }
            }
         }
      }

      if (brandMatches) {
         if (foundBud) {
            flags[GrowableType.AMETHYST.ordinal()]++;
         } else if (foundCluster) {
            counts[GrowableType.AMETHYST.ordinal()]++;
         }
      }

      boolean[] flagged = new boolean[TYPES.length];

      for (int i = 0; i < flagged.length; i++) {
         flagged[i] = flags[i] > 0;
      }

      boolean special = this.holeFilter.isValue() && BlockStateChecks.hasShaft(pos);
      return new ChunkScanMask(counts, flagged, special);
   }

   @Subscribe
   public void onRender3D(Render3DEvent event) {
      if (this.client.world != null) {
         List<BlockGroup> groups = this.groups;
         if (!groups.isEmpty()) {
            int alpha = this.alpha.getInt();

            for (BlockGroup group : groups) {
               ColorPaletteSetting colorSetting = group.getColorPaletteSetting();
               Color color = new Color(colorSetting.getRed(), colorSetting.getGreen(), colorSetting.getBlue(), alpha);
               double y = 63.0 + group.offset();

               for (ChunkPos chunkPos : group.chunks()) {
                  event.renderer
                     .box(
                        chunkPos.getStartX(),
                        y,
                        chunkPos.getStartZ(),
                        chunkPos.getStartX() + 16,
                        y + 0.1,
                        chunkPos.getStartZ() + 16,
                        color,
                        color,
                        BoxRenderMode.Sides,
                        0
                     );
               }
            }
         }
      }
   }

   private boolean isTargetServer() {
      if (this.client.getNetworkHandler() == null) {
         return false;
      }

      String brand = this.client.getNetworkHandler().getBrand();
      return brand != null && brand.contains("DonutFolia");
   }

   private static boolean isAmethystCluster(BlockState state) {
      return state.getBlock() == Blocks.AMETHYST_CLUSTER;
   }

   private static boolean isAmethystBud(BlockState state) {
      return state.getBlock() == Blocks.SMALL_AMETHYST_BUD || state.getBlock() == Blocks.MEDIUM_AMETHYST_BUD || state.getBlock() == Blocks.LARGE_AMETHYST_BUD;
   }

   private static Integer decrementValue(int amount, ChunkPos pos, Integer value) {
      int remaining = (value == null ? 0 : value) - amount;
      return remaining <= 0 ? null : remaining;
   }

   private void onScanFinished(ChunkPos pos, int generation) {
      this.rotatedBlocks.remove(pos);
      if (generation == this.generation) {
         if (this.isEnabled()) {
            if (this.client.world != null) {
               if (this.client.world.isChunkLoaded(pos.x, pos.z)) {
                  WorldChunk chunk = this.client.world.getChunk(pos.x, pos.z);
                  if (chunk != null) {
                     this.scanChunk(pos, chunk, generation);
                  }
               }
            }
         }
      }
   }

   private void onHoleFilterChanged() {
      if (this.holeFilter.isValue()) {
         this.tickScan();
      }
   }

   private boolean isCombined() {
      return !this.separateDetections.isValue();
   }

   private boolean isSeparateAndEnabled(BooleanSetting typeEnabled) {
      return this.separateDetections.isValue() && typeEnabled.isValue();
   }
}
