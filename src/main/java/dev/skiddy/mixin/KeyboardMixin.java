package dev.skiddy.mixin;

import dev.skiddy.event.EventBus;
import dev.skiddy.event.KeyInputEvent;
import dev.skiddy.hud.HudEditor;
import dev.skiddy.hud.HudSettingsPanel;
import net.minecraft.client.Keyboard;
import net.minecraft.client.input.KeyInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
public class KeyboardMixin {
   @Inject(method = "onKey", at = @At("HEAD"), cancellable = true)
   private void onKey(long window, int action, KeyInput input, CallbackInfo ci) {
      if (input.key() != -1) {
         if (HudEditor.isActive() && HudSettingsPanel.isOpen() && input.key() == 256 && action == 1) {
            HudSettingsPanel.close();
            ci.cancel();
         } else {
            KeyInputEvent event = new KeyInputEvent(input, window, action);
            EventBus.post(event);
            if (event.isCancelled()) {
               ci.cancel();
            }
         }
      }
   }
}
