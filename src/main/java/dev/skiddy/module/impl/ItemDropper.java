package dev.skiddy.module.impl;

import dev.skiddy.event.KeyInputEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.gui.ClickGuiScreen;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.DropMode;
import dev.skiddy.module.impl.mode.SellMode;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.ItemSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil.Type;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;

public class ItemDropper extends Module {
   private EnumSetting<SellMode> from;
   private final EnumSetting<DropMode> dropMode = new EnumSetting<>(173, DropMode.Simple, DropMode.class);
   private ItemSetting item;
   private NumberSetting batchDelay;
   private NumberSetting pageAmount;
   private NumberSetting pageSwitchDelay;
   private int delayTicks;
   private int pagesDropped;
   private boolean dropping;

   @Override
   public void init() {
      this.setModuleInfo(58, -1, ModuleCategory.DONUT);
      this.from = new EnumSetting<>(151, SellMode.Spawner, SellMode.class);
      this.item = new ItemSetting(19, Items.BONE);
      this.batchDelay = new NumberSetting(8, 0.0, 120.0, 30.0, 1.0);
      this.pageAmount = new NumberSetting(228, 1.0, 10.0, 2.0, 1.0);
      this.pageSwitchDelay = new NumberSetting(198, 5.0, 120.0, 40.0, 1.0);
      this.batchDelay.setVisibility(this::isPagedMode);
      this.pageAmount.setVisibility(this::isPagedMode);
      Setting[] settings = new Setting[]{this.from, this.dropMode, this.item, this.batchDelay, this.pageAmount, this.pageSwitchDelay};
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.delayTicks = 20;
      this.dropping = false;
      this.pagesDropped = 0;
   }

   @Subscribe
   public void onKeyInput(KeyInputEvent event) {
      if (event.input.key() == 256 && event.action == 1 && !(this.client.currentScreen instanceof ClickGuiScreen)) {
         this.setEnabled(false);
      }
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.delayTicks > 0) {
         this.delayTicks--;
      } else if (this.client.player != null) {
         int slotCount = (int)this.getDataValue(0L);
         if (this.from.is(SellMode.Spawner)) {
            if (!(this.client.player.currentScreenHandler instanceof GenericContainerScreenHandler container)) {
               KeyBinding.onKeyPressed(Type.MOUSE.createFromCode(1));
               this.delayTicks = 20;
            } else if (this.dropMode.is(DropMode.Simple)) {
               for (int slot = 0; slot < slotCount; slot++) {
                  if (container.getSlot(slot).getStack().isOf(this.item.getValue())) {
                     this.client
                        .interactionManager
                        .clickSlot(this.client.player.currentScreenHandler.syncId, slot, 1, SlotActionType.THROW, this.client.player);
                     this.delayTicks = this.pageSwitchDelay.getInt();
                     return;
                  }
               }

               this.client.player.closeHandledScreen();
               this.delayTicks = this.pageSwitchDelay.getInt();
            } else if (!this.client.player.currentScreenHandler.getSlot(48).getStack().isOf(Items.GOLD_INGOT)) {
               this.client.player.closeHandledScreen();
               this.delayTicks = 20;
            } else if (this.pagesDropped >= this.pageAmount.getInt()) {
               this.pagesDropped = 0;
               this.client.player.closeHandledScreen();
               this.delayTicks = 1200 * this.batchDelay.getInt();
            } else {
               boolean onlyTargetItems = true;
               int targetCount = 0;

               for (int slot = 0; slot < slotCount; slot++) {
                  if (this.client.player.currentScreenHandler.getSlot(slot).getStack().isOf(this.item.getValue())) {
                     targetCount++;
                  } else if (!this.client.player.currentScreenHandler.getSlot(slot).getStack().isEmpty()) {
                     onlyTargetItems = false;
                     break;
                  }
               }

               if (targetCount != 45) {
                  onlyTargetItems = false;
               }

               if (onlyTargetItems) {
                  this.client.interactionManager.clickSlot(this.client.player.currentScreenHandler.syncId, 50, 1, SlotActionType.THROW, this.client.player);
                  this.dropping = true;
                  this.delayTicks = this.pageSwitchDelay.getInt();
                  this.pagesDropped++;
               } else if (this.dropping) {
                  this.dropping = false;
                  this.client.interactionManager.clickSlot(this.client.player.currentScreenHandler.syncId, 53, 0, SlotActionType.PICKUP, this.client.player);
                  this.delayTicks = 20;
               } else {
                  if (this.pagesDropped != 0) {
                     this.pagesDropped = 0;
                     this.delayTicks = this.pageSwitchDelay.getInt();
                     return;
                  }

                  this.client.player.closeHandledScreen();
                  this.delayTicks = 1200 * this.batchDelay.getInt();
               }
            }
         } else if (!(this.client.player.currentScreenHandler instanceof GenericContainerScreenHandler container)) {
            this.client.getNetworkHandler().sendChatCommand("order");
            this.delayTicks = 20;
         } else if (this.client.currentScreen != null) {
            if (this.client.currentScreen.getTitle().getString().contains("Page")) {
               this.client.interactionManager.clickSlot(this.client.player.currentScreenHandler.syncId, 51, 0, SlotActionType.PICKUP, this.client.player);
               this.delayTicks = 20;
            } else if (this.client.currentScreen.getTitle().getString().contains("Your Orders")) {
               for (int slot = 0; slot < slotCount; slot++) {
                  if (container.getSlot(slot).getStack().isOf(this.item.getValue())) {
                     this.client
                        .interactionManager
                        .clickSlot(this.client.player.currentScreenHandler.syncId, slot, 0, SlotActionType.PICKUP, this.client.player);
                     this.delayTicks = 20;
                     return;
                  }
               }

               this.delayTicks = 200;
            } else {
               if (this.client.currentScreen.getTitle().getString().contains("Edit Order")) {
                  if (container.getSlot(13).getStack().isOf(Items.CHEST)) {
                     this.client.interactionManager.clickSlot(this.client.player.currentScreenHandler.syncId, 13, 0, SlotActionType.PICKUP, this.client.player);
                     this.delayTicks = 20;
                     return;
                  }

                  if (container.getSlot(15).getStack().isOf(Items.CHEST)) {
                     this.client.interactionManager.clickSlot(this.client.player.currentScreenHandler.syncId, 15, 0, SlotActionType.PICKUP, this.client.player);
                     this.delayTicks = 20;
                     return;
                  }
               }

               if (this.client.currentScreen.getTitle().getString().contains("Collect Items")) {
                  for (int slot = 0; slot < slotCount; slot++) {
                     if (container.getSlot(slot).getStack().isOf(this.item.getValue())) {
                        this.client
                           .interactionManager
                           .clickSlot(this.client.player.currentScreenHandler.syncId, 52, 0, SlotActionType.PICKUP, this.client.player);
                        if (this.dropMode.is(DropMode.Paged) && this.pagesDropped >= this.pageAmount.getInt()) {
                           this.pagesDropped = 0;
                           this.delayTicks = 1200 * this.batchDelay.getInt();
                           return;
                        }

                        this.delayTicks = this.pageSwitchDelay.getInt();
                        return;
                     }
                  }

                  this.client.interactionManager.clickSlot(this.client.player.currentScreenHandler.syncId, 53, 0, SlotActionType.PICKUP, this.client.player);
                  this.pagesDropped++;
                  this.delayTicks = this.pageSwitchDelay.getInt();
               }
            }
         }
      }
   }

   private boolean isPagedMode() {
      return this.dropMode.is(DropMode.Paged);
   }
}
