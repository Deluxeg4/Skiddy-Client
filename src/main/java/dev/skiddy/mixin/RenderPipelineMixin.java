package dev.skiddy.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.skiddy.render.LineSmoothRenderPipeline;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(RenderPipeline.class)
public abstract class RenderPipelineMixin implements LineSmoothRenderPipeline {
   @Unique
   private boolean lineSmooth;

   @Override
   public void setLineSmooth(boolean lineSmooth) {
      this.lineSmooth = lineSmooth;
   }

   @Override
   public boolean isLineSmooth() {
      return this.lineSmooth;
   }
}
