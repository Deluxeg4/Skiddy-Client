package dev.skiddy.module.impl;

import dev.skiddy.event.ItemUseEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.util.InventoryUtils;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class ElytraGlide extends Module {
   private boolean fireworkRequested;
   private boolean airborne;
   private boolean jumpForced;

   @Override
   public void init() {
      this.setModuleInfo(93, -1, ModuleCategory.MISC);
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.currentScreen == null) {
         if (this.jumpForced) {
            this.jumpForced = false;
            KeyBinding.setKeyPressed(this.client.options.jumpKey.getDefaultKey(), false);
         } else if (this.fireworkRequested) {
            if (this.airborne) {
               int previousSlot = this.client.player.getInventory().getSelectedSlot();
               if (this.client.player.getMainHandStack().isOf(Items.FIREWORK_ROCKET) || InventoryUtils.selectItem(Items.FIREWORK_ROCKET)) {
                  this.client.interactionManager.interactItem(this.client.player, this.client.player.getActiveHand());
                  this.client.player.getInventory().setSelectedSlot(previousSlot);
                  this.airborne = false;
                  this.fireworkRequested = false;
               }
            } else {
               boolean onGround = this.client.player.isOnGround();
               KeyBinding.setKeyPressed(this.client.options.jumpKey.getDefaultKey(), true);
               this.jumpForced = true;
               if (!onGround) {
                  this.airborne = true;
               }
            }
         }
      }
   }

   @Subscribe
   public void onItemUse(ItemUseEvent event) {
      ItemStack mainHand = this.client.player.getMainHandStack();
      if (mainHand.getItem().equals(Items.FIREWORK_ROCKET)) {
         if (this.client.player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA)) {
            if (!this.client.player.isGliding()) {
               this.fireworkRequested = true;
            }
         }
      }
   }
}
