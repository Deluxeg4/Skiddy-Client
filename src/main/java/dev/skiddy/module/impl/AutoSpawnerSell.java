package dev.skiddy.module.impl;

import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.ItemSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.setting.StringSetting;
import dev.skiddy.util.InventoryUtils;
import dev.skiddy.util.NumberUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil.Type;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.Item.TooltipContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;

public class AutoSpawnerSell extends Module {
   private static final Pattern DELIVERED = Pattern.compile("([\\d.,]+[KkMmBb]?)/([\\d.,]+[KkMmBb]?)\\s*Delivered");
   private ItemSetting item;
   private NumberSetting dropDelay;
   private NumberSetting pageAmount;
   private NumberSetting pageSwitchDelay;
   private NumberSetting delay;
   private StringSetting deliverTo;
   private StringSetting minDeliveryLeft;
   private BooleanSetting autoClear;
   private NumberSetting clearThreshold;
   private BooleanSetting quickDeliver;
   private int delayTicks;
   private int pagesDropped;
   private boolean thrown;
   private boolean selling;
   private boolean justOrdered;
   private boolean awaitingClearClose = false;
   private boolean confirmingClear = false;
   private int confirmClicks = 0;

   @Override
   public void init() {
      this.setModuleInfo(100, -1, ModuleCategory.DONUT);
      this.item = new ItemSetting(247, Items.BONE);
      this.dropDelay = new NumberSetting(41, 0.0, 120.0, 30.0, 1.0);
      this.pageAmount = new NumberSetting(224, 1.0, 10.0, 2.0, 1.0);
      this.pageSwitchDelay = new NumberSetting(241, 0.0, 720.0, 4.0, 1.0);
      this.delay = new NumberSetting(234, 0.0, 20.0, 1.0, 1.0);
      this.deliverTo = new StringSetting(251, "").withoutSharing();
      this.minDeliveryLeft = new StringSetting(196, "0");
      this.autoClear = new BooleanSetting(132, true);
      this.clearThreshold = new NumberSetting(62, 1.0, 100.0, 80.0, 1.0);
      this.quickDeliver = new BooleanSetting(131, true);
      this.clearThreshold.setVisibility(this.autoClear::isValue);
      Setting[] settings = new Setting[]{
         this.item,
         this.dropDelay,
         this.pageAmount,
         this.pageSwitchDelay,
         this.delay,
         this.deliverTo,
         this.minDeliveryLeft,
         this.autoClear,
         this.clearThreshold,
         this.quickDeliver
      };
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      super.onEnable();
      String minLeft = this.minDeliveryLeft.getValue().trim();
      if (!minLeft.isEmpty() && !minLeft.equals("0") && NumberUtil.parseNumber(minLeft) <= 0.0) {
         if (this.client.player != null) {
            this.client
               .player
               .sendMessage(Text.of("§c[AutoSpawnerSell] Invalid Min Delivery Left format. Use a number with optional K/M/B suffix (e.g. 100K, 1M)"), false);
         }

         this.disableWithMessage("Use a valid Min Delivery Left value.");
      } else {
         this.delayTicks = 20;
         this.thrown = false;
         this.awaitingClearClose = false;
         this.confirmingClear = false;
         this.confirmClicks = 0;
      }
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.delayTicks > 0) {
         this.delayTicks--;
      } else if (this.client.player != null) {
         if (this.awaitingClearClose && !(this.client.player.currentScreenHandler instanceof GenericContainerScreenHandler)) {
            this.awaitingClearClose = false;
            this.confirmingClear = false;
            this.confirmClicks = 0;
            this.delayTicks = 40;
         } else if (this.confirmingClear) {
            ScreenHandler handler = this.client.player.currentScreenHandler;
            if (!(handler instanceof GenericContainerScreenHandler) || ((GenericContainerScreenHandler)handler).getRows() != 3) {
               this.delayTicks = 5;
            } else if (this.confirmClicks < 2) {
               this.client.interactionManager.clickSlot(this.client.player.currentScreenHandler.syncId, 15, 0, SlotActionType.PICKUP, this.client.player);
               this.confirmClicks++;
               this.delayTicks = 5;
            } else {
               this.awaitingClearClose = true;
               this.confirmingClear = false;
               this.confirmClicks = 0;
               this.delayTicks = 5;
            }
         } else if (this.pagesDropped >= this.pageAmount.getInt()) {
            this.selling = true;
            this.pagesDropped = 0;
            this.delayTicks = 40;
         } else if (this.selling) {
            if (!(this.client.player.currentScreenHandler instanceof GenericContainerScreenHandler container)) {
               String order = this.itemName();
               if (order.equals("Air")) {
                  this.delayTicks = 20;
                  this.selling = false;
               } else {
                  if (!this.deliverTo.getValue().isEmpty()) {
                     order = order + " " + this.deliverTo.getValue();
                  }

                  String command = this.getDataString("");
                  this.client.getNetworkHandler().sendChatCommand(command + order);
                  this.delayTicks = 20;
               }
            } else if (container.getRows() == 6) {
               ItemStack stack = container.getSlot(47).getStack();
               if (stack.isOf(Items.AIR)) {
                  this.delayTicks = 2;
                  this.client.player.closeHandledScreen();
               } else {
                  TooltipContext tooltipContext = TooltipContext.create(this.client.world);

                  for (Text line : stack.getTooltip(tooltipContext, this.client.player, TooltipType.BASIC)) {
                     String text = line.toString();
                     if (text.contains("Most Money Per Item") && (line.getStyle().toString().contains("white") || text.contains("white"))) {
                        this.client
                           .interactionManager
                           .clickSlot(this.client.player.currentScreenHandler.syncId, 47, 1, SlotActionType.QUICK_MOVE, this.client.player);
                        this.delayTicks = 5;
                        return;
                     }
                  }

                  for (int slot = 0; slot < 44; slot++) {
                     ItemStack slotStack = container.getSlot(slot).getStack();
                     if (slotStack.isOf(this.sellItem()) && (!(NumberUtil.parseNumber(this.minDeliveryLeft.getValue()) > 0.0) || this.hasEnoughLeft(slotStack))
                        )
                      {
                        this.client
                           .interactionManager
                           .clickSlot(this.client.player.currentScreenHandler.syncId, slot, 1, SlotActionType.QUICK_MOVE, this.client.player);
                        this.delayTicks = 10;
                        return;
                     }
                  }

                  this.delayTicks = 40;
                  this.client.player.closeHandledScreen();
               }
            } else if (container.getRows() != 4) {
               if (container.getRows() == 3) {
                  this.client
                     .interactionManager
                     .clickSlot(this.client.player.currentScreenHandler.syncId, 15, 1, SlotActionType.QUICK_MOVE, this.client.player);
                  this.justOrdered = true;
                  this.delayTicks = 10;
               }
            } else {
               int emptySlots = InventoryUtils.countInChest(Items.AIR);
               if (emptySlots > 0) {
                  if (this.justOrdered && emptySlots == 36) {
                     this.justOrdered = false;
                     this.client.player.closeHandledScreen();
                     return;
                  }

                  Item sellItem = this.sellItem();
                  int syncId = this.client.player.currentScreenHandler.syncId;
                  List<Integer> slots = new ArrayList<>();
                  ItemStack first = ItemStack.EMPTY;

                  for (int slot = 36; slot < 72; slot++) {
                     ItemStack slotStack = this.client.player.currentScreenHandler.getStacks().get(slot);
                     if (!slotStack.isEmpty() && slotStack.getItem() == sellItem) {
                        if (first.isEmpty()) {
                           first = slotStack;
                           slots.add(slot);
                        } else if (ItemStack.areItemsAndComponentsEqual(first, slotStack)) {
                           slots.add(slot);
                        }
                     }
                  }

                  if (!slots.isEmpty()) {
                     if (this.quickDeliver.isValue() && slots.size() > 1) {
                        int firstSlot = slots.get(0);
                        this.client.interactionManager.clickSlot(syncId, firstSlot, 0, SlotActionType.PICKUP, this.client.player);

                        for (int index = 1; index < slots.size(); index++) {
                           this.client.interactionManager.clickSlot(syncId, slots.get(index), 0, SlotActionType.QUICK_MOVE, this.client.player);
                        }

                        this.client.interactionManager.clickSlot(syncId, firstSlot, 0, SlotActionType.PICKUP, this.client.player);
                        this.client.interactionManager.clickSlot(syncId, firstSlot, 0, SlotActionType.QUICK_MOVE, this.client.player);
                     } else {
                        for (int slot : slots) {
                           this.client.interactionManager.clickSlot(syncId, slot, 1, SlotActionType.QUICK_MOVE, this.client.player);
                           this.delayTicks = this.delay.getInt();
                           if (this.delay.getInt() != 0) {
                              return;
                           }
                        }
                     }

                     this.delayTicks = 20;
                     return;
                  }

                  this.selling = false;
                  this.delayTicks = 20;
               }

               this.client.player.closeHandledScreen();
               this.delayTicks = 10;
            }
         } else if (!(this.client.player.currentScreenHandler instanceof GenericContainerScreenHandler container)) {
            KeyBinding.onKeyPressed(Type.MOUSE.createFromCode(1));
            this.delayTicks = 20;
         } else if (container.getSlot(15).getStack().isOf(Items.LIME_STAINED_GLASS_PANE)) {
            this.client.interactionManager.clickSlot(this.client.player.currentScreenHandler.syncId, 15, 1, SlotActionType.QUICK_MOVE, this.client.player);
            this.delayTicks = 10;
         } else if (!this.client.player.currentScreenHandler.getSlot(48).getStack().isOf(Items.GOLD_INGOT)) {
            this.client.player.closeHandledScreen();
            this.delayTicks = 20;
         } else if (this.autoClear.isValue() && this.fillPercent(container) >= this.clearThreshold.getInt()) {
            this.client.interactionManager.clickSlot(this.client.player.currentScreenHandler.syncId, 48, 0, SlotActionType.PICKUP, this.client.player);
            this.confirmingClear = true;
            this.confirmClicks = 0;
            this.delayTicks = 5;
         } else if (this.client.player.currentScreenHandler.getSlot(45).getStack().isOf(Items.ARROW)) {
            this.client.interactionManager.clickSlot(this.client.player.currentScreenHandler.syncId, 45, 0, SlotActionType.PICKUP, this.client.player);
            this.delayTicks = 20;
         } else {
            boolean pageFull = true;
            int matching = 0;

            for (int slot = 0; slot < 45; slot++) {
               if (this.client.player.currentScreenHandler.getSlot(slot).getStack().isOf(this.item.getValue())) {
                  matching++;
               } else if (!this.client.player.currentScreenHandler.getSlot(slot).getStack().isEmpty()) {
                  pageFull = false;
                  break;
               }
            }

            if (matching != 45) {
               pageFull = false;
            }

            if (pageFull) {
               this.client.interactionManager.clickSlot(this.client.player.currentScreenHandler.syncId, 50, 1, SlotActionType.THROW, this.client.player);
               this.thrown = true;
               this.pagesDropped++;
               if (this.pagesDropped >= this.pageAmount.getInt()) {
                  this.client.player.closeHandledScreen();
                  this.delayTicks = 40;
               } else {
                  this.delayTicks = this.pageSwitchDelay.getInt() * 20;
               }
            } else if (this.thrown) {
               this.thrown = false;
               this.client.interactionManager.clickSlot(this.client.player.currentScreenHandler.syncId, 53, 0, SlotActionType.PICKUP, this.client.player);
               this.delayTicks = 20;
            } else {
               this.thrown = false;
               if (this.pagesDropped != 0) {
                  this.pagesDropped = 0;
                  this.selling = true;
                  this.delayTicks = 40;
                  return;
               }

               this.client.player.closeHandledScreen();
               this.delayTicks = 1200 * this.dropDelay.getInt();
            }
         }
      }
   }

   private int fillPercent(GenericContainerScreenHandler handler) {
      ItemStack stack = handler.getSlot(49).getStack();
      if (stack.isOf(Items.AIR)) {
         return -1;
      }

      TooltipContext tooltipContext = TooltipContext.create(this.client.world);

      for (Text line : stack.getTooltip(tooltipContext, this.client.player, TooltipType.BASIC)) {
         int percent = this.parsePercent(this.stripFormatting(line.getString()));
         if (percent >= 0) {
            return percent;
         }
      }

      return -1;
   }

   private String stripFormatting(String text) {
      return text == null ? "" : text.replaceAll("§[0-9a-fk-or]", "").replaceAll("\\u00A7[0-9a-fk-or]", "");
   }

   private int parsePercent(String text) {
      if (text == null) {
         return -1;
      }

      Matcher matcher = Pattern.compile("(\\d+)%").matcher(text);
      if (matcher.find()) {
         try {
            return Integer.parseInt(matcher.group(1));
         } catch (NumberFormatException ignored) {
            return -1;
         }
      } else {
         return -1;
      }
   }

   private boolean hasEnoughLeft(ItemStack stack) {
      TooltipContext tooltipContext = TooltipContext.create(this.client.world);

      for (Text line : stack.getTooltip(tooltipContext, this.client.player, TooltipType.BASIC)) {
         Matcher matcher = DELIVERED.matcher(this.stripFormatting(line.getString()));
         if (matcher.find()) {
            double delivered = NumberUtil.parseNumber(matcher.group(1));
            double total = NumberUtil.parseNumber(matcher.group(2));
            return total - delivered >= NumberUtil.parseNumber(this.minDeliveryLeft.getValue());
         }
      }

      return true;
   }

   private Item sellItem() {
      return this.item.getValue();
   }

   private String itemName() {
      Item item = this.sellItem();
      return item.equals(Items.BONE) ? "Bones" : item.getName().getString();
   }
}
