package dev.skiddy.module.impl;

import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.ActivationMode;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.InventoryUtils;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.Potions;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;

public class AutoPot extends Module {
   private EnumSetting<ActivationMode> mode;
   private NumberSetting health;
   private NumberSetting pitch;
   private int throwCooldown;

   @Override
   public void init() {
      this.setModuleInfo(9, -1, ModuleCategory.COMBAT);
      this.mode = new EnumSetting<>(41, ActivationMode.AUTO, ActivationMode.class);
      this.health = new NumberSetting(138, 1.0, 20.0, 10.0, 0.5);
      this.pitch = new NumberSetting(235, -90.0, 90.0, 70.0, 1.0);
      Setting[] settings = new Setting[]{this.mode, this.health, this.pitch};
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      this.throwCooldown = 0;
      super.onEnable();
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.player != null && this.client.interactionManager != null && this.client.currentScreen == null) {
         if (this.client.player.isAlive() && !this.client.player.isSpectator() && !this.client.player.isUsingItem()) {
            if (!(this.client.player.getHealth() > this.health.getFloat())) {
               if (this.throwCooldown > 0) {
                  this.throwCooldown--;
               } else {
                  int previousSlot = this.client.player.getInventory().getSelectedSlot();
                  int potionSlot = previousSlot;
                  if (this.mode.is(ActivationMode.AUTO)) {
                     potionSlot = this.findHealingPotion();
                     if (potionSlot == -1) {
                        return;
                     }

                     if (potionSlot != previousSlot) {
                        InventoryUtils.selectSlot(potionSlot);
                     }
                  } else if (!isHealingPotion(this.client.player.getMainHandStack())) {
                     return;
                  }

                  float pitch = this.client.player.getPitch();
                  this.client.player.setPitch(this.pitch.getFloat());
                  ActionResult result = this.client.interactionManager.interactItem(this.client.player, Hand.MAIN_HAND);
                  this.client.player.setPitch(pitch);
                  if (potionSlot != previousSlot) {
                     InventoryUtils.selectSlot(previousSlot);
                  }

                  if (result.isAccepted()) {
                     this.client.player.swingHand(Hand.MAIN_HAND);
                     this.throwCooldown = 4;
                  }
               }
            }
         }
      }
   }

   private int findHealingPotion() {
      int slotCount = (int)this.getDataValue(0L);

      for (int slot = 0; slot < slotCount; slot++) {
         if (isHealingPotion(this.client.player.getInventory().getStack(slot))) {
            return slot;
         }
      }

      return -1;
   }

   public static boolean isHealingPotion(ItemStack stack) {
      if (!stack.isOf(Items.SPLASH_POTION)) {
         return false;
      }

      PotionContentsComponent contents = stack.get(DataComponentTypes.POTION_CONTENTS);
      return contents == null ? false : contents.matches(Potions.HEALING) || contents.matches(Potions.STRONG_HEALING);
   }
}
