package dev.skiddy.module.impl;

import dev.skiddy.event.KeyInputEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.gui.ClickGuiScreen;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.AutoSellMode;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.ItemSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.SellItemSetSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.setting.StringSetting;
import dev.skiddy.util.InventoryUtils;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.Item.TooltipContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;

public class AutoSell extends Module {
   private EnumSetting<AutoSellMode> mode;
   private ItemSetting item;
   private SellItemSetSetting sellItems;
   private BooleanSetting quickDeliver;
   private NumberSetting delay;
   private StringSetting whoToSell;
   private int delayTicks;
   private boolean justOrdered;
   private boolean quickMoved;

   @Override
   public void init() {
      this.setModuleInfo(163, -1, ModuleCategory.DONUT);
      this.mode = new EnumSetting<>(173, AutoSellMode.Sell, AutoSellMode.class);
      this.item = new ItemSetting(129, Items.SEA_PICKLE);
      this.sellItems = new SellItemSetSetting(new HashSet<>(Set.of(Items.SEA_PICKLE)));
      this.quickDeliver = new BooleanSetting(137, true);
      this.delay = new NumberSetting(59, 0.0, 20.0, 2.0, 1.0);
      this.whoToSell = new StringSetting(211, "").withoutSharing();
      this.delay.setVisibility(this::isSlowDeliver);
      this.whoToSell.setVisibility(this::isOrderMode);
      this.item.setVisibility(this::isOrderMode);
      this.sellItems.setVisibility(this::isSellMode);
      Setting[] settings = new Setting[]{this.mode, this.item, this.sellItems, this.quickDeliver, this.delay, this.whoToSell};
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.delayTicks = 20;
   }

