package dev.skiddy.module.impl;

import dev.skiddy.event.BlockStateChangeEvent;
import dev.skiddy.event.ChunkDataEvent;
import dev.skiddy.event.Render3DEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.render.BoxRenderMode;
import dev.skiddy.render.Renderer3D;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.OreListSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.setting.StringSetting;
import dev.skiddy.util.OreEntry;
import dev.skiddy.util.WorldUtils;
import dev.skiddy.util.world.OrePlacement;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.BlockPos.Mutable;
import net.minecraft.util.math.random.ChunkRandom;
import net.minecraft.util.math.random.ChunkRandom.RandomProvider;
import net.minecraft.world.Heightmap.Type;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;

public class OreSim extends Module {
   private final Map<Long, Map<OrePlacement, Set<Vec3d>>> byChunk = new ConcurrentHashMap<>();
   private StringSetting seed;
   private NumberSetting chunkRange;
   private BooleanSetting airCheckOnLoad;
   private BooleanSetting airCheckRecheck;
   private BooleanSetting tracers;
   private OreListSetting selectedOres;
   private long worldSeed;
   private Map<RegistryKey<Biome>, List<OrePlacement>> byBiome;

   @Override
   public void init() {
      this.setModuleInfo(214, -1, ModuleCategory.RENDER);
      this.seed = new StringSetting(221, "");
      this.chunkRange = new NumberSetting(99, 1.0, 10.0, 5.0, 1.0);
      this.airCheckOnLoad = new BooleanSetting(172, false);
      this.airCheckRecheck = new BooleanSetting(195, true);
      this.tracers = new BooleanSetting(154, false);
      this.selectedOres = new OreListSetting(new HashSet<>());
      Setting[] settings = new Setting[]{this.seed, this.chunkRange, this.airCheckOnLoad, this.airCheckRecheck, this.tracers, this.selectedOres};
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      if (this.client.player != null && this.client.world != null) {
         String seedText = this.seed.getValue().trim();
         if (seedText.isEmpty()) {
            this.disableWithMessage("Set a Server Seed before enabling.");
         } else {
            try {
               this.worldSeed = Long.parseLong(seedText);
            } catch (NumberFormatException e) {
               this.disableWithMessage("Server Seed must be a valid 64-bit number.");
               return;
            }

            this.reload();
            super.onEnable();
         }
      } else {
         this.disableWithMessage("Join a world before enabling.");
      }
   }

   @Override
   public void onDisable() {
      this.byChunk.clear();
      this.byBiome = null;
      super.onDisable();
   }

   @Subscribe
   public void onRender3D(Render3DEvent event) {
      if (this.client.player != null && this.byBiome != null) {
         int playerChunkX = this.client.player.getChunkPos().x;
         int playerChunkZ = this.client.player.getChunkPos().z;
         int range = this.chunkRange.getInt();

         for (int ring = 0; ring <= range; ring++) {
            for (int chunkX = -ring + playerChunkX; chunkX <= ring + playerChunkX; chunkX++) {
               this.drawChunk(chunkX, playerChunkZ + ring - range, event);
            }

            for (int chunkX = -ring + 1 + playerChunkX; chunkX < ring + playerChunkX; chunkX++) {
               this.drawChunk(chunkX, playerChunkZ - ring + range + 1, event);
            }
         }
      }
   }

   private void drawChunk(int chunkX, int chunkZ, Render3DEvent event) {
      long chunkKey = ChunkPos.toLong(chunkX, chunkZ);
      if (this.byChunk.containsKey(chunkKey)) {
         for (Entry<OrePlacement, Set<Vec3d>> entry : this.byChunk.get(chunkKey).entrySet()) {
            OrePlacement placement = entry.getKey();
            boolean selected = false;

            for (OreEntry ore : this.selectedOres.getValues()) {
               if (placement.color.getPacked() == ore.color().getPacked()) {
                  selected = true;
                  break;
               }
            }

            if (selected) {
               Color color = placement.color;
               Color boxColor = new Color(color.r, color.g, color.b, 150);

               for (Vec3d pos : entry.getValue()) {
                  event.renderer.box(pos.x, pos.y, pos.z, pos.x + 1.0, pos.y + 1.0, pos.z + 1.0, boxColor, boxColor, BoxRenderMode.Lines, 0);
                  if (this.tracers.isValue()) {
                     Color tracerColor = new Color(color.r, color.g, color.b, 255);
                     event.renderer
                        .line(
                           Renderer3D.cameraOrigin.x, Renderer3D.cameraOrigin.y, Renderer3D.cameraOrigin.z, pos.x + 0.5, pos.y + 0.5, pos.z + 0.5, tracerColor
                        );
                  }
               }
            }
         }
      }
   }

