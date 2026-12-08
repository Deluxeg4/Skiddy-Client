package dev.skiddy.mixin;

import dev.skiddy.module.impl.StaticHitBoxes;
import dev.skiddy.module.impl.SwingSpeed;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
   @Inject(method = "getBaseDimensions", at = @At("HEAD"), cancellable = true)
   private void onGetBaseDimensions(EntityPose pose, CallbackInfoReturnable<EntityDimensions> cir) {
      StaticHitBoxes.onGetBaseDimensions((LivingEntity)(Object)this, cir);
   }

   @Inject(method = "getHandSwingDuration", at = @At("HEAD"), cancellable = true)
   private void onGetHandSwingDuration(CallbackInfoReturnable<Integer> cir) {
      SwingSpeed.onGetHandSwingDuration((LivingEntity)(Object)this, cir);
   }
}
