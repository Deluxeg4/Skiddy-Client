package dev.skiddy.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderPass;
import dev.skiddy.render.GlobalScissorState;
import dev.skiddy.render.LineSmoothRenderPipeline;
import net.minecraft.client.gl.GlBackend;
import net.minecraft.client.gl.GlCommandEncoder;
import org.lwjgl.opengl.GL11C;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GlCommandEncoder.class)
public abstract class GlCommandEncoderMixin {
   @Shadow
   @Final
   private GlBackend backend;

   @Inject(
      method = "createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalInt;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalDouble;)Lcom/mojang/blaze3d/systems/RenderPass;",
      at = @At("RETURN")
   )
   private void onCreateRenderPass(CallbackInfoReturnable<RenderPass> cir) {
      ((GlobalScissorState)this.backend).applyGlobalScissor(cir.getReturnValue());
   }

   @Inject(method = "setPipelineAndApplyState", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/opengl/GlStateManager;_polygonMode(II)V"))
   private void onSetPipelineAndApplyState(RenderPipeline pipeline, CallbackInfo ci) {
      if (((LineSmoothRenderPipeline)pipeline).isLineSmooth()) {
         GL11C.glEnable(2848);
         GL11C.glLineWidth(1.0F);
      } else {
         GL11C.glDisable(2848);
      }
   }
}
