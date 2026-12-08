package dev.skiddy.util.world;

import net.minecraft.util.math.Direction;

public class DirectionMask {
   public static final byte UP = 2;
   public static final byte DOWN = 4;
   public static final byte NORTH = 8;
   public static final byte SOUTH = 16;
   public static final byte WEST = 32;
   public static final byte EAST = 64;

   private DirectionMask() {
   }

   public static byte bit(Direction direction) {
      return switch (direction) {
         case UP -> 2;
         case DOWN -> 4;
         case NORTH -> 8;
         case SOUTH -> 16;
         case WEST -> 32;
         case EAST -> 64;
      };
   }

   public static boolean hasAll(int value, int mask) {
      return (~value & mask) == 0;
   }

   public static boolean isMissingAny(int value, int mask) {
      return (value & mask) != mask;
   }
}
