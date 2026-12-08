package dev.skiddy.util.world;

public class ChunkKey {
   public int x;
   public int z;

   public ChunkKey(int x, int z) {
      this.x = x;
      this.z = z;
   }

   @Override
   public boolean equals(Object other) {
      if (this == other) {
         return true;
      } else {
         return !(other instanceof ChunkKey pair) ? false : this.x == pair.x && this.z == pair.z;
      }
   }

   @Override
   public int hashCode() {
      return this.x * 31 + this.z;
   }
}
