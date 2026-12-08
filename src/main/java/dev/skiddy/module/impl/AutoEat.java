package dev.skiddy.module.impl;

import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.mixin.MinecraftClientAccessor;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.InventoryUtils;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;

public class AutoEat extends Module {
   private NumberSetting healthThreshold;
   private NumberSetting hungerThreshold;
   public boolean eating;
   private int foodSlot;
   private int previousSlot;
   private int eatingTicks;
   private int cooldownTicks;

   @Override
   public void init() {
      this.setModuleInfo(251, -1, ModuleCategory.MISC);
      this.healthThreshold = new NumberSetting(197, 0.0, 19.0, 17.0, 1.0);
      this.hungerThreshold = new NumberSetting(75, 0.0, 19.0, 19.0, 1.0);
      Setting[] settings = new Setting[]{this.healthThreshold, this.hungerThreshold};
      this.addSettings(settings);
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.eatingTicks = 0;
      this.cooldownTicks = 0;
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.cooldownTicks > 0) {
         this.cooldownTicks--;
      } else if (this.eating) {
         this.eatingTicks++;
         if (this.eatingTicks >= 60) {
            this.stopEating();
            this.cooldownTicks = 10;
         } else {
            if (this.isEating()) {
               if (this.client.player.getInventory().getStack(this.foodSlot).get(DataComponentTypes.FOOD) != null) {
                  int bestSlot = this.findBestFoodSlot();
                  if (bestSlot == -1) {
                     this.stopEating();
                     return;
                  }

                  this.selectFoodSlot(bestSlot);
               }

               this.continueEating();
            } else {
               this.stopEating();
            }
         }
      } else {
         if (this.isEating()) {
            this.foodSlot = this.findBestFoodSlot();
            if (this.foodSlot != -1) {
               this.startEating();
            }
         }
      }
   }

   public boolean isEating() {
      boolean lowHealth = this.client.player.getHealth() <= this.healthThreshold.getInt();
      boolean lowHunger = this.client.player.getHungerManager().getFoodLevel() <= this.hungerThreshold.getInt();
      return this.findBestFoodSlot() == -1 ? false : lowHealth || lowHunger;
   }

   private int findBestFoodSlot() {
      int bestSlot = -1;
      int bestNutrition = -1;

      for (int slot = 0; slot < 9; slot++) {
         FoodComponent food = this.client.player.getInventory().getStack(slot).getItem().getComponents().get(DataComponentTypes.FOOD);
         if (food != null) {
            int nutrition = food.nutrition();
            if (nutrition > bestNutrition) {
               bestSlot = slot;
               bestNutrition = nutrition;
            }
         }
      }

      return bestSlot;
   }

   private void startEating() {
      this.previousSlot = this.client.player.getInventory().getSelectedSlot();
      this.eatingTicks = 0;
      this.continueEating();
   }

   private void continueEating() {
      this.selectFoodSlot(this.foodSlot);
      this.setUseKey(true);
      if (!this.client.player.isUsingItem()) {
         ((MinecraftClientAccessor)this.client).invokeDoItemUse();
      }

      this.eating = true;
   }

   private void stopEating() {
      this.selectFoodSlot(this.previousSlot);
      this.setUseKey(false);
      this.eating = false;
      this.eatingTicks = 0;
   }

   private void setUseKey(boolean pressed) {
      this.client.options.useKey.setPressed(pressed);
   }

   private void selectFoodSlot(int slot) {
      InventoryUtils.selectSlot(slot);
      this.foodSlot = slot;
   }
}
