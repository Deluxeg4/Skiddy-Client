package dev.skiddy.module.impl;

import dev.skiddy.SkiddyClient;
import dev.skiddy.event.PostItemUseEvent;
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
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

public class AutoFirework extends Module {
   private KeybindSetting activateKey;
   private NumberSetting delay;
   private BooleanSetting switchBack;
   private NumberSetting switchDelay;
   private boolean running;
   private boolean used;
   private int waited;
   private int previousSlot;
   private int backWaited;
   private int cooldown;
   private ElytraGlide elytraGlide;

   @Override
   public void init() {
      this.setModuleInfo(245, -1, ModuleCategory.MISC);
      this.activateKey = new KeybindSetting(84, -1, false);
      this.delay = new NumberSetting(254, 0.0, 20.0, 0.0, 1.0);
      this.switchBack = new BooleanSetting(122, true);
      this.switchDelay = new NumberSetting(55, 0.0, 20.0, 0.0, 1.0);
      this.switchDelay.setVisibility(this.switchBack::isValue);
      Setting[] settings = new Setting[]{this.activateKey, this.delay, this.switchBack, this.switchDelay};
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      this.elytraGlide = (ElytraGlide)SkiddyClient.skiddyClient.moduleManager.getModule(ElytraGlide.class);
      this.reset();
      super.onEnable();
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.currentScreen == null) {
         if (this.cooldown > 0) {
            this.cooldown--;
         } else {
            if (this.client.player != null
               && KeyUtils.isKeyDown(this.activateKey.getKey())
               && (this.elytraGlide.isEnabled() || this.client.player.isGliding())
               && this.client.player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA)
               && !this.client.player.getInventory().getSelectedStack().isOf(Items.FIREWORK_ROCKET)
               && !this.client.player.getMainHandStack().getItem().getComponents().contains(DataComponentTypes.FOOD)
               && this.client.player.getMainHandStack().get(DataComponentTypes.EQUIPPABLE) == null) {
               this.running = true;
            }

            if (this.running) {
               if (this.previousSlot == -1) {
                  this.previousSlot = this.client.player.getInventory().getSelectedSlot();
               }

               if (!InventoryUtils.selectItem(Items.FIREWORK_ROCKET)) {
                  this.reset();
               } else if (this.waited < this.delay.getInt()) {
                  this.waited++;
               } else {
                  if (!this.used) {
                     this.client.interactionManager.interactItem(this.client.player, Hand.MAIN_HAND);
                     this.used = true;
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
      this.cooldown = 4;
      this.running = false;
      this.used = false;
   }

   @Subscribe
   public void onPostItemUse(PostItemUseEvent event) {
      if (this.client.player.getMainHandStack().isOf(Items.FIREWORK_ROCKET)) {
         this.used = true;
      }

      if (this.cooldown > 0) {
         event.cancel();
      }
   }
}
