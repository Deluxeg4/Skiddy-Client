package dev.skiddy.render.icon;

import dev.skiddy.util.OreEntry;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;

public class IconSources {
   private IconSources() {
   }

   public static IconSource<Block> blocks() {
      return blocks(null);
   }

   public static IconSource<Block> blocks(List<Block> defaults) {
      Supplier<List<Block>> entries = defaults != null ? () -> fixed(defaults) : IconSources::allBlocks;
      return new RegistryIconSource<>(Registries.BLOCK, entries, IconSources::blockName, IconSources::blockIcon);
   }

   public static IconSource<Object> blocksAndItemFrames() {
      List<EntityType<?>> types = List.of(EntityType.ITEM_FRAME, EntityType.GLOW_ITEM_FRAME);
      return new SpawnEggIconSource(types);
   }

   public static IconSource<Item> items() {
      return items(null);
   }

   public static IconSource<Item> items(List<Item> defaults) {
      Supplier<List<Item>> entries = defaults != null ? () -> fixed(defaults) : IconSources::allItems;
      return new RegistryIconSource<>(Registries.ITEM, entries, IconSources::itemName, ItemStack::new);
   }

   public static IconSource<EntityType<?>> entities() {
      return new EntityIconSource();
   }

   public static IconSource<OreEntry> ores() {
      return new OreIconSource();
   }

   public static List<Block> allBlocks() {
      ArrayList<Block> blocks = new ArrayList<>();
      Registries.BLOCK.forEach(block -> addIfPlaceable(blocks, block));
      return blocks;
   }

   private static void addIfPlaceable(List<Block> blocks, Block block) {
      if (block != Blocks.AIR
         && block != Blocks.CAVE_AIR
         && block != Blocks.VOID_AIR
         && block != Blocks.BARRIER
         && block != Blocks.STRUCTURE_VOID
         && block != Blocks.LIGHT) {
         if (!block.getDefaultState().isAir()) {
            try {
               if (block.asItem() != null && block.asItem().getDefaultStack().getItem() != Items.AIR) {
                  blocks.add(block);
               }
            } catch (Exception var3) {
            }
         }
      }
   }

   private static String itemName(Item item) {
      return item.getName().getString();
   }

   private static List<Item> allItems() {
      ArrayList<Item> items = new ArrayList<>();
      Registries.ITEM.forEach(item -> addIfNotAir(items, item));
      return items;
   }

   private static void addIfNotAir(List<Item> items, Item item) {
      if (item != Items.AIR) {
         items.add(item);
      }
   }

   private static ItemStack blockIcon(Block block) {
      return new ItemStack(block.asItem());
   }

   private static String blockName(Block block) {
      return block.getName().getString();
   }

   private static <T> List<T> fixed(List<T> list) {
      return list;
   }
}
