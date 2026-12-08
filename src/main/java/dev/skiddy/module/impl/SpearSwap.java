package dev.skiddy.module.impl;

import dev.skiddy.event.AttackEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.EnchantmentUtils;
import dev.skiddy.util.InventoryUtils;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.tag.ItemTags;

public class SpearSwap extends Module {
   private BooleanSetting lunge;
   private BooleanSetting sharpness;
   private BooleanSetting onlySword;
   private BooleanSetting onlyAxe;
   private BooleanSetting switchBack;
   private NumberSetting switchDelay;
   private boolean switching;
   private int previousSlot;
   private int switchDelayTicks;

   @Override
   public void init() {
      this.setModuleInfo(222, -1, ModuleCategory.COMBAT);
      this.lunge = new BooleanSetting(180, true);
      this.sharpness = new BooleanSetting(93, false);
      this.onlySword = new BooleanSetting(22, false);
      this.onlyAxe = new BooleanSetting(20, false);
      this.switchBack = new BooleanSetting(27, true);
      this.switchDelay = new NumberSetting(182, 0.0, 20.0, 1.0, 1.0);
      this.switchDelay.setVisibility(this.switchBack::isValue);
      Setting[] settings = new Setting[]{this.lunge, this.sharpness, this.onlySword, this.onlyAxe, this.switchBack, this.switchDelay};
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
            if (this.switching) {
               if (this.switchBack.isValue()) {
                  this.tick();
               } else {
                  this.reset();
               }
            }
         }
      }
   }

   @Subscribe
   public void onAttack(AttackEvent event) {
      if (this.client.player != null) {
         if (this.isHeldItemAllowed()) {
            if (this.previousSlot == -1) {
               this.previousSlot = this.client.player.getInventory().getSelectedSlot();
            }

            if (this.lunge.isValue() && this.sharpness.isValue()) {
               if (!this.selectSpear(Enchantments.LUNGE) && !this.selectSpear(Enchantments.SHARPNESS)) {
                  this.selectAnySpear();
               }
            } else if (this.lunge.isValue()) {
               if (!this.selectSpear(Enchantments.LUNGE)) {
                  this.selectAnySpear();
               }
            } else if (this.sharpness.isValue()) {
               if (!this.selectSpear(Enchantments.SHARPNESS)) {
                  this.selectAnySpear();
               }
            } else {
               this.selectAnySpear();
            }

            this.switching = true;
         }
      }
   }

   private boolean selectSpear(RegistryKey<Enchantment> enchantment) {
      return InventoryUtils.selectStack(stack -> this.isSpearWith(enchantment, stack));
   }

   private void selectAnySpear() {
      if (!InventoryUtils.selectItem(Items.NETHERITE_SPEAR)) {
         if (!InventoryUtils.selectItem(Items.DIAMOND_SPEAR)) {
            if (!InventoryUtils.selectItem(Items.IRON_SPEAR)) {
               if (!InventoryUtils.selectItem(Items.GOLDEN_SPEAR)) {
                  if (!InventoryUtils.selectItem(Items.COPPER_SPEAR)) {
                     if (!InventoryUtils.selectItem(Items.STONE_SPEAR)) {
                        InventoryUtils.selectItem(Items.WOODEN_SPEAR);
                     }
                  }
               }
            }
         }
      }
   }

   private boolean isSpear(ItemStack stack) {
      return stack.isOf(Items.WOODEN_SPEAR)
         || stack.isOf(Items.STONE_SPEAR)
         || stack.isOf(Items.COPPER_SPEAR)
         || stack.isOf(Items.IRON_SPEAR)
         || stack.isOf(Items.GOLDEN_SPEAR)
         || stack.isOf(Items.DIAMOND_SPEAR)
         || stack.isOf(Items.NETHERITE_SPEAR);
   }

   private boolean isHeldItemAllowed() {
      ItemStack mainHand = this.client.player.getMainHandStack();
      if (this.isSpear(mainHand)) {
         return false;
      } else if (this.onlySword.isValue() && this.onlyAxe.isValue()) {
         return mainHand.isIn(ItemTags.SWORDS) || mainHand.isIn(ItemTags.AXES);
      } else if (this.onlySword.isValue() && !mainHand.isIn(ItemTags.SWORDS)) {
         return false;
      } else {
         return !this.onlyAxe.isValue() ? true : mainHand.isIn(ItemTags.AXES);
      }
   }

   private void tick() {
      if (this.switchDelayTicks < this.switchDelay.getInt()) {
         this.switchDelayTicks++;
      } else {
         InventoryUtils.selectSlot(this.previousSlot);
         this.reset();
      }
   }

   private void reset() {
      this.previousSlot = -1;
      this.switchDelayTicks = 0;
      this.switching = false;
   }

   private boolean isSpearWith(RegistryKey<Enchantment> enchantment, ItemStack stack) {
      return this.isSpear(stack) && EnchantmentUtils.hasEnchantment(stack, enchantment);
   }
}