   @Subscribe
   public void onBlockStateChange(BlockStateChangeEvent event) {
      if (this.airCheckRecheck.isValue() && !event.newState.isOpaque()) {
         long chunkKey = new ChunkPos(event.position).toLong();
         if (this.byChunk.containsKey(chunkKey)) {
            Vec3d pos = Vec3d.of(event.position);

            for (Set<Vec3d> positions : this.byChunk.get(chunkKey).values()) {
               positions.remove(pos);
            }
         }
      }
   }

   private void scanLoaded() {
      if (this.client.player != null) {
         for (WorldChunk chunk : WorldUtils.loadedChunks()) {
            this.scanChunk(chunk);
         }
      }
   }

   private void reload() {
      this.byBiome = OrePlacement.byBiome();
      this.byChunk.clear();
      if (this.client.world != null) {
         this.scanLoaded();
      }
   }

   @Subscribe
   public void onChunkData(ChunkDataEvent event) {
      int chunkZ = event.packet.getChunkZ();
      int chunkX = event.packet.getChunkX();
      WorldChunk chunk = this.client.world.getChunk(chunkX, chunkZ);
      this.scanChunk(chunk);
   }

   private void scanChunk(Chunk chunk) {
      if (this.byBiome != null) {
         ChunkPos chunkPos = chunk.getPos();
         long chunkKey = chunkPos.toLong();
         ClientWorld world = this.client.world;
         if (!this.byChunk.containsKey(chunkKey) && world != null) {
            Set<RegistryKey<Biome>> biomes = new HashSet<>();
            ChunkPos.stream(chunkPos, 1).forEach(pos -> collectBiomes(world, biomes, pos));
            Set<OrePlacement> placements = biomes.stream().flatMap(biomex -> this.featuresFor(biomex)).collect(Collectors.toSet());
            int baseX = chunkPos.x << 4;
            int baseZ = chunkPos.z << 4;
            ChunkRandom random = new ChunkRandom(RandomProvider.XOROSHIRO.create(0L));
            long populationSeed = random.setPopulationSeed(this.worldSeed, baseX, baseZ);
            Map<OrePlacement, Set<Vec3d>> found = new HashMap<>();

            for (OrePlacement placement : placements) {
               Set<Vec3d> positions = new HashSet<>();
               random.setDecoratorSeed(populationSeed, placement.index, placement.step);
               int count = placement.count.get(random);

               for (int i = 0; i < count; i++) {
                  if (placement.rarity == 1.0F || !(random.nextFloat() >= 1.0F / placement.rarity)) {
                     int x = random.nextInt(16) + baseX;
                     int z = random.nextInt(16) + baseZ;
                     int y = placement.height.get(random, placement.heightContext);
                     BlockPos origin = new BlockPos(x, y, z);
                     RegistryKey<Biome> biome = chunk.getBiomeForNoiseGen(x, y, z).getKey().get();
                     if (this.placementsFor(biome).contains(placement)) {
                        if (placement.scattered) {
                           positions.addAll(this.generateScattered(world, random, origin, placement.size));
                        } else {
                           positions.addAll(this.generateOre(world, random, origin, placement.size, placement.discardOnAirChance));
                        }
                     }
                  }
               }

               if (!positions.isEmpty()) {
                  found.put(placement, positions);
               }
            }

            this.byChunk.put(chunkKey, found);
         }
      }
   }