   @Subscribe
   public void onKeyInput(KeyInputEvent event) {
      if (event.input.key() == 256 && event.action == 1 && !(this.client.currentScreen instanceof ClickGuiScreen)) {
         this.setEnabled(false);
      }
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.player != null) {
         if (this.delayTicks > 0) {
            this.delayTicks--;
         } else {
            if (this.mode.getValue().equals(AutoSellMode.Sell)) {
               ScreenHandler handler = this.client.player.currentScreenHandler;
               if (!(handler instanceof GenericContainerScreenHandler) || ((GenericContainerScreenHandler)handler).getRows() != 6) {
                  this.client.getNetworkHandler().sendChatCommand(this.getDataString(""));
                  this.delayTicks = 20;
                  return;
               }

               if (InventoryUtils.countInChest(Items.AIR) > 8) {
                  int syncId = this.client.player.currentScreenHandler.syncId;
                  List<Integer> slots = this.findSlots(this.sellItems.getValues(), 54, 90);
                  if (!slots.isEmpty()) {
                     if (this.deliver(syncId, slots)) {
                        this.delayTicks = 5;
                     }

                     return;
                  }

                  this.delayTicks = 20;
                  return;
               }

               this.client.interactionManager.clickSlot(this.client.player.currentScreenHandler.syncId, 53, 0, SlotActionType.PICKUP, this.client.player);
            } else {
               if (!(this.client.player.currentScreenHandler instanceof GenericContainerScreenHandler container)) {
                  String order = this.itemName();
                  if (order.equals("Air")) {
                     this.delayTicks = 20;
                     return;
                  }

                  if (!this.whoToSell.getValue().isEmpty()) {
                     order = order + " " + this.whoToSell.getValue();
                  }

                  this.client.getNetworkHandler().sendChatCommand("order " + order);
                  this.delayTicks = 20;
                  return;
               }

               if (container.getRows() == 6) {
                  if (!this.quickMoved) {
                     this.client
                        .interactionManager
                        .clickSlot(this.client.player.currentScreenHandler.syncId, 49, 1, SlotActionType.QUICK_MOVE, this.client.player);
                     this.quickMoved = true;
                     this.delayTicks = 5;
                     return;
                  }

                  ItemStack stack = container.getSlot(47).getStack();
                  if (stack.isOf(Items.AIR)) {
                     this.delayTicks = 2;
                     this.client.player.closeHandledScreen();
                     return;
                  }

                  TooltipContext tooltipContext = TooltipContext.create(this.client.world);

                  for (Text line : stack.getTooltip(tooltipContext, this.client.player, TooltipType.BASIC)) {
                     String text = line.toString();
                     if (text.contains("Most Per Item") && (line.getStyle().toString().contains("white") || text.contains("white"))) {
                        this.client
                           .interactionManager
                           .clickSlot(this.client.player.currentScreenHandler.syncId, 47, 1, SlotActionType.QUICK_MOVE, this.client.player);
                        this.delayTicks = 5;
                        return;
                     }
                  }

                  boolean hasItem = false;

                  for (int slot = 0; slot < 35; slot++) {
                     if (this.client.player.getInventory().getStack(slot).isOf(this.item.getValue())) {
                        hasItem = true;
                        break;
                     }
                  }

                  if (!hasItem) {
                     this.quickMoved = false;
                     this.delayTicks = 20;
                     return;
                  }

                  for (int slot = 0; slot < 44; slot++) {
                     if (container.getSlot(slot).getStack().isOf(this.item.getValue())) {
                        this.client
                           .interactionManager
                           .clickSlot(this.client.player.currentScreenHandler.syncId, slot, 1, SlotActionType.QUICK_MOVE, this.client.player);
                        this.delayTicks = 10;
                        return;
                     }
                  }

                  this.quickMoved = false;
                  this.client
                     .interactionManager
                     .clickSlot(this.client.player.currentScreenHandler.syncId, 29, 1, SlotActionType.QUICK_MOVE, this.client.player);
                  this.delayTicks = 20;
                  return;
               }

               if (container.getRows() == 4) {
                  int emptySlots = InventoryUtils.countInChest(Items.AIR);
                  if (emptySlots > 0) {
                     if (this.justOrdered && emptySlots == 36) {
                        this.justOrdered = false;
                        this.client.player.closeHandledScreen();
                        return;
                     }

                     int syncId = this.client.player.currentScreenHandler.syncId;
                     List<Integer> slots = this.findSlots(Set.of(this.item.getValue()), 36, 72);
                     if (!slots.isEmpty()) {
                        if (this.deliver(syncId, slots)) {
                           this.delayTicks = 5;
                        }

                        return;
                     }
                  }

                  this.client.player.closeHandledScreen();
                  this.delayTicks = 10;
                  return;
               }

               if (container.getRows() == 3) {
                  this.client
                     .interactionManager
                     .clickSlot(this.client.player.currentScreenHandler.syncId, 15, 1, SlotActionType.QUICK_MOVE, this.client.player);
                  this.delayTicks = 10;
                  this.justOrdered = true;
                  return;
               }
            }

            this.delayTicks = 20;
         }
      }
   }

   private List<Integer> findSlots(Set<Item> items, int start, int end) {
      List<Integer> slots = new ArrayList<>();
      ItemStack first = ItemStack.EMPTY;

      for (int slot = start; slot < end; slot++) {
         ItemStack stack = this.client.player.currentScreenHandler.getStacks().get(slot);
         if (!stack.isEmpty() && items.contains(stack.getItem())) {
            if (first.isEmpty()) {
               first = stack;
               slots.add(slot);
            } else if (ItemStack.areItemsAndComponentsEqual(first, stack)) {
               slots.add(slot);
            }
         }
      }

      return slots;
   }

   private boolean deliver(int syncId, List<Integer> slots) {
      if (this.quickDeliver.isValue() && slots.size() > 1) {
         int firstSlot = slots.get(0);
         this.client.interactionManager.clickSlot(syncId, firstSlot, 0, SlotActionType.PICKUP, this.client.player);

         for (int i = 1; i < slots.size(); i++) {
            this.client.interactionManager.clickSlot(syncId, slots.get(i), 0, SlotActionType.QUICK_MOVE, this.client.player);
         }

         this.client.interactionManager.clickSlot(syncId, firstSlot, 0, SlotActionType.PICKUP, this.client.player);
         this.client.interactionManager.clickSlot(syncId, firstSlot, 0, SlotActionType.QUICK_MOVE, this.client.player);
         return true;
      } else {
         for (Integer entry : slots) {
            this.client.interactionManager.clickSlot(syncId, entry, 1, SlotActionType.QUICK_MOVE, this.client.player);
            this.delayTicks = this.delay.getInt();
            if (this.delay.getInt() != 0) {
               return false;
            }
         }

         return true;
      }
   }

   private String itemName() {
      Item item = this.item.getValue();
      return item.equals(Items.BONE) ? "Bones" : item.getName().getString();
   }

   private boolean isSellMode() {
      return this.mode.is(AutoSellMode.Sell);
   }

   private boolean isOrderMode() {
      return this.mode.is(AutoSellMode.Order);
   }

   private boolean isSlowDeliver() {
      return !this.quickDeliver.isValue();
   }
}
