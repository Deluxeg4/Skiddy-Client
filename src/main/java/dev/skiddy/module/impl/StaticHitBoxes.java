package dev.skiddy.module.impl;

import dev.skiddy.SkiddyClient;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public class StaticHitBoxes extends Module {
   @Override
   public void init() {
      this.setModuleInfo(28, -1, ModuleCategory.COMBAT);
   }

   public static void onGetBaseDimensions(LivingEntity entity, CallbackInfoReturnable<EntityDimensions> callback) {
      if (entity instanceof PlayerEntity) {
         if (!((PlayerEntity)entity).isMainPlayer()) {
            StaticHitBoxes module = (StaticHitBoxes)SkiddyClient.skiddyClient.moduleManager.getModule(StaticHitBoxes.class);
            if (module.isEnabled()) {
               callback.setReturnValue(EntityDimensions.changing(0.6F, 1.8F).withEyeHeight(1.62F));
            }
         }
      }
   }
}