   private List<OrePlacement> placementsFor(RegistryKey<Biome> biome) {
      return this.byBiome.containsKey(biome) ? this.byBiome.get(biome) : this.byBiome.values().stream().findAny().get();
   }

   private ArrayList<Vec3d> generateOre(ClientWorld world, ChunkRandom random, BlockPos origin, int size, float discardOnAirChance) {
      float angle = random.nextFloat() * (float) Math.PI;
      float spread = size / 8.0F;
      int radius = MathHelper.ceil((size / 16.0F * 2.0F + 1.0F) / 2.0F);
      double startX = origin.getX() + Math.sin(angle) * spread;
      double endX = origin.getX() - Math.sin(angle) * spread;
      double startZ = origin.getZ() + Math.cos(angle) * spread;
      double endZ = origin.getZ() - Math.cos(angle) * spread;
      double startY = origin.getY() + random.nextInt(3) - 2;
      double endY = origin.getY() + random.nextInt(3) - 2;
      int minX = origin.getX() - MathHelper.ceil(spread) - radius;
      int minY = origin.getY() - 2 - radius;
      int minZ = origin.getZ() - MathHelper.ceil(spread) - radius;
      int horizontalSize = 2 * (MathHelper.ceil(spread) + radius);
      int verticalSize = 2 * (2 + radius);

      for (int x = minX; x <= minX + horizontalSize; x++) {
         for (int z = minZ; z <= minZ + horizontalSize; z++) {
            if (minY <= world.getTopY(Type.MOTION_BLOCKING, x, z)) {
               return this.generateVein(
                  world, random, size, startX, endX, startZ, endZ, startY, endY, minX, minY, minZ, horizontalSize, verticalSize, discardOnAirChance
               );
            }
         }
      }

      return new ArrayList<>();
   }

