package dev.skiddy.util.world;

import dev.skiddy.SkiddyClient;
import net.minecraft.block.BlockState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;

public class BlockStateChecks {
   private BlockStateChecks() {
   }

   public static boolean isOpen(BlockState state) {
      return state.getCollisionShape(SkiddyClient.minecraftClient.world, BlockPos.ORIGIN).isEmpty();
   }

   private static BlockState state(ChunkLightReader view, int x, int y, int z) {
      return view.getBlockState(x, y, z);
   }

   public static boolean isShaft1x1(ChunkLightReader view, int x, int y, int z) {
      if (!isOpen(state(view, x, y, z))) {
         return false;
      } else if (isOpen(state(view, x - 1, y, z))) {
         return false;
      } else if (isOpen(state(view, x + 1, y, z))) {
         return false;
      } else {
         return isOpen(state(view, x, y, z - 1)) ? false : !isOpen(state(view, x, y, z + 1));
      }
   }

   public static boolean isShaft3x1(ChunkLightReader view, int x, int y, int z) {
      if (!isOpen(state(view, x, y, z))) {
         return false;
      } else if (!isOpen(state(view, x + 1, y, z))) {
         return false;
      } else if (!isOpen(state(view, x + 2, y, z))) {
         return false;
      } else if (isOpen(state(view, x - 1, y, z))) {
         return false;
      } else if (isOpen(state(view, x + 3, y, z))) {
         return false;
      } else if (isOpen(state(view, x, y, z - 1))) {
         return false;
      } else if (isOpen(state(view, x, y, z + 1))) {
         return false;
      } else if (isOpen(state(view, x + 1, y, z - 1))) {
         return false;
      } else if (isOpen(state(view, x + 1, y, z + 1))) {
         return false;
      } else {
         return isOpen(state(view, x + 2, y, z - 1)) ? false : !isOpen(state(view, x + 2, y, z + 1));
      }
   }

   public static boolean isShaft1x3(ChunkLightReader view, int x, int y, int z) {
      if (!isOpen(state(view, x, y, z))) {
         return false;
      } else if (!isOpen(state(view, x, y, z + 1))) {
         return false;
      } else if (!isOpen(state(view, x, y, z + 2))) {
         return false;
      } else if (isOpen(state(view, x, y, z - 1))) {
         return false;
      } else if (isOpen(state(view, x, y, z + 3))) {
         return false;
      } else if (isOpen(state(view, x - 1, y, z))) {
         return false;
      } else if (isOpen(state(view, x + 1, y, z))) {
         return false;
      } else if (isOpen(state(view, x - 1, y, z + 1))) {
         return false;
      } else if (isOpen(state(view, x + 1, y, z + 1))) {
         return false;
      } else {
         return isOpen(state(view, x - 1, y, z + 2)) ? false : !isOpen(state(view, x + 1, y, z + 2));
      }
   }

   public static boolean hasShaft(ChunkPos chunkPos) {
      ClientWorld world = SkiddyClient.minecraftClient.world;
      if (world == null) {
         return false;
      }

      ChunkLightReader view = new ChunkLightReader(world);
      int startX = chunkPos.getStartX();
      int startZ = chunkPos.getStartZ();
      int bottomY = world.getBottomY();
      int topY = world.getBottomY() + world.getHeight();

      for (int x = startX; x < startX + 16; x++) {
         for (int z = startZ; z < startZ + 16; z++) {
            int singleDepth = 0;
            int alongXDepth = 0;
            int alongZDepth = 0;

            for (int y = bottomY; y < topY; y++) {
               if (isShaft1x1(view, x, y, z)) {
                  singleDepth++;
               } else {
                  if (isShaftBottom(view, x, y, z, singleDepth)) {
                     return true;
                  }

                  singleDepth = 0;
               }

               if (isShaft3x1(view, x, y, z)) {
                  alongXDepth++;
               } else {
                  if (isShaftBottom(view, x, y, z, alongXDepth)) {
                     return true;
                  }

                  alongXDepth = 0;
               }

               if (isShaft1x3(view, x, y, z)) {
                  alongZDepth++;
               } else {
                  if (isShaftBottom(view, x, y, z, alongZDepth)) {
                     return true;
                  }

                  alongZDepth = 0;
               }
            }
         }
      }

      return false;
   }

   private static boolean isShaftBottom(ChunkLightReader view, int x, int y, int z, int depth) {
      if (depth < 2) {
         return false;
      } else {
         return !isOpen(state(view, x, y, z)) ? false : !isOpen(state(view, x, y - depth - 1, z));
      }
   }
}
