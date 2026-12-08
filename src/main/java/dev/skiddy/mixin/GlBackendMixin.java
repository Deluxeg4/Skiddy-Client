package dev.skiddy.mixin;

import com.mojang.blaze3d.systems.RenderPass;
import dev.skiddy.render.GlobalScissorState;
import net.minecraft.client.gl.GlBackend;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(GlBackend.class)
public abstract class GlBackendMixin implements GlobalScissorState {
   @Unique
   private int x;
   @Unique
   private int y;
   @Unique
   private int width;
   @Unique
   private int height;
   @Unique
   private boolean set;

   @Override
   public void pushGlobalScissor(int x, int y, int width, int height) {
      if (this.set) {
         throw new IllegalStateException("Currently there can only be one global scissor pushed");
      }

      this.x = x;
      this.y = y;
      this.width = width;
      this.height = height;
      this.set = true;
   }

   @Override
   public void popGlobalScissor() {
      if (!this.set) {
         throw new IllegalStateException("No scissor pushed");
      }

      this.set = false;
   }

   @Deprecated
   @Override
   public void applyGlobalScissor(RenderPass renderPass) {
      if (this.set) {
         renderPass.enableScissor(this.x, this.y, this.width, this.height);
      }
   }
}
