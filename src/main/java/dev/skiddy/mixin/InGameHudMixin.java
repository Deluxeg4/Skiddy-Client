package dev.skiddy.mixin;

import dev.skiddy.SkiddyClient;
import dev.skiddy.event.EventBus;
import dev.skiddy.event.HudRenderEvent;
import dev.skiddy.gui.CustomGuiRenderer;
import dev.skiddy.hud.HudEditor;
import dev.skiddy.hud.HudEditorRegistry;
import dev.skiddy.module.impl.Crosshair;
import dev.skiddy.module.impl.HUD;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {
   @Inject(method = "render", at = @At("TAIL"))
   private void onRender(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
      if (!CustomGuiRenderer.shouldBlur(SkiddyClient.minecraftClient)) {
         HudEditorRegistry.clearVisible();
         EventBus.post(new HudRenderEvent(context, tickCounter.getTickProgress(true)));
         HudEditor.render(context);
      }
   }

   @Inject(method = "renderStatusEffectOverlay", at = @At("HEAD"), cancellable = true)
   private void onRenderStatusEffectOverlay(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
      HUD.cancelVanillaEffects(ci);
   }

   @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
   private void onRenderCrosshair(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
      Crosshair.onRenderCrosshair(ci);
   }
}
