package dev.skiddy.module.impl;

import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.KeybindSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.InventoryUtils;
import dev.skiddy.util.KeyUtils;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;

public class KeyPearl extends Module {
   private KeybindSetting activateKey;
   private NumberSetting delay;
   private BooleanSetting switchBack;
   private NumberSetting switchDelay;
   private BooleanSetting silentSwitch;
   private boolean running;
   private boolean thrown;
   private int waited;
   private int previousSlot;
   private int backWaited;

   @Override
   public void init() {
      this.setModuleInfo(51, -1, ModuleCategory.MISC);
      this.activateKey = new KeybindSetting(118, -1, false);
      this.delay = new NumberSetting(160, 0.0, 20.0, 0.0, 1.0);
      this.switchBack = new BooleanSetting(48, true);
      this.switchDelay = new NumberSetting(107, 0.0, 20.0, 0.0, 1.0);
      this.silentSwitch = new BooleanSetting(150, false);
      this.switchDelay.setVisibility(this.switchBack::isValue);
      Setting[] settings = new Setting[]{this.activateKey, this.delay, this.switchBack, this.switchDelay, this.silentSwitch};
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      this.reset();
      super.onEnable();
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.currentScreen == null) {
         if (KeyUtils.isKeyDown(this.activateKey.getKey())) {
            this.running = true;
         }

         if (this.running) {
            if (this.previousSlot == -1) {
               this.previousSlot = this.client.player.getInventory().getSelectedSlot();
            }

            InventoryUtils.selectItem(Items.ENDER_PEARL);
            if (this.waited < this.delay.getInt()) {
               this.waited++;
            } else {
               if (!this.thrown) {
                  ActionResult result = this.client.interactionManager.interactItem(this.client.player, Hand.MAIN_HAND);
                  if (result.isAccepted() && result.isAccepted() && !this.silentSwitch.isValue()) {
                     this.client.player.swingHand(Hand.MAIN_HAND);
                  }

                  this.thrown = true;
               }

               if (this.switchBack.isValue()) {
                  this.tickSwitchBack();
               } else {
                  this.reset();
               }
            }
         }
      }
   }

   private void tickSwitchBack() {
      if (this.backWaited < this.switchDelay.getInt()) {
         this.backWaited++;
      } else {
         InventoryUtils.selectSlot(this.previousSlot);
         this.reset();
      }
   }

   private void reset() {
      this.previousSlot = -1;
      this.waited = 0;
      this.backWaited = 0;
      this.running = false;
      this.thrown = false;
   }
}
