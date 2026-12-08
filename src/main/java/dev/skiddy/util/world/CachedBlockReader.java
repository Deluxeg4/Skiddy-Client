package dev.skiddy.util.world;

import dev.skiddy.SkiddyClient;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.ChunkStatus;

public class CachedBlockReader {
   private final World world = SkiddyClient.minecraftClient.world;
   private Chunk cachedChunk;

   public BlockState getBlockState(int x, int y, int z) {
      if (this.world.isOutOfHeightLimit(y)) {
         return Blocks.VOID_AIR.getDefaultState();
      }

      int chunkX = x >> 4;
      int chunkZ = z >> 4;
      Chunk chunk;
      if (this.cachedChunk != null && this.cachedChunk.getPos().x == chunkX && this.cachedChunk.getPos().z == chunkZ) {
         chunk = this.cachedChunk;
      } else {
         chunk = this.world.getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
      }

      if (chunk == null) {
         return Blocks.VOID_AIR.getDefaultState();
      }

      ChunkSection section = chunk.getSectionArray()[chunk.getSectionIndex(y)];
      if (section == null) {
         return Blocks.VOID_AIR.getDefaultState();
      }

      this.cachedChunk = chunk;
      return section.getBlockState(x & 15, y & 15, z & 15);
   }
}
