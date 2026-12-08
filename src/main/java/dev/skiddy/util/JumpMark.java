package dev.skiddy.util;

import net.minecraft.util.math.Vec3d;

public record JumpMark(Vec3d position, double verticalVelocity, long time) {
   public Vec3d getPosition() {
      return this.position;
   }

   public double getVerticalVelocity() {
      return this.verticalVelocity;
   }

   public long getTime() {
      return this.time;
   }
}
