package dev.skiddy.module.impl;

import dev.skiddy.event.BlockStateChangeEvent;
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
import dev.skiddy.setting.ColorPaletteSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.WorldUtils;
import dev.skiddy.util.world.BiomeBlockChecks;
import dev.skiddy.util.world.BlockScanFlags;
import dev.skiddy.util.world.BlockStateChecks;
import dev.skiddy.util.world.ChunkLightReader;
import dev.skiddy.util.world.GrowableBlockType;
import dev.skiddy.util.world.LightChecks;
import dev.skiddy.util.world.NaturalBlockChecks;
import dev.skiddy.util.world.SusChunkActivity;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryKey;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.Heightmap.Type;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

public class SusChunkV2 extends Module {
   private static final int LIGHT_TYPE = NaturalBlockChecks.TYPES.length;
   private static final int KELP_TYPE = GrowableBlockType.KELP.ordinal();
   private static final int AMETHYST_TYPE = GrowableBlockType.AMETHYST.ordinal();
   private static final int CAVE_VINES_TYPE = GrowableBlockType.CAVE_VINES.ordinal();
   private NumberSetting simulationDistance;
   private ColorPaletteSetting chunkColor;
   private NumberSetting fillAlpha;
   private BooleanSetting smartAdjustment;
   private NumberSetting minFlag;
   private BooleanSetting enclosure;
   private NumberSetting unknownAlpha;
   private BooleanSetting holeFilter;
   private NumberSetting holeDistance;
   private final ConcurrentHashMap<ChunkPos, Integer> neighborCounts = new ConcurrentHashMap<>();
   private final ConcurrentHashMap<ChunkPos, SusChunkActivity> activity = new ConcurrentHashMap<>();
   private final ConcurrentHashMap<ChunkPos, Integer> neighborWeights = new ConcurrentHashMap<>();
   private final Set<ChunkPos> markedChunks = ConcurrentHashMap.newKeySet();
   private final Set<BlockPos> seenBlocks = ConcurrentHashMap.newKeySet();
   private final Set<ChunkPos> foundChunks = ConcurrentHashMap.newKeySet();
   private final Set<ChunkPos> pendingScans = ConcurrentHashMap.newKeySet();
   private final Object lock = new Object();
   private volatile Set<ChunkPos> confirmedChunks = Set.of();
   private volatile Set<ChunkPos> suspiciousChunks = Set.of();
   private final Color fillColor = new Color(0, 0, 0, 0);
   private final Color outlineColor = new Color(0, 0, 0, 0);
   private final Color suspiciousColor = new Color(0, 0, 0, 0);
   private ExecutorService executor;
   private RegistryKey<World> registryKey;
   private volatile int generation;
   private volatile boolean reclassifyPending;
   private int tickCounter;
   private static final String SERVER_BRAND = "DonutFolia";

