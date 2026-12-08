package dev.skiddy.render.icon;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;

public class EntityIconSource implements IconSource<EntityType<?>> {
   private List<EntityType<?>> entries;
   private final Map<EntityType<?>, Item> spawnEggs = new HashMap<>();

   @Override
   public List<EntityType<?>> getEntries() {
      if (this.entries == null) {
         ArrayList<EntityType<?>> entityTypes = new ArrayList<>();
         Registries.ITEM.forEach(item -> this.collectSpawnEgg(entityTypes, item));
         entityTypes.sort(Comparator.comparing(this::getName));
         this.entries = entityTypes;
      }

      return this.entries;
   }

   public String getName(EntityType<?> entityType) {
      return entityType.getName().getString();
   }

   public ItemStack getIcon(EntityType<?> entityType) {
      this.getEntries();
      Item egg = this.spawnEggs.get(entityType);
      return egg != null ? new ItemStack(egg) : ItemStack.EMPTY;
   }

   public String getId(EntityType<?> entityType) {
      return Registries.ENTITY_TYPE.getId(entityType).toString();
   }

   private void collectSpawnEgg(List<EntityType<?>> entityTypes, Item item) {
      if (item instanceof SpawnEggItem spawnEgg) {
         EntityType<?> entityType = spawnEgg.getEntityType(item.getDefaultStack());
         if (entityType != null) {
            this.spawnEggs.put(entityType, item);
            entityTypes.add(entityType);
         }
      }
   }
}
