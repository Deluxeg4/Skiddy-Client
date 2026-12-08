package dev.skiddy.module.impl;

import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerEntity;

public class AutoJumpReset extends Module {
   @Override
   public void init() {
      this.setModuleInfo(201, -1, ModuleCategory.COMBAT);
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      int hurtTimeLimit = (int)this.getDataValue(0L);
      if (!(this.client.currentScreen instanceof HandledScreen)) {
         if (!this.client.player.isBlocking()) {
            if (!this.client.player.isUsingItem()) {
               if (!this.client.player.isTouchingWater()) {
                  if (this.client.player.getAttacker() instanceof PlayerEntity) {
                     if (this.client.player.getAttacker().isOnGround()) {
                        if (this.client.player.getAttacker().hurtTime > 0) {
                           if (this.client.player.getAttacker().hurtTime < hurtTimeLimit) {
                              if (this.client.player.getAttacker().hurtTime == this.client.player.getAttacker().maxHurtTime - 1) {
                                 if (!this.client.player.getAttacker().isOnFire()) {
                                    this.client.player.jump();
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
