package dev.skiddy.module.impl;

import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.KeybindSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.EnchantmentUtils;
import dev.skiddy.util.InventoryUtils;
import dev.skiddy.util.KeyUtils;
import java.util.function.Predicate;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;

public class ElytraSwap extends Module {
   private KeybindSetting activateKey;
   private NumberSetting delay;
   private BooleanSetting switchBack;
   private NumberSetting switchDelay;
   private BooleanSetting moveToSlot;
   private NumberSetting elytraSlot;
   private boolean running;
   private boolean used;
   private boolean located;
   private int waited;
   private int backWaited;
   private int keyCooldown;
   private int previousSlot;

   @Override
   public void init() {
      this.setModuleInfo(231, -1, ModuleCategory.COMBAT);
      this.activateKey = new KeybindSetting(54, 71, false);
      this.delay = new NumberSetting(34, 0.0, 20.0, 0.0, 1.0);
      this.switchBack = new BooleanSetting(107, true);
      this.switchDelay = new NumberSetting(233, 0.0, 20.0, 0.0, 1.0);
      this.moveToSlot = new BooleanSetting(68, true);
      this.elytraSlot = new NumberSetting(152, 1.0, 9.0, 9.0, 1.0);
      this.switchDelay.setVisibility(this.switchBack::isValue);
      this.elytraSlot.setVisibility(this.moveToSlot::isValue);
      Setting[] settings = new Setting[]{this.activateKey, this.delay, this.switchBack, this.switchDelay, this.moveToSlot, this.elytraSlot};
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
         if (this.client.player != null) {
            if (this.keyCooldown > 0) {
               this.keyCooldown--;
            } else {
               int keyCode = this.activateKey.getKey();
               if (KeyUtils.isKeyDown(keyCode)) {
                  this.running = true;
                  this.keyCooldown = 4;
               }
            }

            if (this.running) {
               if (this.previousSlot == -1) {
                  this.previousSlot = this.client.player.getInventory().getSelectedSlot();
               }

               if (this.waited < this.delay.getInt()) {
                  this.waited++;
               } else {
                  Predicate<Item> wanted = this.client.player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA)
                     ? item -> EnchantmentUtils.isChestArmor(item)
                     : item -> isElytra(item);
                  if (!this.located) {
                     if (!InventoryUtils.selectItem(wanted)) {
                        if (!this.moveToSlot.isValue()) {
                           this.reset();
                           return;
                        }

                        int foundSlot = -1;

                        for (int slot = 9; slot < 35; slot++) {
                           if (wanted.test(this.client.player.getInventory().getStack(slot).getItem())) {
                              foundSlot = slot;
                              break;
                           }
                        }

                        if (foundSlot == -1) {
                           this.reset();
                           return;
                        }

                        this.client
                           .interactionManager
                           .clickSlot(
                              this.client.player.currentScreenHandler.syncId, foundSlot, this.elytraSlot.getInt() - 1, SlotActionType.SWAP, this.client.player
                           );
                        this.waited = 0;
                        return;
                     }

                     this.located = true;
                  }

                  if (!this.used) {
                     this.client.interactionManager.interactItem(this.client.player, Hand.MAIN_HAND);
                     this.client.player.swingHand(Hand.MAIN_HAND);
                     this.used = true;
                  }

                  if (this.switchBack.isValue()) {
                     this.tick();
                  } else {
                     this.reset();
                  }
               }
            }
         }
      }
   }

   private void tick() {
      if (this.backWaited < this.switchDelay.getInt()) {
         this.backWaited++;
      } else {
         InventoryUtils.selectSlot(this.previousSlot);
         this.reset();
      }
   }

   private void reset() {
      this.previousSlot = -1;
      this.backWaited = 0;
      this.waited = 0;
      this.running = false;
      this.used = false;
      this.located = false;
   }

   private static boolean isElytra(Item item) {
      return item.equals(Items.ELYTRA);
   }
}
