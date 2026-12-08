package dev.skiddy.mixin;

import com.mojang.authlib.GameProfile;
import dev.skiddy.event.EventBus;
import dev.skiddy.event.PlayerTickEvent;
import dev.skiddy.event.SendMovementPacketsEvent;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerEntity.class)
public class ClientPlayerEntityMixin extends AbstractClientPlayerEntity {
   public ClientPlayerEntityMixin(ClientWorld clientWorld, GameProfile gameProfile) {
      super(clientWorld, gameProfile);
   }

   @Inject(method = "sendMovementPackets", at = @At("HEAD"))
   private void onSendMovementPackets(CallbackInfo ci) {
      EventBus.post(new SendMovementPacketsEvent());
   }

   @Inject(method = "tick", at = @At("HEAD"))
   private void onTick(CallbackInfo ci) {
      EventBus.post(new PlayerTickEvent());
   }
}
