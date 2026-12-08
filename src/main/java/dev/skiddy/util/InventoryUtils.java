package dev.skiddy.util;

import dev.skiddy.SkiddyClient;
import dev.skiddy.mixin.ClientPlayerInteractionManagerAccessor;
import java.util.ArrayList;
import java.util.function.Predicate;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;

public class InventoryUtils {
   public static void selectSlot(int slot) {
      if (slot >= 0 && slot <= 8) {
         SkiddyClient.minecraftClient.player.getInventory().setSelectedSlot(slot);
         ((ClientPlayerInteractionManagerAccessor)SkiddyClient.minecraftClient.interactionManager).syncSlot();
      }
   }

   public static boolean selectStack(Predicate<ItemStack> predicate) {
      PlayerInventory inventory = SkiddyClient.minecraftClient.player.getInventory();

      for (int slot = 0; slot < 9; slot++) {
         ItemStack stack = inventory.getStack(slot);
         if (predicate.test(stack)) {
            inventory.setSelectedSlot(slot);
            return true;
         }
      }

      return false;
   }

   public static boolean selectItem(Predicate<Item> predicate) {
      PlayerInventory inventory = SkiddyClient.minecraftClient.player.getInventory();

      for (int slot = 0; slot < 9; slot++) {
         ItemStack stack = inventory.getStack(slot);
         if (predicate.test(stack.getItem())) {
            inventory.setSelectedSlot(slot);
            return true;
         }
      }

      return false;
   }

   public static boolean selectItem(Item item) {
      return selectItem(other -> isSame(item, other));
   }

   public static int countInChest(Item item) {
      ScreenHandler handler = SkiddyClient.minecraftClient.player.currentScreenHandler;
      if (handler instanceof GenericContainerScreenHandler chest) {
         int count = 0;
         int size = chest.getRows() * 9;

         for (int slot = 0; slot < size; slot++) {
            if (handler.getSlot(slot).getStack().getItem().equals(item)) {
               count++;
            }
         }

         return count;
      } else {
         return 0;
      }
   }

   public static ArrayList<Integer> findSlots(Item item, boolean includeHotbar) {
      ArrayList<Integer> slots = new ArrayList<>();

      for (int slot = includeHotbar ? 0 : 9; slot < 36; slot++) {
         if (SkiddyClient.minecraftClient.player.getInventory().getStack(slot).getItem() == item) {
            slots.add(slot);
         }
      }

      return slots;
   }

   public static void dropOne(Item item, InventoryScreen inventoryScreen, int minimum) {
      ArrayList<Integer> slots = findSlots(item, true);
      if (!slots.isEmpty() && slots.size() > minimum) {
         ClientPlayerInteractionManager interactionManager = SkiddyClient.minecraftClient.interactionManager;
         int syncId = inventoryScreen.getScreenHandler().syncId;
         int slot = slots.get(0) < 9 ? slots.get(0) + 36 : slots.get(0);
         interactionManager.clickSlot(syncId, slot, 1, SlotActionType.THROW, SkiddyClient.minecraftClient.player);
      }
   }

   private static boolean isSame(Item item, Item other) {
      return other == item;
   }
}