   @Override
   public void init() {
      this.setModuleInfo(176, -1, ModuleCategory.BASEFINDING);
      this.simulationDistance = new NumberSetting(253, 2.0, 16.0, 4.0, 1.0);
      this.chunkColor = new ColorPaletteSetting(37, 255, 0, 0);
      this.fillAlpha = new NumberSetting(236, 0.0, 255.0, 40.0, 1.0);
      this.smartAdjustment = new BooleanSetting(61, true);
      this.minFlag = new NumberSetting(143, 1.0, 500.0, 40.0, 1.0);
      this.enclosure = new BooleanSetting(187, true);
      this.unknownAlpha = new NumberSetting(205, 0.0, 255.0, 0.0, 1.0);
      this.holeFilter = new BooleanSetting(228, false);
      this.holeDistance = new NumberSetting(242, 0.0, 8.0, 2.0, 1.0);
      Setting[] settings = new Setting[]{
         this.simulationDistance,
         this.chunkColor,
         this.fillAlpha,
         this.smartAdjustment,
         this.minFlag,
         this.enclosure,
         this.unknownAlpha,
         this.holeFilter,
         this.holeDistance
      };
      this.addSettings(settings);
      this.minFlag.setVisibility(this.smartAdjustment::isValue);
      this.enclosure.setVisibility(this.smartAdjustment::isValue);
      this.unknownAlpha.setVisibility(this.smartAdjustment::isValue);
      this.holeDistance.setVisibility(this.holeFilter::isValue);
      this.holeFilter.onChanged(() -> this.onHoleFilterChanged());
      this.simulationDistance.onChanged(() -> this.requestReclassify());
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.reset();
      this.executor = Executors.newSingleThreadExecutor();
      this.registryKey = this.client.world != null ? this.client.world.getRegistryKey() : null;
      this.reclassifyPending = false;
      this.tickScan();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      if (this.executor != null) {
         this.executor.shutdownNow();
         this.executor = null;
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
   public void onBlockStateChange(BlockStateChangeEvent event) {
      if (this.client.world != null) {
         if (event.newState.isOf(Blocks.KELP)) {
            if (this.isTargetServer()) {
               int age = event.newState.get(Properties.AGE_25);
               BlockPos pos = event.position.toImmutable();
               if (this.seenBlocks.add(pos)) {
                  if (age != 0) {
                     if (age < 25) {
                        if (this.client.world.getBlockState(pos.up()).isOf(Blocks.WATER)) {
                           ChunkPos chunkPos = new ChunkPos(pos);
                           if (this.markedChunks.add(chunkPos)) {
                              this.scheduleScan(chunkPos);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.world != null && this.client.player != null) {
         RegistryKey<World> dimension = this.client.world.getRegistryKey();
         if (dimension != this.registryKey) {
            this.reset();
            this.registryKey = dimension;
         }

         if (this.reclassifyPending) {
            this.reclassifyPending = false;
            this.tickScan();
         }

         this.classify();
         if (++this.tickCounter >= 20) {
            this.tickCounter = 0;
            this.queueChunks();
         }
      }
   }

   private void reset() {
      synchronized (this.lock) {
         this.generation++;
         this.neighborCounts.clear();
         this.neighborWeights.clear();
         this.activity.clear();
         this.foundChunks.clear();
         this.pendingScans.clear();
         this.markedChunks.clear();
         this.seenBlocks.clear();
      }

      this.confirmedChunks = Set.of();
      this.suspiciousChunks = Set.of();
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

      for (ChunkPos pos : this.activity.keySet()) {
         if (Math.abs(pos.x - playerChunkX) > range || Math.abs(pos.z - playerChunkZ) > range) {
            this.removeActivity(pos);
         }
      }

      this.markedChunks.removeIf(element -> isOutOfRange(playerChunkX, range, playerChunkZ, element));
      this.seenBlocks.removeIf(element -> isOutOfRange(playerChunkX, range, playerChunkZ, element));
   }

   private void scheduleScan(ChunkPos pos) {
      ExecutorService executor = this.executor;
      if (executor != null && !executor.isShutdown()) {
         if (this.pendingScans.add(pos)) {
            int generation = this.generation;
            executor.submit(() -> this.onScanFinished(pos, generation));
         }
      }
   }

   private void scanChunk(ChunkPos pos, WorldChunk chunk, int generation) {
      SusChunkActivity previous = this.removeActivity(pos);
      BlockScanFlags result = this.scan(pos, chunk);
      boolean found = result.found() || previous != null && previous.found();
      boolean special = result.special() || previous != null && previous.special();
      int count = Math.max(result.count(), previous != null ? previous.count() : 0);
      synchronized (this.lock) {
         if (generation == this.generation) {
            int radius = this.simulationDistance.getInt();
            this.foundChunks.add(pos);
            this.activity.put(pos, new SusChunkActivity(found, radius, special, count));
            if (found) {
               this.spread(pos, radius, count);
            }
         }
      }
   }

   private void spread(ChunkPos pos, int radius, int value) {
      for (int dx = -radius; dx <= radius; dx++) {
         for (int dz = -radius; dz <= radius; dz++) {
            this.neighborCounts.merge(new ChunkPos(pos.x + dx, pos.z + dz), 1, Integer::sum);
         }
      }

      int wideRadius = weightRadius(radius);

      for (int dx = -wideRadius; dx <= wideRadius; dx++) {
         for (int dz = -wideRadius; dz <= wideRadius; dz++) {
            this.neighborWeights.merge(new ChunkPos(pos.x + dx, pos.z + dz), value, Integer::sum);
         }
      }
   }

   private static int weightRadius(int radius) {
      return 2 * radius + 2;
   }

   private SusChunkActivity removeActivity(ChunkPos pos) {
      synchronized (this.lock) {
         SusChunkActivity removed = this.activity.remove(pos);
         this.foundChunks.remove(pos);
         if (removed == null) {
            return null;
         }

         if (removed.found()) {
            int radius = removed.radius();

            for (int dx = -radius; dx <= radius; dx++) {
               for (int dz = -radius; dz <= radius; dz++) {
                  this.neighborCounts.computeIfPresent(new ChunkPos(pos.x + dx, pos.z + dz), (target, value) -> decrementCount(target, value));
               }
            }

            int wideRadius = weightRadius(radius);
            int amount = removed.count();

            for (int dx = -wideRadius; dx <= wideRadius; dx++) {
               for (int dz = -wideRadius; dz <= wideRadius; dz++) {
                  this.neighborWeights.computeIfPresent(new ChunkPos(pos.x + dx, pos.z + dz), (target, value) -> decrement(amount, target, value));
               }
            }
         }

         return removed;
      }
   }

   private void classify() {
      Set<ChunkPos> confirmed = new HashSet<>();
      Set<ChunkPos> suspicious = new HashSet<>();
      boolean rangeCheck = this.holeFilter.isValue();
      int range = this.holeDistance.getInt();
      boolean heatCheck = this.smartAdjustment.isValue();
      boolean neighbourCheck = this.enclosure.isValue();
      int threshold = this.minFlag.getInt();
      int radius = this.simulationDistance.getInt();

      for (ChunkPos pos : this.foundChunks) {
         if (this.client.world.isChunkLoaded(pos.x, pos.z) && !this.neighborCounts.containsKey(pos) && (!rangeCheck || !this.hasFoundNearby(pos, range))) {
            if (heatCheck) {
               int heat = this.neighborWeights.getOrDefault(pos, 0);
               if (heat < threshold || neighbourCheck && !this.isEnclosed(pos, radius)) {
                  suspicious.add(pos);
                  continue;
               }
            }

            confirmed.add(pos);
         }
      }

      this.confirmedChunks = confirmed;
      this.suspiciousChunks = suspicious;
   }

   private boolean hasFoundNearby(ChunkPos pos, int range) {
      for (int dx = -range; dx <= range; dx++) {
         for (int dz = -range; dz <= range; dz++) {
            SusChunkActivity entry = this.activity.get(new ChunkPos(pos.x + dx, pos.z + dz));
            if (entry != null && entry.special()) {
               return true;
            }
         }
      }

      return false;
   }

   private boolean isEnclosed(ChunkPos pos, int radius) {
      int wideRadius = weightRadius(radius);
      int hits = 0;
      if (this.hasFoundInDirection(pos, 1, 0, wideRadius)) {
         hits++;
      }

      if (this.hasFoundInDirection(pos, -1, 0, wideRadius)) {
         hits++;
      }

      if (this.hasFoundInDirection(pos, 0, 1, wideRadius)) {
         hits++;
      }

      if (this.hasFoundInDirection(pos, 0, -1, wideRadius)) {
         hits++;
      }

      return hits >= 3;
   }

   private boolean hasFoundInDirection(ChunkPos pos, int dirX, int dirZ, int length) {
      for (int distance = 1; distance <= length; distance++) {
         for (int offset = -length; offset <= length; offset++) {
            int x = pos.x + dirX * distance + dirZ * offset;
            int z = pos.z + dirZ * distance + dirX * offset;
            if (this.neighborCounts.containsKey(new ChunkPos(x, z))) {
               return true;
            }
         }
      }

      return false;
   }

   private BlockScanFlags scan(ChunkPos pos, WorldChunk chunk) {
      ChunkLightReader scanner = new ChunkLightReader(this.client.world);
      boolean brandMatches = this.isTargetServer();
      int limit = (int)this.getDataValue(0L);
      int count = brandMatches && this.markedChunks.contains(pos) ? 1 : 0;
      int sectionCount = this.scanSections(chunk, scanner, pos, brandMatches, count, limit);
      count = this.scanSurface(chunk, scanner, pos, brandMatches, sectionCount, limit);
      boolean special = this.holeFilter.isValue() && BlockStateChecks.hasShaft(pos);
      return new BlockScanFlags(count > 0, special, count);
   }

   private int scanSections(WorldChunk chunk, ChunkLightReader scanner, ChunkPos pos, boolean brandMatches, int count, int limit) {
      ChunkSection[] sections = chunk.getSectionArray();
      int bottomY = chunk.getBottomY();
      int startX = pos.getStartX();
      int startZ = pos.getStartZ();

      for (int index = 0; index < sections.length; index++) {
         if (count >= limit) {
            return count;
         }

         ChunkSection section = sections[index];
         if (section != null && !section.isEmpty() && section.hasAny(statex -> isCandidate(statex))) {
            int baseY = bottomY + (index << 4);

            for (int y = 0; y < 16; y++) {
               int worldY = baseY + y;

               for (int z = 0; z < 16; z++) {
                  for (int x = 0; x < 16; x++) {
                     BlockState state = section.getBlockState(x, y, z);
                     int type = typeOf(state);
                     if (type >= 0 && this.isSuspicious(scanner, startX + x, worldY, startZ + z, state, type, brandMatches)) {
                        if (++count >= limit) {
                           return count;
                        }
                     }
                  }
               }
            }
         }
      }

      return count;
   }

   private int scanSurface(WorldChunk chunk, ChunkLightReader scanner, ChunkPos pos, boolean brandMatches, int count, int limit) {
      if (count < limit && chunk.hasHeightmap(Type.MOTION_BLOCKING)) {
         Heightmap heightmap = chunk.getHeightmap(Type.MOTION_BLOCKING);
         int startX = pos.getStartX();
         int startZ = pos.getStartZ();
         int seaLevel = this.client.world.getSeaLevel();
         int mode = BiomeBlockChecks.lightThreshold(true);

         for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
               int worldX = startX + x;
               int worldZ = startZ + z;
               int height = heightmap.get(x, z);
               boolean matched = brandMatches && BiomeBlockChecks.isOnDeepslate(scanner, worldX, height, worldZ)
                  ? false
                  : BiomeBlockChecks.canSnowForm(this.client.world, scanner, worldX, height, worldZ, seaLevel, mode);
               if (matched || BiomeBlockChecks.canWaterFreeze(this.client.world, scanner, worldX, height, worldZ, seaLevel, mode)) {
                  if (++count >= limit) {
                     return count;
                  }
               }
            }
         }

         return count;
      } else {
         return count;
      }
   }

   private static int typeOf(BlockState state) {
      GrowableBlockType type = NaturalBlockChecks.typeOf(state);
      if (type != null) {
         return type.ordinal();
      } else {
         return LightChecks.isSoil(state) ? LIGHT_TYPE : -1;
      }
   }

   private static boolean isCandidate(BlockState state) {
      return typeOf(state) >= 0;
   }

   private boolean isSuspicious(ChunkLightReader scanner, int x, int y, int z, BlockState state, int type, boolean brandMatches) {
      if (type == LIGHT_TYPE) {
         return LightChecks.isUnnatural(scanner, x, y, z, state);
      }

      if (brandMatches) {
         if (type == KELP_TYPE) {
            return NaturalBlockChecks.isShortKelp(scanner, x, y, z);
         }

         if (type == AMETHYST_TYPE) {
            return NaturalBlockChecks.isAmethystBud(state);
         }

         if (type == CAVE_VINES_TYPE) {
            return false;
         }
      }

      return NaturalBlockChecks.isGrown(scanner, x, y, z, state);
   }

   private boolean isTargetServer() {
      if (this.client.getNetworkHandler() == null) {
         return false;
      }

      String brand = this.client.getNetworkHandler().getBrand();
      return brand != null && brand.contains("DonutFolia");
   }

   @Subscribe
   public void onRender3D(Render3DEvent event) {
      if (this.client.world != null) {
         this.fillColor.set(this.chunkColor.copyColor()).setA(this.fillAlpha.getInt());
         this.outlineColor.set(this.chunkColor.copyColor()).setA(255);

         for (ChunkPos element : this.confirmedChunks) {
            renderChunk(event, element, this.fillColor, this.outlineColor);
         }

         int suspiciousAlpha = this.unknownAlpha.getInt();
         if (this.smartAdjustment.isValue() && suspiciousAlpha != 0) {
            this.suspiciousColor.set(this.chunkColor.copyColor()).setA(suspiciousAlpha);

            for (ChunkPos element : this.suspiciousChunks) {
               renderChunk(event, element, this.suspiciousColor, this.suspiciousColor);
            }
         }
      }
   }

   private static void renderChunk(Render3DEvent event, ChunkPos pos, Color fill, Color outline) {
      event.renderer.box(pos.getStartX(), 63.0, pos.getStartZ(), pos.getStartX() + 16, 63.1, pos.getStartZ() + 16, fill, outline, BoxRenderMode.Both, 0);
   }

   private static Integer decrement(int amount, ChunkPos pos, int value) {
      return value <= amount ? null : value - amount;
   }

   private static Integer decrementCount(ChunkPos pos, int value) {
      return value > 1 ? value - 1 : null;
   }

   private void onScanFinished(ChunkPos pos, int generation) {
      this.pendingScans.remove(pos);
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

   private static boolean isOutOfRange(int playerChunkX, int range, int playerChunkZ, BlockPos pos) {
      return Math.abs((pos.getX() >> 4) - playerChunkX) > range || Math.abs((pos.getZ() >> 4) - playerChunkZ) > range;
   }

   private static boolean isOutOfRange(int playerChunkX, int range, int playerChunkZ, ChunkPos pos) {
      return Math.abs(pos.x - playerChunkX) > range || Math.abs(pos.z - playerChunkZ) > range;
   }

   private void requestReclassify() {
      this.reclassifyPending = true;
   }

   private void onHoleFilterChanged() {
      if (this.holeFilter.isValue()) {
         this.reclassifyPending = true;
      }
   }
}
