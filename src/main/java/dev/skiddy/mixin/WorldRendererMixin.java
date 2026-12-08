package dev.skiddy.mixin;

import dev.skiddy.module.impl.BlockOutline;
import dev.skiddy.module.impl.Freecam;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.render.state.WorldRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
   @ModifyArg(
      method = "render",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/WorldRenderer;updateCamera(Lnet/minecraft/client/render/Camera;Lnet/minecraft/client/render/Frustum;Z)V"),
      index = 2
   )
   private boolean modifySpectator(boolean spectator) {
      return Freecam.isSpectator(spectator);
   }

   @Inject(method = "renderTargetBlockOutline", at = @At("HEAD"), cancellable = true)
   private void onRenderTargetBlockOutline(Immediate immediate, MatrixStack matrices, boolean translucent, WorldRenderState renderState, CallbackInfo ci) {
      BlockOutline.onDrawBlockOutline(immediate, matrices, translucent, renderState, ci);
   }
}
