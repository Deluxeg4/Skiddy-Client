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
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;

public class MaceSwap extends Module {
   private BooleanSetting windBurst;
   private BooleanSetting breach;
   private BooleanSetting onlySword;
   private BooleanSetting onlyAxe;
   private BooleanSetting switchBack;
   private NumberSetting switchDelay;
   private boolean switching;
   private int previousSlot;
   private int switchDelayTicks;

   @Override
   public void init() {
      this.setModuleInfo(69, -1, ModuleCategory.COMBAT);
      this.windBurst = new BooleanSetting(211, true);
      this.breach = new BooleanSetting(146, true);
      this.onlySword = new BooleanSetting(221, false);
      this.onlyAxe = new BooleanSetting(240, false);
      this.switchBack = new BooleanSetting(204, true);
      this.switchDelay = new NumberSetting(121, 0.0, 20.0, 0.0, 1.0);
      this.switchDelay.setVisibility(this.switchBack::isValue);
      Setting[] settings = new Setting[]{this.windBurst, this.breach, this.onlySword, this.onlyAxe, this.switchBack, this.switchDelay};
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

            if ((!this.windBurst.isValue() || !this.breach.isValue()) && (this.windBurst.isValue() || this.breach.isValue())) {
               if (this.windBurst.isValue()) {
                  InventoryUtils.selectStack(stack -> hasWindBurst(stack));
               }

               if (this.breach.isValue()) {
                  InventoryUtils.selectStack(stack -> hasBreach(stack));
               }
            } else {
               InventoryUtils.selectItem(Items.MACE);
            }

            this.switching = true;
         }
      }
   }

   private boolean isHeldItemAllowed() {
      ItemStack held = this.client.player.getMainHandStack();
      if (this.onlySword.isValue() && this.onlyAxe.isValue()) {
         return held.isIn(ItemTags.SWORDS) || held.isIn(ItemTags.AXES);
      } else if (this.onlySword.isValue() && !held.isIn(ItemTags.SWORDS)) {
         return false;
      } else {
         return !this.onlyAxe.isValue() ? true : held.isIn(ItemTags.AXES);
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

   private static boolean hasBreach(ItemStack stack) {
      return EnchantmentUtils.hasEnchantment(stack, Enchantments.BREACH);
   }

   private static boolean hasWindBurst(ItemStack stack) {
      return EnchantmentUtils.hasEnchantment(stack, Enchantments.WIND_BURST);
   }
}
