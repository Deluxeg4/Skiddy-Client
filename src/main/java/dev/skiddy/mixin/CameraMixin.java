package dev.skiddy.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.skiddy.module.impl.FreeLook;
import dev.skiddy.module.impl.Freecam;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(Camera.class)
public class CameraMixin {
   @Shadow
   private boolean thirdPerson;
   @Unique
   private float tickDelta;

   @Inject(method = "update", at = @At("HEAD"))
   private void onUpdateHead(World area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickDelta, CallbackInfo ci) {
      this.tickDelta = tickDelta;
   }

   @ModifyArgs(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;setPos(DDD)V"))
   private void onSetPos(Args args) {
      Freecam.modifyCameraPos(args, this.tickDelta);
   }

   @ModifyArgs(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;setRotation(FF)V"))
   private void onSetRotation(Args args) {
      FreeLook.modifyRotation(args);
      Freecam.modifyCameraRotation(args, this.tickDelta);
   }

   @ModifyArgs(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;setPos(DDD)V"))
   private void onSetPos(Args args, @Local(argsOnly = true) float tickDelta) {
      Freecam.modifyCameraPos(args, tickDelta);
   }

   @Inject(method = "update", at = @At("TAIL"))
   private void onUpdateTail(World area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickDelta, CallbackInfo ci) {
      Freecam freecam = Freecam.getFreecam();
      if (freecam.isEnabled()) {
         this.thirdPerson = true;
      }
   }

   @Inject(method = "clipToSpace", at = @At("HEAD"), cancellable = true)
   private void onClipToSpace(float desiredCameraDistance, CallbackInfoReturnable<Float> cir) {
      if (!Freecam.onClipToSpace(cir)) {
         FreeLook.onClipToSpace(desiredCameraDistance, cir);
      }
   }
}
