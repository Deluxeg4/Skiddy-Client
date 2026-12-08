package dev.skiddy.mixin;

import dev.skiddy.event.EventBus;
import dev.skiddy.event.MouseButtonEvent;
import dev.skiddy.event.MouseScrollEvent;
import dev.skiddy.hud.HudEditor;
import dev.skiddy.hud.HudSettingsPanel;
import dev.skiddy.module.impl.FreeLook;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.MouseInput;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.Window;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public abstract class MouseMixin {
   @Shadow
   @Final
   private MinecraftClient client;

   @Shadow
   public abstract double getScaledX(Window var1);

   @Shadow
   public abstract double getScaledY(Window var1);

   @Inject(method = "onMouseButton", at = @At("HEAD"), cancellable = true)
   private void onMouseButton(long window, MouseInput input, int action, CallbackInfo ci) {
      if (input.button() != -1) {
         Click click = new Click(this.getScaledX(this.client.getWindow()), this.getScaledY(this.client.getWindow()), input);
         if (window == this.client.getWindow().getHandle() && HudEditor.onMouseButton(click.x(), click.y(), input.button(), action)) {
            ci.cancel();
         } else {
            MouseButtonEvent event = new MouseButtonEvent(click, window, action);
            EventBus.post(event);
            if (event.isCancelled()) {
               ci.cancel();
            }
         }
      }
   }

   @Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
   private void onMouseScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
      if (window == this.client.getWindow().getHandle() && HudEditor.isActive() && HudSettingsPanel.mouseScrolled(vertical)) {
         ci.cancel();
      } else {
         MouseScrollEvent event = new MouseScrollEvent(vertical);
         EventBus.post(event);
         if (event.isCancelled()) {
            ci.cancel();
         }
      }
   }

   @Redirect(method = "updateMouse", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;changeLookDirection(DD)V"))
   private void redirectChangeLookDirection(ClientPlayerEntity player, double cursorDeltaX, double cursorDeltaY) {
      FreeLook.onChangeLookDirection(player, cursorDeltaX, cursorDeltaY);
   }
}
