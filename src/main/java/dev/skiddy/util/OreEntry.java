package dev.skiddy.util;

import dev.skiddy.render.color.Color;
import net.minecraft.block.Block;

public record OreEntry(String name, Color color, Block block) {
   @Override
   public String toString() {
      return this.name;
   }

   @Override
   public boolean equals(Object other) {
      return !(other instanceof OreEntry) ? false : ((OreEntry)other).name.equals(this.name);
   }

   @Override
   public int hashCode() {
      return this.name.hashCode();
   }

   public String getName() {
      return this.name;
   }
}
