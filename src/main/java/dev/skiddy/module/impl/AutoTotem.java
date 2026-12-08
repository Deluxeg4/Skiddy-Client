package dev.skiddy.module.impl;

import dev.skiddy.SkiddyClient;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.TotemPopEvent;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.InventoryTotemTriggerMode;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

public class AutoTotem extends Module {
   private EnumSetting<InventoryTotemTriggerMode> mode;
   private NumberSetting delay;
   private int delayTicks;
   private boolean popTriggered;
   private TunnelBaseFinder tunnelBaseFinder;

   @Override
   public void init() {
      this.setModuleInfo(13, -1, ModuleCategory.COMBAT);
      this.mode = new EnumSetting<>(220, InventoryTotemTriggerMode.ALWAYS, InventoryTotemTriggerMode.class);
      this.delay = new NumberSetting(118, 0.0, 5.0, 1.0, 1.0);
      Setting[] settings = new Setting[]{this.mode, this.delay};
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      this.tunnelBaseFinder = (TunnelBaseFinder)SkiddyClient.skiddyClient.moduleManager.getModule(TunnelBaseFinder.class);
      super.onEnable();
   }

   private static int toContainerSlot(int slot) {
      return slot < 9 ? 36 + slot : slot;
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.popTriggered = false;
      this.delayTicks = 0;
   }

   @Subscribe
   public void onTotemPop(TotemPopEvent event) {
      if (this.mode.is(InventoryTotemTriggerMode.ON_POP)) {
         if (this.client.player != null) {
            this.popTriggered = true;
            this.delayTicks = this.delay.getInt();
         }
      }
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.player != null) {
         if (!this.tunnelBaseFinder.isEnabled() || !this.tunnelBaseFinder.isMending()) {
            if (this.mode.is(InventoryTotemTriggerMode.ON_POP)) {
               if (this.popTriggered) {
                  if (this.delayTicks > 0) {
                     this.delayTicks--;
                  } else {
                     this.popTriggered = false;
                     int totemSlot = this.findSlot(Items.TOTEM_OF_UNDYING);
                     if (totemSlot != -1) {
                        this.client
                           .interactionManager
                           .clickSlot(this.client.player.currentScreenHandler.syncId, toContainerSlot(totemSlot), 40, SlotActionType.SWAP, this.client.player);
                        this.client.player.closeHandledScreen();
                     }
                  }
               }
            } else {
               PlayerInventory inventory = this.client.player.getInventory();
               if (inventory.getStack(40).getItem() == Items.TOTEM_OF_UNDYING) {
                  this.delayTicks = this.delay.getInt();
               } else if (this.delayTicks > 0) {
                  this.delayTicks--;
               } else {
                  int totemSlot = this.findSlot(Items.TOTEM_OF_UNDYING);
                  if (totemSlot != -1) {
                     this.client
                        .interactionManager
                        .clickSlot(this.client.player.currentScreenHandler.syncId, toContainerSlot(totemSlot), 40, SlotActionType.SWAP, this.client.player);
                     this.client.player.closeHandledScreen();
                     this.delayTicks = this.delay.getInt();
                  }
               }
            }
         }
      }
   }

   public int findSlot(Item item) {
      if (this.client.player == null) {
         return -1;
      }

      PlayerInventory inventory = this.client.player.getInventory();
      int slotCount = (int)this.getDataValue(0L);

      for (int slot = 0; slot < slotCount; slot++) {
         if (inventory.getStack(slot).isOf(item)) {
            return slot;
         }
      }

      return -1;
   }
}
