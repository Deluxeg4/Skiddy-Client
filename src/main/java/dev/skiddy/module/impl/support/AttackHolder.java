package dev.skiddy.module.impl.support;

import dev.skiddy.SkiddyClient;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.mixin.KeyBindingAccessor;
import dev.skiddy.mixin.MinecraftClientAccessor;
import dev.skiddy.module.impl.AutoEat;

public class AttackHolder {
   public static AttackHolder instance;
   private boolean active = false;
   private AutoEat autoEat;
   private boolean screenOpen = false;
   private int resumeDelay = 0;
   private int heldTicks = 0;

   public AttackHolder() {
      instance = this;
   }

   public void start() {
      this.active = true;
      this.screenOpen = false;
      this.resumeDelay = 0;
      this.heldTicks = 0;
      this.pressAttack();
      if (SkiddyClient.minecraftClient.options != null) {
         SkiddyClient.minecraftClient.options.attackKey.setPressed(true);
      }
   }

   public void stop() {
      this.active = false;
      this.screenOpen = false;
      this.resumeDelay = 0;
      this.heldTicks = 0;
      if (SkiddyClient.minecraftClient.options != null) {
         SkiddyClient.minecraftClient.options.attackKey.setPressed(false);
      }

      if (SkiddyClient.minecraftClient.interactionManager != null) {
         SkiddyClient.minecraftClient.interactionManager.cancelBlockBreaking();
      }
   }

   public boolean isPaused() {
      return this.screenOpen || this.resumeDelay > 0;
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.active && SkiddyClient.minecraftClient.options != null) {
         if (this.autoEat == null) {
            this.autoEat = (AutoEat)SkiddyClient.skiddyClient.moduleManager.getModule(AutoEat.class);
         }

         if (this.autoEat.isEnabled() && this.autoEat.isEating()) {
            SkiddyClient.minecraftClient.options.attackKey.setPressed(false);
         } else {
            boolean screenOpen = SkiddyClient.minecraftClient.currentScreen != null;
            if (screenOpen) {
               this.screenOpen = true;
               SkiddyClient.minecraftClient.options.attackKey.setPressed(false);
               if (SkiddyClient.minecraftClient.interactionManager != null) {
                  SkiddyClient.minecraftClient.interactionManager.cancelBlockBreaking();
               }

               this.heldTicks = 0;
            } else if (this.screenOpen) {
               this.screenOpen = false;
               this.resumeDelay = 5;
               SkiddyClient.minecraftClient.options.attackKey.setPressed(false);
            } else if (this.resumeDelay > 0) {
               this.resumeDelay--;
               SkiddyClient.minecraftClient.options.attackKey.setPressed(false);
               if (this.resumeDelay == 0) {
                  this.resume();
               }
            } else {
               SkiddyClient.minecraftClient.options.attackKey.setPressed(true);
               this.heldTicks++;
               if (this.heldTicks >= 40) {
                  this.heldTicks = 0;
                  ((MinecraftClientAccessor)SkiddyClient.minecraftClient).setAttackCooldown(0);
                  this.pressAttack();
               }
            }
         }
      }
   }

   private void resume() {
      if (SkiddyClient.minecraftClient.interactionManager != null) {
         SkiddyClient.minecraftClient.interactionManager.cancelBlockBreaking();
      }

      ((MinecraftClientAccessor)SkiddyClient.minecraftClient).setAttackCooldown(0);
      this.pressAttack();
      if (SkiddyClient.minecraftClient.options != null) {
         SkiddyClient.minecraftClient.options.attackKey.setPressed(true);
      }
   }

   private void pressAttack() {
      KeyBindingAccessor attackKey = (KeyBindingAccessor)SkiddyClient.minecraftClient.options.attackKey;
      attackKey.setTimesPressed(attackKey.getTimesPressed() + 1);
   }
}
