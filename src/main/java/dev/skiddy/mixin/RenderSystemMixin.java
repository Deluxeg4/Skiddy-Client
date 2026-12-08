package dev.skiddy.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.skiddy.render.MeshUniformBuffer;
import dev.skiddy.render.blur.BlurSampleUniformBuffer;
import dev.skiddy.render.blur.BlurUniformBuffer;
import dev.skiddy.render.glass.GlassBatchRenderer;
import dev.skiddy.render.glass.GlassUniformBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderSystem.class)
public abstract class RenderSystemMixin {
   @Inject(method = "flipFrame", at = @At("TAIL"))
   private static void onFlipFrame(CallbackInfo ci) {
      MeshUniformBuffer.clear();
      BlurUniformBuffer.clear();
      BlurSampleUniformBuffer.clear();
      GlassUniformBuffer.clear();
      GlassBatchRenderer.resetUniforms();
   }
}
