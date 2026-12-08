package dev.skiddy.util.world;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FluidBlock;
import net.minecraft.block.SnowBlock;
import net.minecraft.fluid.Fluids;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.Biome.Precipitation;

public class BiomeBlockChecks {
   public static final int MAX_LIGHT = 15;
   public static final int LIGHT_THRESHOLD = 10;
   public static final int NO_LIGHT_CHECK = Integer.MIN_VALUE;

   private BiomeBlockChecks() {
   }

   public static int lightThreshold(boolean enabled) {
      return enabled ? 10 : Integer.MIN_VALUE;
   }

   public static boolean canSnowForm(World world, ChunkLightReader chunks, int x, int y, int z, int seaLevel, int light) {
      if (world.isOutOfHeightLimit(y)) {
         return false;
      }

      boolean air = chunks.getBlockState(x, y, z).isAir();
      if (!air) {
         return false;
      }

      if (!canSnowSurvive(world, chunks, x, y, z)) {
         return false;
      }

      BlockPos pos = new BlockPos(x, y, z);
      return biomeAt(world, pos).getPrecipitation(pos, seaLevel) != Precipitation.SNOW ? false : noLightSourceNearby(world, chunks, x, y, z, light);
   }

   public static boolean canWaterFreeze(World world, ChunkLightReader chunks, int x, int y, int z, int seaLevel, int light) {
      int belowY = y - 1;
      if (world.isOutOfHeightLimit(belowY)) {
         return false;
      } else {
         BlockState below = chunks.getBlockState(x, belowY, z);
         if (!(below.getBlock() instanceof FluidBlock)) {
            return false;
         } else if (below.getFluidState().getFluid() != Fluids.WATER) {
            return false;
         } else if (!isColumnLoaded(world, x - 1, z)) {
            return false;
         } else if (!isColumnLoaded(world, x + 1, z)) {
            return false;
         } else if (!isColumnLoaded(world, x, z - 1)) {
            return false;
         } else if (!isColumnLoaded(world, x, z + 1)) {
            return false;
         } else {
            boolean enclosedByWater = isWater(chunks, x - 1, belowY, z)
               && isWater(chunks, x + 1, belowY, z)
               && isWater(chunks, x, belowY, z - 1)
               && isWater(chunks, x, belowY, z + 1);
            if (enclosedByWater) {
               return false;
            } else {
               return biomeAt(world, new BlockPos(x, y, z)).doesNotSnow(new BlockPos(x, belowY, z), seaLevel)
                  ? false
                  : noLightSourceNearby(world, chunks, x, belowY, z, light);
            }
         }
      }
   }

   public static boolean isOnDeepslate(ChunkLightReader chunks, int x, int y, int z) {
      return chunks.getBlockState(x, y - 1, z).isOf(Blocks.DEEPSLATE);
   }

   private static Biome biomeAt(World world, BlockPos pos) {
      return world.getBiome(pos).value();
   }

   private static boolean canSnowSurvive(World world, ChunkLightReader chunks, int x, int y, int z) {
      BlockState below = chunks.getBlockState(x, y - 1, z);
      if (below.isIn(BlockTags.SNOW_LAYER_CANNOT_SURVIVE_ON)) {
         return false;
      } else if (below.isIn(BlockTags.SNOW_LAYER_CAN_SURVIVE_ON)) {
         return true;
      } else {
         return below.isOf(Blocks.SNOW) && below.get(SnowBlock.LAYERS) == 8
            ? true
            : Block.isFaceFullSquare(below.getCollisionShape(world, new BlockPos(x, y - 1, z)), Direction.UP);
      }
   }

   private static boolean isWater(ChunkLightReader chunks, int x, int y, int z) {
      return chunks.getBlockState(x, y, z).getFluidState().isIn(FluidTags.WATER);
   }

   private static boolean isColumnLoaded(World world, int x, int z) {
      return world.isChunkLoaded(x >> 4, z >> 4);
   }

   public static boolean noLightSourceNearby(World world, ChunkLightReader chunks, int x, int y, int z, int light) {
      int range = 15 - light;
      if (range < 0) {
         return true;
      }

      if (range > 15) {
         range = 15;
      }

      for (int chunkX = x - range >> 4; chunkX <= x + range >> 4; chunkX++) {
         for (int chunkZ = z - range >> 4; chunkZ <= z + range >> 4; chunkZ++) {
            if (!world.isChunkLoaded(chunkX, chunkZ)) {
               return false;
            }
         }
      }

      for (int dx = -range; dx <= range; dx++) {
         int rangeY = range - Math.abs(dx);

         for (int dy = -rangeY; dy <= rangeY; dy++) {
            int rangeZ = rangeY - Math.abs(dy);

            for (int dz = -rangeZ; dz <= rangeZ; dz++) {
               int luminance = chunks.getBlockState(x + dx, y + dy, z + dz).getLuminance();
               if (luminance != 0) {
                  int distance = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
                  if (luminance - distance >= light) {
                     return false;
                  }
               }
            }
         }
      }

      return true;
   }
}
