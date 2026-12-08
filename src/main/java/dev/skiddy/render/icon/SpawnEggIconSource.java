package dev.skiddy.render.icon;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;

public class SpawnEggIconSource implements IconSource<Object> {
   private List<Object> entries;
   public final List<EntityType<?>> extraEntries;

   public SpawnEggIconSource(List<EntityType<?>> extraEntries) {
      this.extraEntries = extraEntries;
   }

   @Override
   public List<Object> getEntries() {
      if (this.entries == null) {
         ArrayList<Object> entries = new ArrayList<>(IconSources.allBlocks());
         entries.addAll(this.extraEntries);
         this.entries = entries;
      }

      return this.entries;
   }

   @Override
   public String getName(Object entry) {
      return entry instanceof EntityType<?> type ? type.getName().getString() : ((Block)entry).getName().getString();
   }

   @Override
   public ItemStack getIcon(Object entry) {
      return entry instanceof EntityType<?> type
         ? new ItemStack(type == EntityType.GLOW_ITEM_FRAME ? Items.GLOW_ITEM_FRAME : Items.ITEM_FRAME)
         : new ItemStack(((Block)entry).asItem());
   }

   @Override
   public String getId(Object entry) {
      return entry instanceof EntityType<?> type ? "entity/" + Registries.ENTITY_TYPE.getId(type) : Registries.BLOCK.getId((Block)entry).toString();
   }
}
