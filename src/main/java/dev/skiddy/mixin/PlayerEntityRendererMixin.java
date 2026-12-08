package dev.skiddy.mixin;

import dev.skiddy.SkiddyClient;
import dev.skiddy.module.impl.NameProtect;
import dev.skiddy.module.impl.SkinProtect;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.entity.PlayerLikeEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerEntityRendererMixin {
   @Inject(method = "updateRenderState(Lnet/minecraft/entity/PlayerLikeEntity;Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;F)V", at = @At("TAIL"))
   private void onUpdateRenderState(PlayerLikeEntity player, PlayerEntityRenderState state, float tickDelta, CallbackInfo ci) {
      if (SkiddyClient.minecraftClient.player != null) {
         boolean self = player.getId() == SkiddyClient.minecraftClient.player.getId();
         NameProtect.hideName(state, self);
         SkinProtect.replaceRenderedSkin(state, self);
      }
   }
}
