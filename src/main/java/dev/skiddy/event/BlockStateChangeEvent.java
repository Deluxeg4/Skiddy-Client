package dev.skiddy.event;

import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;

public class BlockStateChangeEvent extends CancellableEvent {
   public BlockPos position;
   public BlockState oldState;
   public BlockState newState;

   public BlockStateChangeEvent(BlockPos position, BlockState oldState, BlockState newState) {
      this.position = position;
      this.oldState = oldState;
      this.newState = newState;
   }
}
