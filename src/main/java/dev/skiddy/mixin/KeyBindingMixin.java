package dev.skiddy.mixin;

import dev.skiddy.SkiddyClient;
import dev.skiddy.util.KeyBindingAccess;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.InputUtil.Key;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(KeyBinding.class)
public abstract class KeyBindingMixin implements KeyBindingAccess {
   @Shadow
   private Key boundKey;

   @Override
   public boolean isPhysicallyPressed() {
      Window window = SkiddyClient.minecraftClient.getWindow();
      int code = this.boundKey.getCode();
      return InputUtil.isKeyPressed(window, code);
   }

   @Override
   public void syncPressedState() {
      this.setPressed(this.isPhysicallyPressed());
   }

   @Shadow
   public abstract void setPressed(boolean var1);
}
