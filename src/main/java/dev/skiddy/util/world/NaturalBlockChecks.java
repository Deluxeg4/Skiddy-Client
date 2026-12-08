package dev.skiddy.util.world;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.Direction;

public class NaturalBlockChecks {
   public static final GrowableBlockType[] TYPES = GrowableBlockType.values();

   private NaturalBlockChecks() {
   }

   public static GrowableBlockType typeOf(BlockState state) {
      Block block = state.getBlock();
      if (block == Blocks.KELP) {
         return GrowableBlockType.KELP;
      } else if (block == Blocks.CAVE_VINES) {
         return GrowableBlockType.CAVE_VINES;
      } else if (block == Blocks.WEEPING_VINES) {
         return GrowableBlockType.WEEPING_VINES;
      } else if (block == Blocks.BAMBOO) {
         return GrowableBlockType.BAMBOO;
      } else if (block == Blocks.SUGAR_CANE) {
         return GrowableBlockType.SUGAR_CANE;
      } else if (block == Blocks.CACTUS) {
         return GrowableBlockType.CACTUS;
      } else if (block == Blocks.COCOA) {
         return GrowableBlockType.COCOA;
      } else if (block == Blocks.SWEET_BERRY_BUSH) {
         return GrowableBlockType.BERRY;
      } else if (block == Blocks.NETHER_WART) {
         return GrowableBlockType.NETHER_WART;
      } else if (block == Blocks.PUMPKIN_STEM || block == Blocks.MELON_STEM) {
         return GrowableBlockType.STEM;
      } else if (block == Blocks.VINE) {
         return GrowableBlockType.VINE;
      } else if (block == Blocks.BUDDING_AMETHYST
         || block == Blocks.AMETHYST_CLUSTER
         || block == Blocks.SMALL_AMETHYST_BUD
         || block == Blocks.MEDIUM_AMETHYST_BUD
         || block == Blocks.LARGE_AMETHYST_BUD) {
         return GrowableBlockType.AMETHYST;
      } else if (block instanceof CropBlock) {
         return GrowableBlockType.CROP;
      } else {
         return block instanceof LeavesBlock ? GrowableBlockType.LEAVES : null;
      }
   }

   public static boolean isGrown(ChunkLightReader world, int x, int y, int z, BlockState state) {
      Block block = state.getBlock();
      if (block == Blocks.KELP) {
         if (state.get(Properties.AGE_25) >= 25) {
            return false;
         }

         BlockState above = world.getBlockState(x, y + 1, z);
         return above.isOf(Blocks.WATER);
      } else if (block == Blocks.CAVE_VINES || block == Blocks.WEEPING_VINES) {
         if (state.get(Properties.AGE_25) >= 25) {
            return false;
         }

         BlockState below = world.getBlockState(x, y - 1, z);
         return below.isAir();
      } else if (block == Blocks.BAMBOO) {
         if (state.get(Properties.STAGE) != 0) {
            return false;
         }

         BlockState above = world.getBlockState(x, y + 1, z);
         if (!above.isAir()) {
            return false;
         }

         int height = bambooHeight(world, x, y, z);
         return height + 1 >= 16 ? false : world.getLight(x, y + 1, z) >= 9;
      } else if (block == Blocks.SUGAR_CANE) {
         if (!world.getBlockState(x, y + 1, z).isAir()) {
            return false;
         }

         int height = columnHeight(world, Blocks.SUGAR_CANE, x, y, z);
         return height < 3;
      } else if (block == Blocks.CACTUS) {
         BlockState above = world.getBlockState(x, y + 1, z);
         if (!above.isAir()) {
            return false;
         }

         int age = state.get(Properties.AGE_15);
         if (age < 15) {
            return true;
         }

         int height = columnHeight(world, Blocks.CACTUS, x, y, z);
         return height < 3;
      } else if (block == Blocks.COCOA) {
         return state.get(Properties.AGE_2) < 2;
      } else if (block == Blocks.NETHER_WART) {
         return state.get(Properties.AGE_3) < 3;
      } else if (block == Blocks.SWEET_BERRY_BUSH) {
         int age = state.get(Properties.AGE_3);
         return age >= 3 ? false : world.getLight(x, y + 1, z) >= 9;
      } else if (block == Blocks.PUMPKIN_STEM || block == Blocks.MELON_STEM) {
         int age = state.get(Properties.AGE_7);
         return age >= 7 ? false : world.getLight(x, y, z) >= 9;
      } else if (block instanceof CropBlock) {
         return ((CropBlock)block).isMature(state) ? false : world.getLight(x, y, z) >= 9;
      } else if (block == Blocks.VINE) {
         return isGrownVine(world, x, y, z, state);
      } else {
         return block instanceof LeavesBlock ? isNaturalLeaves(state) : isGrownAmethyst(world, x, y, z, state, block);
      }
   }

