package dev.skiddy.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.skiddy.SkiddyClient;
import dev.skiddy.animation.Animations;
import dev.skiddy.event.EventBus;
import dev.skiddy.event.HudRenderEvent;
import dev.skiddy.event.Render3DEvent;
import dev.skiddy.gui.ClickGuiScreen;
import dev.skiddy.gui.CustomGuiRenderer;
import dev.skiddy.gui.GuiScale;
import dev.skiddy.hud.HudEditor;
import dev.skiddy.hud.HudEditorRegistry;
import dev.skiddy.hud.HudSettingsPanel;
import dev.skiddy.hud.element.ItemCountLabels;
import dev.skiddy.module.impl.AspectRatio;
import dev.skiddy.module.impl.Freecam;
import dev.skiddy.module.impl.NameProtect;
import dev.skiddy.render.BlurRenderer;
import dev.skiddy.render.RenderPipelines;
import dev.skiddy.render.Renderer3D;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.client.render.fog.FogRenderer.FogType;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
   @Shadow
   @Final
   GuiRenderState guiState;
   @Shadow
   @Final
   private Camera camera;
   @Shadow
   @Final
   private MinecraftClient client;
   @Shadow
   @Final
   private GuiRenderer guiRenderer;
   @Shadow
   @Final
   private FogRenderer fogRenderer;
   @Unique
   private Renderer3D renderer;

   @Shadow
   protected abstract void bobView(MatrixStack var1, float var2);

   @Shadow
   protected abstract void tiltViewWhenHurt(MatrixStack var1, float var2);

   @Inject(
      method = "renderWorld",
      at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V", args = "ldc=hand"),
      locals = LocalCapture.CAPTURE_FAILEXCEPTION
   )
   private void onRenderWorld(
      RenderTickCounter tickCounter,
      CallbackInfo ci,
      @Local(ordinal = 0) Matrix4f projection,
      @Local(ordinal = 1) Matrix4f view,
      @Local(ordinal = 0) float tickProgress,
      @Local MatrixStack matrices
   ) {
      if (SkiddyClient.minecraftClient != null && SkiddyClient.minecraftClient.world != null && SkiddyClient.minecraftClient.player != null) {
         if (this.renderer == null) {
            this.renderer = new Renderer3D(RenderPipelines.WORLD_COLORED_LINES, RenderPipelines.WORLD_COLORED);
         }

         RenderSystem.getModelViewStack().pushMatrix().mul(view);
         SkiddyClient.matrixStack.push();
         this.tiltViewWhenHurt(SkiddyClient.matrixStack, this.camera.getLastTickProgress());
         if (SkiddyClient.minecraftClient.options.getBobView().getValue()) {
            this.bobView(SkiddyClient.matrixStack, this.camera.getLastTickProgress());
         }

         Matrix4f bobInverse = new Matrix4f(SkiddyClient.matrixStack.peek().getPositionMatrix()).invert();
         RenderSystem.getModelViewStack().mul(bobInverse);
         SkiddyClient.matrixStack.pop();
         Renderer3D.updateMatrices(projection, new Matrix4f(view));
         this.renderer.begin();
         EventBus.post(
            new Render3DEvent(
               matrices, this.renderer, tickProgress, this.camera.getCameraPos().x, this.camera.getCameraPos().y, this.camera.getCameraPos().z
            )
         );
         this.renderer.render(matrices);
         RenderSystem.getModelViewStack().popMatrix();
      }
   }

   @Inject(method = "getBasicProjectionMatrix", at = @At("RETURN"))
   private void onGetBasicProjectionMatrix(float fovDegrees, CallbackInfoReturnable<Matrix4f> cir) {
      AspectRatio aspectRatio = AspectRatio.getAspectRatio();
      if (aspectRatio != null && aspectRatio.isEnabled()) {
         float scaleX = aspectRatio.scaleX();
         float scaleY = aspectRatio.scaleY();
         if (scaleX != 1.0F || scaleY != 1.0F) {
            cir.getReturnValue().scale(scaleX, scaleY, 1.0F);
         }
      }
   }

   @ModifyArgs(
      method = "renderWorld",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/ProjectionMatrix3;set(IIF)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;")
   )
   private void modifyProjection(Args args) {
      AspectRatio aspectRatio = AspectRatio.getAspectRatio();
      if (aspectRatio != null && aspectRatio.stretchesHand()) {
         float scaleX = aspectRatio.scaleX();
         float scaleY = aspectRatio.scaleY();
         int width = args.<Integer>get(0);
         float fov = args.<Float>get(2);
         args.set(0, Math.max(1, Math.round(width * scaleY / scaleX)));
         args.set(2, AspectRatio.adjustFov(fov, scaleY));
      }
   }

   @Inject(method = "shouldRenderBlockOutline", at = @At("HEAD"), cancellable = true)
   private void onShouldRenderBlockOutline(CallbackInfoReturnable<Boolean> cir) {
      if (Freecam.getFreecam().isEnabled()) {
         cir.setReturnValue(false);
      }
   }

   @Inject(method = "render", at = @At("HEAD"))
   private void onRenderHead(RenderTickCounter tickCounter, boolean tick, CallbackInfo ci) {
      Animations.tick();
      ItemCountLabels.reset();
      NameProtect.update();
      if (!(this.client.currentScreen instanceof ClickGuiScreen) || !this.client.isWindowFocused()) {
         GuiScale.unlockScale();
      }

      if (!HudEditor.isActive() || this.client.options.hudHidden) {
         HudSettingsPanel.close();
      }
   }

   @Inject(
      method = "render",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;render(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V", shift = Shift.AFTER)
   )
   private void onRenderGui(RenderTickCounter tickCounter, boolean tick, CallbackInfo ci) {
      if (SkiddyClient.skiddyClient != null) {
         int mouseX = (int)this.client.mouse.getScaledX(this.client.getWindow());
         int mouseY = (int)this.client.mouse.getScaledY(this.client.getWindow());
         this.renderTooltipOverlay(mouseX, mouseY);
         if (HudSettingsPanel.isOpen()) {
            this.guiState.clear();
            DrawContext context = new DrawContext(this.client, this.guiState, mouseX, mouseY);
            HudSettingsPanel.render(context);
            this.flushGui();
         } else if (this.client.currentScreen instanceof CustomGuiRenderer screen) {
            if (CustomGuiRenderer.shouldBlur(this.client)) {
               this.guiState.clear();
               DrawContext hudContext = new DrawContext(this.client, this.guiState, mouseX, mouseY);
               HudEditorRegistry.clearVisible();
               EventBus.post(new HudRenderEvent(hudContext, tickCounter.getTickProgress(true)));
               HudEditor.render(hudContext);
               this.flushGui();
               this.renderTooltipOverlay(mouseX, mouseY);
            }

            if (!(screen instanceof ClickGuiScreen) || !BlurRenderer.hasResult()) {
               BlurRenderer.prepare(screen.wantsBlur());
            }

            this.guiState.clear();
            DrawContext context = new DrawContext(this.client, this.guiState, mouseX, mouseY);
            screen.renderGui(context, mouseX, mouseY, tickCounter.getDynamicDeltaTicks());
            this.flushGui();
            if (screen.hasOverlay()) {
               this.guiState.clear();
               DrawContext overlayContext = new DrawContext(this.client, this.guiState, mouseX, mouseY);
               screen.renderOverlay(overlayContext, mouseX, mouseY);
               this.flushGui();
            }
         }
      }
   }

   @Unique
   private void renderTooltipOverlay(int mouseX, int mouseY) {
      if (ItemCountLabels.hasPending()) {
         this.guiState.clear();
      }
   }

   @Unique
   private void flushGui() {
      RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(this.client.getFramebuffer().getDepthAttachment(), 1.0);
      this.guiRenderer.render(this.fogRenderer.getFogBuffer(FogType.NONE));
      this.guiRenderer.incrementFrame();
   }
}
