package dev.skiddy.module.impl;

import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.NumberRangeSetting;
import dev.skiddy.setting.Setting;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

public class PotionRefill extends Module {
   private BooleanSetting healthPotOnly;
   private NumberRangeSetting delay;
   private long lastMove;

   @Override
   public void init() {
      this.setModuleInfo(62, -1, ModuleCategory.COMBAT);
      this.healthPotOnly = new BooleanSetting(41, true);
      this.delay = new NumberRangeSetting(138, 0.0, 500.0, 1.0, 45.0, 50.0);
      Setting[] settings = new Setting[]{this.healthPotOnly, this.delay};
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      this.lastMove = 0L;
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.lastMove = 0L;
      super.onDisable();
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.player != null && this.client.interactionManager != null && this.client.currentScreen instanceof InventoryScreen inventoryScreen) {
         long now = System.nanoTime();
         if (now >= this.lastMove) {
            int emptySlot = this.findEmptyHotbarSlot();
            int potionSlot = this.findPotionSlot();
            if (emptySlot != -1 && potionSlot != -1) {
               this.client
                  .interactionManager
                  .clickSlot(inventoryScreen.getScreenHandler().syncId, potionSlot, emptySlot, SlotActionType.SWAP, this.client.player);
               long delayNanos = Math.round(this.delay.random() * 1000000.0);
               this.lastMove = now + Math.max(0L, delayNanos);
            }
         }
      } else {
         this.lastMove = 0L;
      }
   }

   private int findEmptyHotbarSlot() {
      for (int slot = 0; slot < 9; slot++) {
         if (this.client.player.getInventory().getStack(slot).isEmpty()) {
            return slot;
         }
      }

      return -1;
   }

   private int findPotionSlot() {
      for (int slot = 9; slot < 36; slot++) {
         ItemStack stack = this.client.player.getInventory().getStack(slot);
         if (stack.isOf(Items.SPLASH_POTION) && (!this.healthPotOnly.isValue() || AutoPot.isHealingPotion(stack))) {
            return slot;
         }
      }

      return -1;
   }
}
