package dev.skiddy.module.impl;

import dev.skiddy.event.Subscribe;
import dev.skiddy.event.TotemPopEvent;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.gui.SilentInventoryScreen;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.TotemTriggerMode;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

public class AutoInvTotem extends Module {
   private EnumSetting<TotemTriggerMode> mode;
   private NumberSetting delay;
   private BooleanSetting hotbar;
   private NumberSetting totemSlot;
   private BooleanSetting autoSwitch;
   private BooleanSetting forceTotem;
   private BooleanSetting autoOpen;
   private NumberSetting stayOpenFor;
   public int delayTicks = -1;
   public int stayOpenTicks = -1;
   private boolean popTriggered;

   @Override
   public void init() {
      this.setModuleInfo(50, -1, ModuleCategory.COMBAT);
      this.mode = new EnumSetting<>(112, TotemTriggerMode.ALWAYS, TotemTriggerMode.class);
      this.delay = new NumberSetting(92, 0.0, 20.0, 0.0, 1.0);
      this.hotbar = new BooleanSetting(54, true);
      this.totemSlot = new NumberSetting(170, 1.0, 9.0, 1.0, 1.0);
      this.autoSwitch = new BooleanSetting(157, false);
      this.forceTotem = new BooleanSetting(237, false);
      this.autoOpen = new BooleanSetting(7, false);
      this.stayOpenFor = new NumberSetting(254, 0.0, 20.0, 0.0, 1.0);
      Setting[] settings = new Setting[]{this.mode, this.delay, this.hotbar, this.totemSlot, this.autoSwitch, this.forceTotem, this.autoOpen, this.stayOpenFor};
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      this.delayTicks = -1;
      this.stayOpenTicks = -1;
      this.popTriggered = false;
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.popTriggered = false;
      super.onDisable();
   }

   @Subscribe
   public void onTotemPop(TotemPopEvent event) {
      if (this.mode.is(TotemTriggerMode.ON_POP)) {
         if (this.client.player != null) {
            this.popTriggered = true;
            this.delayTicks = this.delay.getInt();
         }
      }
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (!this.mode.is(TotemTriggerMode.ON_POP) || this.popTriggered) {
         if (this.isStocked() && this.autoOpen.isValue()) {
            this.client.setScreen(new SilentInventoryScreen(this.client.player));
         }

         if (!(this.client.currentScreen instanceof InventoryScreen) && !(this.client.currentScreen instanceof SilentInventoryScreen)) {
            this.delayTicks = -1;
            this.stayOpenTicks = -1;
         } else {
            if (this.delayTicks == -1) {
               this.delayTicks = this.delay.getInt();
            }

            if (this.stayOpenTicks == -1) {
               this.stayOpenTicks = this.stayOpenFor.getInt();
            }

            if (this.delayTicks > 0) {
               this.delayTicks--;
            }

            PlayerInventory inventory = this.client.player.getInventory();
            if (this.autoSwitch.isValue()) {
               inventory.setSelectedSlot(this.totemSlot.getInt() - 1);
            }

            if (this.delayTicks <= 0) {
               if (this.client.player.getOffHandStack().getItem() != Items.TOTEM_OF_UNDYING) {
                  int totemSlot = this.randomTotemSlot();
                  if (totemSlot != -1) {
                     this.client
                        .interactionManager
                        .clickSlot(
                           ((InventoryScreen)this.client.currentScreen).getScreenHandler().syncId, totemSlot, 40, SlotActionType.SWAP, this.client.player
                        );
                     this.popTriggered = false;
                     return;
                  }
               }

               if (this.hotbar.isValue()) {
                  ItemStack mainHand = this.client.player.getMainHandStack();
                  if (mainHand.isEmpty() || this.forceTotem.isValue() && mainHand.getItem() != Items.TOTEM_OF_UNDYING) {
                     int totemSlot = this.randomTotemSlot();
                     if (totemSlot != -1) {
                        this.client
                           .interactionManager
                           .clickSlot(
                              ((InventoryScreen)this.client.currentScreen).getScreenHandler().syncId,
                              totemSlot,
                              inventory.getSelectedSlot(),
                              SlotActionType.SWAP,
                              this.client.player
                           );
                        return;
                     }
                  }
               }

               if (this.hasHotbarTotem() && this.autoOpen.isValue()) {
                  if (this.stayOpenTicks != 0) {
                     this.stayOpenTicks--;
                     return;
                  }

                  this.client.currentScreen.close();
                  this.stayOpenTicks = this.stayOpenFor.getInt();
               }
            }
         }
      }
   }

   public boolean hasHotbarTotem() {
      if (this.hotbar.isValue()) {
         if (this.client.player.getInventory().getStack(this.totemSlot.getInt() - 1).getItem() != Items.TOTEM_OF_UNDYING) {
            return false;
         } else {
            return this.client.player.getOffHandStack().getItem() != Items.TOTEM_OF_UNDYING
               ? false
               : this.client.currentScreen instanceof SilentInventoryScreen;
         }
      } else {
         return this.client.player.getOffHandStack().getItem() != Items.TOTEM_OF_UNDYING ? false : this.client.currentScreen instanceof SilentInventoryScreen;
      }
   }

   public boolean isStocked() {
      if (this.hotbar.isValue()) {
         if (this.client.player.getOffHandStack().getItem() == Items.TOTEM_OF_UNDYING
            && this.client.player.getInventory().getStack(this.totemSlot.getInt() - 1).getItem() == Items.TOTEM_OF_UNDYING) {
            return false;
         } else {
            return this.client.currentScreen instanceof SilentInventoryScreen ? false : this.countInventory(item -> isTotem(item)) != 0;
         }
      } else if (this.client.player.getOffHandStack().getItem() == Items.TOTEM_OF_UNDYING) {
         return false;
      } else {
         return this.client.currentScreen instanceof SilentInventoryScreen ? false : this.countInventory(item -> isTotem(item)) != 0;
      }
   }

   private int randomTotemSlot() {
      PlayerInventory inventory = this.client.player.getInventory();
      Random random = new Random();
      List<Integer> totemSlots = new ArrayList<>();
      int slotLimit = (int)this.getDataValue(0L);

      for (int slot = 9; slot < slotLimit; slot++) {
         if (inventory.getMainStacks().get(slot).getItem() == Items.TOTEM_OF_UNDYING) {
            totemSlots.add(slot);
         }
      }

      return totemSlots.isEmpty() ? -1 : totemSlots.get(random.nextInt(totemSlots.size()));
   }

   private int countInventory(Predicate<Item> predicate) {
      PlayerInventory inventory = this.client.player.getInventory();
      int count = 0;

      for (int slot = 9; slot < 36; slot++) {
         ItemStack stack = inventory.getStack(slot);
         if (predicate.test(stack.getItem())) {
            count += stack.getCount();
         }
      }

      return count;
   }

   private static boolean isTotem(Item item) {
      return item == Items.TOTEM_OF_UNDYING;
   }
}
