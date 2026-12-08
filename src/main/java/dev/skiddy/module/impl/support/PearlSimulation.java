package dev.skiddy.module.impl.support;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class PearlSimulation {
   public final double[] points = new double[906];
   public int pointCount;
   public double originX;
   public double originY;
   public double originZ;
   public boolean landed;
   public boolean entityHit;
   public double landX;
   public double landY;
   public double landZ;
   public BlockPos blockPos;
   public boolean valid;
   public long frame;
   public long time;
   public World world;
   public float yaw;
   public float pitch;
   public double cachedX;
   public double cachedY;
   public double cachedZ;
   public double cachedVelocityX;
   public double cachedVelocityY;
   public double cachedVelocityZ;
   public boolean cachedOnGround;
   public boolean cachedDetectEntities;
}
