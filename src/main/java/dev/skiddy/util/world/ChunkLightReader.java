package dev.skiddy.util.world;

import dev.skiddy.mixin.ChunkLightProviderAccessor;
import dev.skiddy.mixin.ChunkToNibbleArrayMapAccessor;
import dev.skiddy.mixin.LightStorageAccessor;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkNibbleArray;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.ChunkToNibbleArrayMap;
import net.minecraft.world.chunk.light.ChunkLightProvider;
import net.minecraft.world.chunk.light.ChunkLightingView;
import net.minecraft.world.chunk.light.LightStorage;

public class ChunkLightReader {
   private final World world;
   private Chunk chunk;

   public ChunkLightReader(World world) {
      this.world = world;
   }

   public BlockState getBlockState(int x, int y, int z) {
      if (this.world.isOutOfHeightLimit(y)) {
         return Blocks.VOID_AIR.getDefaultState();
      }

      int chunkX = x >> 4;
      int chunkZ = z >> 4;
      Chunk chunk;
      if (this.chunk != null && this.chunk.getPos().x == chunkX && this.chunk.getPos().z == chunkZ) {
         chunk = this.chunk;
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

      this.chunk = chunk;
      return section.getBlockState(x & 15, y & 15, z & 15);
   }

   public BlockState getBlockState(BlockPos pos) {
      return this.getBlockState(pos.getX(), pos.getY(), pos.getZ());
   }

   public int getLight(int x, int y, int z) {
      int light = Math.max(this.storedLight(LightType.BLOCK, x, y, z), this.storedLight(LightType.SKY, x, y, z));
      if (light >= 15) {
         return light;
      } else if (!this.world.getDimension().hasSkyLight()) {
         return light;
      } else {
         return this.seesSky(x, y, z) ? 15 : light;
      }
   }

   private int storedLight(LightType lightType, int x, int y, int z) {
      ChunkLightingView view = this.world.getLightingProvider().get(lightType);
      if (!(view instanceof ChunkLightProvider)) {
         return 0;
      } else {
         LightStorage<?> storage = ((ChunkLightProviderAccessor)((ChunkLightProvider)view)).getLightStorage();
         ChunkToNibbleArrayMap<?> nibbleMap = ((LightStorageAccessor)storage).getStorage();
         long sectionPos = ChunkSectionPos.asLong(x >> 4, y >> 4, z >> 4);
         ChunkNibbleArray nibbles = ((ChunkToNibbleArrayMapAccessor)nibbleMap).getArrays().get(sectionPos);
         if (nibbles == null) {
            return 0;
         } else {
            return nibbles.isArrayUninitialized() ? 0 : nibbles.get(x & 15, y & 15, z & 15);
         }
      }
   }

   public boolean seesSky(int x, int y, int z) {
      int topY = this.world.getTopYInclusive();

      for (int checkY = y + 1; checkY <= topY; checkY++) {
         if (this.isSectionEmpty(x, checkY, z)) {
            checkY |= 15;
         } else if (this.getBlockState(x, checkY, z).getOpacity() != 0) {
            return false;
         }
      }

      return true;
   }

   public boolean isSectionEmpty(int x, int y, int z) {
      if (this.world.isOutOfHeightLimit(y)) {
         return true;
      }

      int chunkX = x >> 4;
      int chunkZ = z >> 4;
      Chunk chunk;
      if (this.chunk != null && this.chunk.getPos().x == chunkX && this.chunk.getPos().z == chunkZ) {
         chunk = this.chunk;
      } else {
         chunk = this.world.getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
      }

      if (chunk == null) {
         return true;
      }

      this.chunk = chunk;
      ChunkSection section = chunk.getSectionArray()[chunk.getSectionIndex(y)];
      return section == null ? true : section.isEmpty();
   }
}