   private static boolean isGrownVine(ChunkLightReader world, int x, int y, int z, BlockState state) {
      BlockState below = world.getBlockState(x, y - 1, z);
      return !below.isAir() ? false : state.get(Properties.NORTH) || state.get(Properties.EAST) || state.get(Properties.SOUTH) || state.get(Properties.WEST);
   }

   private static boolean isNaturalLeaves(BlockState state) {
      if (!state.contains(Properties.DISTANCE_1_7)) {
         return false;
      } else if (!state.contains(Properties.PERSISTENT)) {
         return false;
      } else {
         return state.get(Properties.DISTANCE_1_7) != 7 ? false : !state.get(Properties.PERSISTENT);
      }
   }

   private static boolean isGrownAmethyst(ChunkLightReader world, int x, int y, int z, BlockState state, Block block) {
      if (block == Blocks.BUDDING_AMETHYST) {
         for (Direction direction : Direction.values()) {
            BlockState neighbour = world.getBlockState(x + direction.getOffsetX(), y + direction.getOffsetY(), z + direction.getOffsetZ());
            if (neighbour.isAir()) {
               return true;
            }

            if (neighbour.isOf(Blocks.WATER) && neighbour.getFluidState().getLevel() == 8) {
               return true;
            }
         }

         return false;
      } else {
         if (!isAmethystBud(state)) {
            return false;
         }

         if (!state.contains(Properties.FACING)) {
            return false;
         }

         Direction facing = state.get(Properties.FACING);
         return world.getBlockState(x - facing.getOffsetX(), y - facing.getOffsetY(), z - facing.getOffsetZ()).isOf(Blocks.BUDDING_AMETHYST);
      }
   }

   public static boolean isAmethystBud(BlockState state) {
      return state.isOf(Blocks.SMALL_AMETHYST_BUD) || state.isOf(Blocks.MEDIUM_AMETHYST_BUD) || state.isOf(Blocks.LARGE_AMETHYST_BUD);
   }

   public static boolean isShortKelp(ChunkLightReader world, int x, int y, int z) {
      int maxHeight = 3;
      if (!world.getBlockState(x, y + 1, z).isOf(Blocks.WATER)) {
         return false;
      }

      int height = 1;

      while (height < maxHeight && world.getBlockState(x, y - height, z).isOf(Blocks.KELP_PLANT)) {
         height++;
      }

      return height < maxHeight;
   }

   private static int columnHeight(ChunkLightReader world, Block block, int x, int y, int z) {
      int height = 1;

      while (height < 3 && world.getBlockState(x, y - height, z).isOf(block)) {
         height++;
      }

      return height;
   }

   private static int bambooHeight(ChunkLightReader world, int x, int y, int z) {
      int height = 0;

      while (height < 16 && world.getBlockState(x, y - height - 1, z).isOf(Blocks.BAMBOO)) {
         height++;
      }

      return height;
   }
}
