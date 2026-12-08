package dev.skiddy.module.impl;

import dev.skiddy.event.KeyInputEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.KeybindSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.InventoryUtils;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;

public class KeyWindCharge extends Module {
   private KeybindSetting activateKey;
   private NumberSetting useDelay;
   private BooleanSetting switchBack;
   private NumberSetting switchDelay;
   private BooleanSetting silentSwitch;
   private boolean triggered = false;
   private boolean used = false;
   private int useDelayCounter = 0;
   private int switchDelayCounter = 0;
   private int startupCooldown = 0;
   private int previousSlot = -1;
   private ItemStack previousStack = null;

   @Override
   public void init() {
      this.setModuleInfo(97, -1, ModuleCategory.MISC);
      this.activateKey = new KeybindSetting(22, -1, false);
      this.useDelay = new NumberSetting(107, 0.0, 20.0, 0.0, 1.0);
      this.switchBack = new BooleanSetting(91, true);
      this.switchDelay = new NumberSetting(197, 0.0, 20.0, 0.0, 1.0);
      this.silentSwitch = new BooleanSetting(62, false);
      this.switchDelay.setVisibility(this.switchBack::isValue);
      Setting[] settings = new Setting[]{this.activateKey, this.useDelay, this.switchBack, this.switchDelay, this.silentSwitch};
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      this.reset();
      super.onEnable();
   }

   @Subscribe
   public void onKeyInput(KeyInputEvent event) {
      if (event.input.key() == this.activateKey.getKey() && event.action == 1) {
         this.triggered = true;
      }
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.currentScreen == null && this.client.player != null && this.client.interactionManager != null) {
         if (this.startupCooldown > 0) {
            this.startupCooldown--;
         } else if (this.triggered) {
            if (this.previousSlot == -1) {
               this.previousSlot = this.client.player.getInventory().getSelectedSlot();
               this.previousStack = this.client.player.getMainHandStack();
            }

            if (!InventoryUtils.selectItem(Items.WIND_CHARGE)) {
               this.reset();
            } else if (this.useDelayCounter < this.useDelay.getInt()) {
               this.useDelayCounter++;
            } else {
               if (!this.used) {
                  ActionResult result = this.client.interactionManager.interactItem(this.client.player, Hand.MAIN_HAND);
                  if (result.isAccepted() && result.isAccepted() && !this.silentSwitch.isValue()) {
                     this.client.player.swingHand(Hand.MAIN_HAND);
                  }

                  this.used = true;
                  if (!this.switchBack.isValue()) {
                     this.reset();
                  }
               }

               if (this.switchBack.isValue()) {
                  this.tick();
               }
            }
         }
      }
   }

   private void tick() {
      if (this.switchDelayCounter < this.switchDelay.getInt()) {
         this.switchDelayCounter++;
      } else {
         if (this.previousStack != null) {
            InventoryUtils.selectItem(item -> this.isPreviousItem(item));
         } else if (this.previousSlot != -1) {
            InventoryUtils.selectSlot(this.previousSlot);
         }

         this.reset();
      }
   }

   private void reset() {
      this.previousSlot = -1;
      this.previousStack = null;
      this.useDelayCounter = 0;
      this.switchDelayCounter = 0;
      this.startupCooldown = 4;
      this.triggered = false;
      this.used = false;
   }

   private boolean isPreviousItem(Item item) {
      return item == this.previousStack.getItem();
   }
}
