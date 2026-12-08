package dev.skiddy.util.world;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.SnowBlock;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.Direction;
import net.minecraft.world.chunk.light.ChunkLightProvider;

public class LightChecks {
   private LightChecks() {
   }

   public static boolean isSoil(BlockState state) {
      return isSpreading(state) || state.isOf(Blocks.DIRT);
   }

   public static boolean isSpreading(BlockState state) {
      return state.isOf(Blocks.GRASS_BLOCK) || state.isOf(Blocks.MYCELIUM);
   }

   public static boolean isUnnatural(ChunkLightReader chunk, int x, int y, int z, BlockState state) {
      BlockState above = chunk.getBlockState(x, y + 1, z);
      if (isSpreading(state)) {
         return smothers(above);
      } else if (!state.isOf(Blocks.DIRT)) {
         return false;
      } else if (smothers(above)) {
         return false;
      } else {
         return above.getFluidState().isIn(FluidTags.WATER) ? false : hasSpreadSource(chunk, x, y, z);
      }
   }

   public static boolean smothers(BlockState above) {
      if (above.isOf(Blocks.SNOW) && above.get(SnowBlock.LAYERS) == 1) {
         return false;
      } else {
         return above.getFluidState().getLevel() == 8
            ? true
            : ChunkLightProvider.getRealisticOpacity(Blocks.GRASS_BLOCK.getDefaultState(), above, Direction.UP, above.getOpacity()) >= 15;
      }
   }

   private static boolean hasSpreadSource(ChunkLightReader chunk, int x, int y, int z) {
      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            for (int sourceY = y - 1; sourceY <= y + 3; sourceY++) {
               if (dx != 0 || dz != 0 || sourceY != y) {
                  int sourceX = x + dx;
                  int sourceZ = z + dz;
                  if (isSpreading(chunk.getBlockState(sourceX, sourceY, sourceZ))
                     && !smothers(chunk.getBlockState(sourceX, sourceY + 1, sourceZ))
                     && chunk.getLight(sourceX, sourceY + 1, sourceZ) >= 9) {
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }
}
