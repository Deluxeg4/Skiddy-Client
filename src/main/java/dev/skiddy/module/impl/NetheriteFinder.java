package dev.skiddy.module.impl;

import dev.skiddy.event.BlockStateChangeEvent;
import dev.skiddy.event.ChunkDataEvent;
import dev.skiddy.event.Render3DEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.render.BoxRenderMode;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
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
import net.minecraft.block.Blocks;
import net.minecraft.client.render.Camera;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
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

public class NetheriteFinder extends Module {
   private static final long WORLD_SEED = 6608149111735331168L;
   private static final Color DEBRIS = new Color(130, 98, 83);
   private NumberSetting alpha;
   private NumberSetting range;
   private final Map<Long, Map<OrePlacement, Set<Vec3d>>> byChunk = new ConcurrentHashMap<>();
   private Map<RegistryKey<Biome>, List<OrePlacement>> byBiome;

   @Override
   public void init() {
      this.setModuleInfo(189, -1, ModuleCategory.DONUT);
      this.alpha = new NumberSetting(24, 1.0, 255.0, 125.0, 1.0);
      this.range = new NumberSetting(181, 1.0, 10.0, 5.0, 1.0);
      Setting[] settings = new Setting[]{this.alpha, this.range};
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.reload();
   }

   @Subscribe
   public void onRender3D(Render3DEvent event) {
      if (this.client.player != null && this.byBiome != null) {
         Camera camera = this.client.gameRenderer.getCamera();
         if (camera != null) {
            MatrixStack matrices = event.matrices;
            matrices.push();
            Vec3d cameraPos = camera.getCameraPos();
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(camera.getPitch()));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(camera.getYaw() + 180.0F));
            matrices.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
         }

         int playerChunkX = this.client.player.getChunkPos().x;
         int playerChunkZ = this.client.player.getChunkPos().z;
         int range = this.range.getInt();

         for (int ring = 0; ring <= range; ring++) {
            for (int chunkX = -ring + playerChunkX; chunkX <= ring + playerChunkX; chunkX++) {
               this.drawChunk(chunkX, playerChunkZ + ring - range, event);
            }

            for (int chunkX = -ring + 1 + playerChunkX; chunkX < ring + playerChunkX; chunkX++) {
               this.drawChunk(chunkX, playerChunkZ - ring + range + 1, event);
            }
         }

