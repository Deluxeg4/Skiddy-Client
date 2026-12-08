package dev.skiddy.util;

import it.unimi.dsi.fastutil.objects.Object2IntArrayMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;

public class EnchantmentUtils {
   public static boolean hasEnchantment(ItemStack stack, RegistryKey<Enchantment> enchantment) {
      if (stack.isEmpty()) {
         return false;
      }

      Object2IntArrayMap<RegistryEntry<Enchantment>> enchantments = new Object2IntArrayMap<>();
      collectEnchantments(stack, enchantments);
      return containsEnchantment(enchantments, enchantment);
   }

   public static boolean hasEnchantmentLevel(ItemStack stack, RegistryKey<Enchantment> enchantment, int level) {
      if (stack.isEmpty()) {
         return false;
      }

      Object2IntArrayMap<RegistryEntry<Enchantment>> enchantments = new Object2IntArrayMap<>();
      collectEnchantments(stack, enchantments);

      for (Entry<RegistryEntry<Enchantment>> entry : enchantments.object2IntEntrySet()) {
         if (entry.getKey().matchesKey(enchantment) && entry.getIntValue() == level) {
            return true;
         }
      }

      return false;
   }

   private static boolean containsEnchantment(Object2IntMap<RegistryEntry<Enchantment>> enchantments, RegistryKey<Enchantment> enchantment) {
      for (RegistryEntry<Enchantment> entry : enchantments.keySet()) {
         if (entry.matchesKey(enchantment)) {
            return true;
         }
      }

      return false;
   }

   public static void collectEnchantments(ItemStack stack, Object2IntMap<RegistryEntry<Enchantment>> enchantments) {
      enchantments.clear();
      if (!stack.isEmpty()) {
         for (Entry<RegistryEntry<Enchantment>> entry : stack.getItem() == Items.ENCHANTED_BOOK
            ? stack.get(DataComponentTypes.STORED_ENCHANTMENTS).getEnchantmentEntries()
            : stack.getEnchantments().getEnchantmentEntries()) {
            enchantments.put(entry.getKey(), entry.getIntValue());
         }
      }
   }

   public static boolean isChestArmor(Item item) {
      ItemStack stack = item.getDefaultStack();
      EquippableComponent equippable = stack.get(DataComponentTypes.EQUIPPABLE);
      return equippable != null && equippable.slot() == EquipmentSlot.CHEST && !item.equals(Items.ELYTRA);
   }
}
