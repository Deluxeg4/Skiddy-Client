package dev.skiddy.event;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public class BlockAttackEvent extends CancellableEvent {
   public BlockPos position;
   public Direction direction;

   public BlockAttackEvent(BlockPos blockPos, Direction direction) {
      this.position = blockPos;
      this.direction = direction;
   }
}
