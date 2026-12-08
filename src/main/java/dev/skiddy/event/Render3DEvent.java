package dev.skiddy.event;

import dev.skiddy.render.Renderer3D;
import net.minecraft.client.util.math.MatrixStack;

public class Render3DEvent implements Event {
   public MatrixStack matrices;
   public Renderer3D renderer;
   public float tickDelta;
   public double offsetX;
   public double offsetY;
   public double offsetZ;

   public Render3DEvent(MatrixStack matrixStack, Renderer3D renderer3D, float tickDelta, double offsetX, double offsetY, double offsetZ) {
      this.matrices = matrixStack;
      this.renderer = renderer3D;
      this.tickDelta = tickDelta;
      this.offsetX = offsetX;
      this.offsetY = offsetY;
      this.offsetZ = offsetZ;
   }
}