         event.matrices.pop();
      }
   }

   private void drawChunk(int chunkX, int chunkZ, Render3DEvent event) {
      long chunkKey = ChunkPos.toLong(chunkX, chunkZ);
      if (this.byChunk.containsKey(chunkKey)) {
         for (Entry<OrePlacement, Set<Vec3d>> entry : this.byChunk.get(chunkKey).entrySet()) {
            if (entry.getKey().color.getPacked() == DEBRIS.getPacked()) {
               for (Vec3d pos : entry.getValue()) {
                  event.renderer
                     .box(
                        pos.x,
                        pos.y,
                        pos.z,
                        pos.x + 1.0,
                        pos.y + 1.0,
                        pos.z + 1.0,
                        this.color(this.alpha.getInt()),
                        this.color(this.alpha.getInt()),
                        BoxRenderMode.Sides,
                        0
                     );
               }
            }
         }
      }
   }

   private void reload() {
      this.byChunk.clear();
      if (this.client.world != null) {
         this.byBiome = OrePlacement.byBiome();
         this.scanLoaded();
      }
   }

   private Color color(int alpha) {
      return new Color(191, 64, 191, alpha);
   }

   @Subscribe
   public void onChunkData(ChunkDataEvent event) {
      if (this.byBiome == null && this.client.world != null) {
         this.byBiome = OrePlacement.byBiome();
      }

      WorldChunk chunk = this.client.world.getChunk(event.packet.getChunkX(), event.packet.getChunkZ());
      this.scanChunk(chunk);
   }

   @Subscribe
   public void onBlockStateChange(BlockStateChangeEvent event) {
      if (event.newState.getBlock().equals(Blocks.AIR)) {
         long chunkKey = ChunkPos.toLong(event.position);
         if (this.byChunk.containsKey(chunkKey)) {
            Vec3d minedPos = Vec3d.of(event.position);

            for (Set<Vec3d> positions : this.byChunk.get(chunkKey).values()) {
               positions.remove(minedPos);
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

   private void scanChunk(Chunk chunk) {
      if (this.byBiome != null) {
         ChunkPos chunkPos = chunk.getPos();
         long chunkKey = chunkPos.toLong();
         ClientWorld world = this.client.world;
         if (!this.byChunk.containsKey(chunkKey) && world != null) {
            HashSet<RegistryKey<Biome>> biomes = new HashSet<>();
            ChunkPos.stream(chunkPos, 1).forEach(posx -> collectBiomes(world, biomes, posx));
            Set<OrePlacement> placements = biomes.stream().flatMap(biomex -> this.featuresFor(biomex)).collect(Collectors.toSet());
            int startX = chunkPos.x << 4;
            int startZ = chunkPos.z << 4;
            ChunkRandom random = new ChunkRandom(RandomProvider.XOROSHIRO.create(0L));
            long populationSeed = random.setPopulationSeed(6608149111735331168L, startX, startZ);
            HashMap<OrePlacement, Set<Vec3d>> found = new HashMap<>();

            for (OrePlacement ore : placements) {
               HashSet<Vec3d> positions = new HashSet<>();
               random.setDecoratorSeed(populationSeed, ore.index, ore.step);
               int count = ore.count.get(random);

               for (int i = 0; i < count; i++) {
                  if (ore.rarity == 1.0F || random.nextFloat() < 1.0F / ore.rarity) {
                     int x = random.nextInt(16) + startX;
                     int z = random.nextInt(16) + startZ;
                     int y = ore.height.get(random, ore.heightContext);
                     BlockPos pos = new BlockPos(x, y, z);
                     RegistryKey<Biome> biome = chunk.getBiomeForNoiseGen(x, y, z).getKey().get();
                     if (this.placementsFor(biome).contains(ore)) {
                        if (ore.scattered) {
                           positions.addAll(this.generateScattered(world, random, pos, ore.size));
                        } else {
                           positions.addAll(this.generateOre(world, random, pos, ore.size, ore.discardOnAirChance));
                        }
                     }
                  }
               }

               if (!positions.isEmpty()) {
                  found.put(ore, positions);
               }
            }

            this.byChunk.put(chunkKey, found);
         }
      }
   }

   private List<OrePlacement> placementsFor(RegistryKey<Biome> biome) {
      if (this.byBiome == null) {
         this.byBiome = OrePlacement.byBiome();
      }

      return this.byBiome.containsKey(biome) ? this.byBiome.get(biome) : this.byBiome.values().stream().findAny().get();
   }

   private ArrayList<Vec3d> generateOre(ClientWorld world, ChunkRandom random, BlockPos origin, int size, float discardOnAirChance) {
      float angle = random.nextFloat() * (float) Math.PI;
      float halfLength = size / 8.0F;
      int margin = MathHelper.ceil((size / 16.0F * 2.0F + 1.0F) / 2.0F);
      double startX = origin.getX() + Math.sin(angle) * halfLength;
      double endX = origin.getX() - Math.sin(angle) * halfLength;
      double startZ = origin.getZ() + Math.cos(angle) * halfLength;
      double endZ = origin.getZ() - Math.cos(angle) * halfLength;
      double startY = origin.getY() + random.nextInt(3) - 2;
      double endY = origin.getY() + random.nextInt(3) - 2;
      int minX = origin.getX() - MathHelper.ceil(halfLength) - margin;
      int minY = origin.getY() - 2 - margin;
      int minZ = origin.getZ() - MathHelper.ceil(halfLength) - margin;
      int width = 2 * (MathHelper.ceil(halfLength) + margin);
      int height = 2 * (2 + margin);

      for (int x = minX; x <= minX + width; x++) {
         for (int z = minZ; z <= minZ + width; z++) {
            if (minY <= world.getTopY(Type.MOTION_BLOCKING, x, z)) {
               return this.generateVein(world, random, size, startX, endX, startZ, endZ, startY, endY, minX, minY, minZ, width, height, discardOnAirChance);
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
      int width,
      int height,
      float discardOnAirChance
   ) {
      BitSet visited = new BitSet(width * height * width);
      Mutable mutable = new Mutable();
      double[] spheres = new double[size * 4];
      ArrayList<Vec3d> result = new ArrayList<>();
      int maxY = (int)this.getDataValue(0L);

      for (int i = 0; i < size; i++) {
         float progress = (float)i / size;
         double x = MathHelper.lerp(progress, startX, endX);
         double y = MathHelper.lerp(progress, startY, endY);
         double z = MathHelper.lerp(progress, startZ, endZ);
         double radiusBase = random.nextDouble() * size / 16.0;
         double radius = ((MathHelper.sin((float) Math.PI * progress) + 1.0F) * radiusBase + 1.0) / 2.0;
         spheres[i * 4] = x;
         spheres[i * 4 + 1] = y;
         spheres[i * 4 + 2] = z;
         spheres[i * 4 + 3] = radius;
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
         double radius = spheres[i * 4 + 3];
         if (!(radius < 0.0)) {
            double centerX = spheres[i * 4];
            double centerY = spheres[i * 4 + 1];
            double centerZ = spheres[i * 4 + 2];
            int fromX = Math.max(MathHelper.floor(centerX - radius), minX);
            int fromY = Math.max(MathHelper.floor(centerY - radius), minY);
            int fromZ = Math.max(MathHelper.floor(centerZ - radius), minZ);
            int toX = Math.max(MathHelper.floor(centerX + radius), fromX);
            int toY = Math.max(MathHelper.floor(centerY + radius), fromY);
            int toZ = Math.max(MathHelper.floor(centerZ + radius), fromZ);

            for (int bx = fromX; bx <= toX; bx++) {
               double fx = (bx + 0.5 - centerX) / radius;
               if (fx * fx < 1.0) {
                  for (int k = fromY; k <= toY; k++) {
                     double fy = (k + 0.5 - centerY) / radius;
                     if (fx * fx + fy * fy < 1.0) {
                        for (int bz = fromZ; bz <= toZ; bz++) {
                           double fz = (bz + 0.5 - centerZ) / radius;
                           if (fx * fx + fy * fy + fz * fz < 1.0) {
                              int index = bx - minX + (k - minY) * width + (bz - minZ) * width * height;
                              if (!visited.get(index)) {
                                 visited.set(index);
                                 mutable.set(bx, k, bz);
                                 if (k >= -64
                                    && k < maxY
                                    && world.getBlockState(mutable).isOpaque()
                                    && this.shouldPlace(world, mutable, discardOnAirChance, random)) {
                                    result.add(new Vec3d(bx, k, bz));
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

      return result;
   }

   private boolean shouldPlace(ClientWorld world, BlockPos pos, float chance, ChunkRandom random) {
      if (chance == 0.0F) {
         return true;
      }

      if (chance != 1.0F && !(random.nextFloat() < chance)) {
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
      ArrayList<Vec3d> result = new ArrayList<>();
      int count = random.nextInt(size + 1);

      for (int i = 0; i < count; i++) {
         int spread = Math.min(i, 7);
         int x = this.spread(random, spread) + origin.getX();
         int y = this.spread(random, spread) + origin.getY();
         int z = this.spread(random, spread) + origin.getZ();
         if (world.getBlockState(new BlockPos(x, y, z)).isOpaque() && this.shouldPlace(world, new BlockPos(x, y, z), 1.0F, random)) {
            result.add(new Vec3d(x, y, z));
         }
      }

      return result;
   }

   private int spread(ChunkRandom random, int spread) {
      return Math.round((random.nextFloat() - random.nextFloat()) * spread);
   }

   private Stream<OrePlacement> featuresFor(RegistryKey<Biome> biome) {
      return this.placementsFor(biome).stream();
   }

   private static void collectBiomes(ClientWorld world, Set<RegistryKey<Biome>> biomes, ChunkPos chunkPos) {
      Chunk chunk = world.getChunk(chunkPos.x, chunkPos.z, ChunkStatus.BIOMES, false);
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
