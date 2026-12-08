package dev.skiddy.module.impl;

import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.InventoryUtils;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket.Action;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public class TotemOffhand extends Module {
   private NumberSetting switchDelay;
   private NumberSetting equipDelay;
   private BooleanSetting switchBack;
   private BooleanSetting healthCheck;
   private NumberSetting healthThreshold;
   private int delayTicks = 0;
   private int previousSlot = -1;
   private boolean offhandSwapped;
   private boolean switching;
   private boolean equipDelayFinished = false;

   @Override
   public void init() {
      this.setModuleInfo(22, -1, ModuleCategory.COMBAT);
      this.switchDelay = new NumberSetting(72, 0.0, 5.0, 0.0, 1.0);
      this.equipDelay = new NumberSetting(238, 1.0, 5.0, 1.0, 1.0);
      this.switchBack = new BooleanSetting(32, false);
      this.healthCheck = new BooleanSetting(211, false);
      this.healthThreshold = new NumberSetting(35, 2.0, 20.0, 1.0, 0.5);
      this.healthThreshold.setVisibility(this.healthCheck::isValue);
      Setting[] settings = new Setting[]{this.switchDelay, this.equipDelay, this.switchBack, this.healthCheck, this.healthThreshold};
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
         if (this.delayTicks > 0) {
            this.delayTicks--;
         } else if (!this.switching) {
            if (this.needsTotem()) {
               this.reset();
               this.switching = true;
               this.delayTicks = this.switchDelay.getInt();
            }
         } else {
            if (this.previousSlot == -1) {
               this.previousSlot = this.client.player.getInventory().getSelectedSlot();
            }

            if (!InventoryUtils.selectItem(Items.TOTEM_OF_UNDYING)) {
               this.reset();
            } else if (!this.equipDelayFinished) {
               this.delayTicks = this.equipDelay.getInt();
               this.equipDelayFinished = true;
            } else if (!this.offhandSwapped) {
               this.client.getNetworkHandler().getConnection().send(new PlayerActionC2SPacket(Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ORIGIN, Direction.DOWN));
               this.offhandSwapped = true;
               if (this.switchBack.isValue()) {
                  this.delayTicks = this.switchDelay.getInt();
               } else {
                  this.reset();
               }
            } else {
               if (this.previousSlot != -1) {
                  InventoryUtils.selectSlot(this.previousSlot);
               }

               this.reset();
            }
         }
      }
   }

   private boolean needsTotem() {
      boolean noTotemInOffhand = this.client.player.getOffHandStack().getItem() != Items.TOTEM_OF_UNDYING;
      if (noTotemInOffhand && this.healthCheck.isValue() && this.client.player.getHealth() <= this.healthThreshold.getValue()) {
         return true;
      } else {
         return !noTotemInOffhand ? false : !this.healthCheck.isValue();
      }
   }

   private void reset() {
      this.delayTicks = 0;
      this.previousSlot = -1;
      this.offhandSwapped = false;
      this.switching = false;
      this.equipDelayFinished = false;
   }
}
