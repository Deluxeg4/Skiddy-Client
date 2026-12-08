package dev.skiddy.mixin;

import dev.skiddy.module.impl.SkinProtect;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
   @ModifyVariable(method = "renderArm", at = @At("STORE"), ordinal = 0)
   private Identifier modifyArmTexture(Identifier texture) {
      return SkinProtect.skinTexture(texture);
   }

   @ModifyVariable(method = "renderArmHoldingItem", at = @At("STORE"), ordinal = 0)
   private Identifier modifyArmHoldingItemTexture(Identifier texture) {
      return SkinProtect.skinTexture(texture);
   }
}
