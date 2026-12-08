package dev.skiddy.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.skiddy.SkiddyClient;
import dev.skiddy.event.EntityHitboxEvent;
import dev.skiddy.event.EventBus;
import dev.skiddy.module.impl.Freecam;
import dev.skiddy.module.impl.RealHitBox;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {
   @Shadow
   private EntityDimensions dimensions;

   @Inject(method = "getTargetingMargin", at = @At("HEAD"), cancellable = true)
   private void onGetTargetingMargin(CallbackInfoReturnable<Float> cir) {
      EventBus.post(new EntityHitboxEvent((Entity)(Object)this, cir));
   }

   @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
   private void onChangeLookDirection(double cursorDeltaX, double cursorDeltaY, CallbackInfo ci) {
      Freecam.onChangeLookDirection((Entity)(Object)this, cursorDeltaX, cursorDeltaY, ci);
   }

   @Inject(method = "calculateBoundingBox", at = @At("HEAD"), cancellable = true)
   private void onCalculateBoundingBox(CallbackInfoReturnable<Box> cir) {
      if ((Object)this instanceof LivingEntity living) {
         if (!(living instanceof PlayerEntity player && player.isMainPlayer())) {
            RealHitBox module = RealHitBox.getRealHitBox();
            if (module.isEnabled()) {
               cir.setReturnValue(this.dimensions.getBoxAt(living.lastX, living.lastY, living.lastZ));
            }
         }
      }
   }

   @ModifyReturnValue(method = "getPose", at = @At("RETURN"))
   private EntityPose onGetPose(EntityPose pose) {
      if ((Object)this != SkiddyClient.minecraftClient.player) {
         return pose;
      } else {
         return pose == EntityPose.CROUCHING && !SkiddyClient.minecraftClient.player.isSneaking() ? EntityPose.STANDING : pose;
      }
   }
}
