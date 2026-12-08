package dev.skiddy.event;

import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public class EntityHitboxEvent implements Event {
   public Entity entity;
   public CallbackInfoReturnable<Float> callback;

   public EntityHitboxEvent(Entity entity, CallbackInfoReturnable<Float> callback) {
      this.entity = entity;
      this.callback = callback;
   }
}