   private ArrayList<Vec3d> generateVein(
      ClientWorld world,
      ChunkRandom random,
      int size,
      double startX,
      double endX,
      double startZ,
      double endZ,
      double startY,
      double endY,
      int minX,
      int minY,
      int minZ,
      int horizontalSize,
      int verticalSize,
      float discardOnAirChance
   ) {
      BitSet placed = new BitSet(horizontalSize * verticalSize * horizontalSize);
      Mutable mutable = new Mutable();
      double[] spheres = new double[size * 4];
      ArrayList<Vec3d> positions = new ArrayList<>();

      for (int i = 0; i < size; i++) {
         float progress = (float)i / size;
         double x = MathHelper.lerp(progress, startX, endX);
         double y = MathHelper.lerp(progress, startY, endY);
         double z = MathHelper.lerp(progress, startZ, endZ);
         double scale = random.nextDouble() * size / 16.0;
         double sphereRadius = ((MathHelper.sin((float) Math.PI * progress) + 1.0F) * scale + 1.0) / 2.0;
         spheres[i * 4] = x;
         spheres[i * 4 + 1] = y;
         spheres[i * 4 + 2] = z;
         spheres[i * 4 + 3] = sphereRadius;
      }

      for (int i = 0; i < size - 1; i++) {
         if (!(spheres[i * 4 + 3] <= 0.0)) {
            for (int j = i + 1; j < size; j++) {
               if (!(spheres[j * 4 + 3] <= 0.0)) {
                  double dx = spheres[i * 4] - spheres[j * 4];
                  double dy = spheres[i * 4 + 1] - spheres[j * 4 + 1];
                  double dz = spheres[i * 4 + 2] - spheres[j * 4 + 2];
                  double dr = spheres[i * 4 + 3] - spheres[j * 4 + 3];
                  if (dr * dr > dx * dx + dy * dy + dz * dz) {
                     if (dr > 0.0) {
                        spheres[j * 4 + 3] = -1.0;
                     } else {
                        spheres[i * 4 + 3] = -1.0;
                     }
                  }
               }
            }
         }
      }

      for (int i = 0; i < size; i++) {
         double sphereRadius = spheres[i * 4 + 3];
         if (!(sphereRadius < 0.0)) {
            double centerX = spheres[i * 4];
            double centerY = spheres[i * 4 + 1];
            double centerZ = spheres[i * 4 + 2];
            int fromX = Math.max(MathHelper.floor(centerX - sphereRadius), minX);
            int fromY = Math.max(MathHelper.floor(centerY - sphereRadius), minY);
            int fromZ = Math.max(MathHelper.floor(centerZ - sphereRadius), minZ);
            int toX = Math.max(MathHelper.floor(centerX + sphereRadius), fromX);
            int toY = Math.max(MathHelper.floor(centerY + sphereRadius), fromY);
            int toZ = Math.max(MathHelper.floor(centerZ + sphereRadius), fromZ);

            for (int x = fromX; x <= toX; x++) {
               double nx = (x + 0.5 - centerX) / sphereRadius;
               if (nx * nx < 1.0) {
                  for (int y = fromY; y <= toY; y++) {
                     double ny = (y + 0.5 - centerY) / sphereRadius;
                     if (nx * nx + ny * ny < 1.0) {
                        for (int z = fromZ; z <= toZ; z++) {
                           double nz = (z + 0.5 - centerZ) / sphereRadius;
                           if (nx * nx + ny * ny + nz * nz < 1.0) {
                              int bit = x - minX + (y - minY) * horizontalSize + (z - minZ) * horizontalSize * verticalSize;
                              if (!placed.get(bit)) {
                                 placed.set(bit);
                                 mutable.set(x, y, z);
                                 boolean skipAirCheck = !this.airCheckOnLoad.isValue();
                                 if (y >= world.getBottomY()
                                    && y < world.getBottomY() + world.getHeight()
                                    && (skipAirCheck || world.getBlockState(mutable).isOpaque())
                                    && this.shouldPlace(world, mutable, discardOnAirChance, random)) {
                                    positions.add(new Vec3d(x, y, z));
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      return positions;
   }

   private boolean shouldPlace(ClientWorld world, BlockPos pos, float chance, ChunkRandom random) {
      if (chance == 0.0F) {
         return true;
      }

      if (chance != 1.0F && random.nextFloat() >= chance) {
         return true;
      }

      for (Direction direction : Direction.values()) {
         if (!world.getBlockState(pos.add(direction.getVector())).isOpaque() && chance != 1.0F) {
            return false;
         }
      }

      return true;
   }

   private ArrayList<Vec3d> generateScattered(ClientWorld world, ChunkRandom random, BlockPos origin, int size) {
      ArrayList<Vec3d> positions = new ArrayList<>();
      int count = random.nextInt(size + 1);

      for (int i = 0; i < count; i++) {
         int spreadSize = Math.min(i, 7);
         int x = this.spread(random, spreadSize) + origin.getX();
         int y = this.spread(random, spreadSize) + origin.getY();
         int z = this.spread(random, spreadSize) + origin.getZ();
         boolean skipAirCheck = !this.airCheckOnLoad.isValue();
         if ((skipAirCheck || world.getBlockState(new BlockPos(x, y, z)).isOpaque()) && this.shouldPlace(world, new BlockPos(x, y, z), 1.0F, random)) {
            positions.add(new Vec3d(x, y, z));
         }
      }

      return positions;
   }

   private int spread(ChunkRandom random, int size) {
      return Math.round((random.nextFloat() - random.nextFloat()) * size);
   }

   private Stream<OrePlacement> featuresFor(RegistryKey<Biome> biome) {
      return this.placementsFor(biome).stream();
   }

   private static void collectBiomes(ClientWorld world, Set<RegistryKey<Biome>> biomes, ChunkPos pos) {
      Chunk chunk = world.getChunk(pos.x, pos.z, ChunkStatus.BIOMES, false);
      if (chunk != null) {
         for (ChunkSection section : chunk.getSectionArray()) {
            section.getBiomeContainer().forEachValue(entry -> addBiome(biomes, entry));
         }
      }
   }

   private static void addBiome(Set<RegistryKey<Biome>> biomes, RegistryEntry<Biome> entry) {
      biomes.add(entry.getKey().get());
   }
}
