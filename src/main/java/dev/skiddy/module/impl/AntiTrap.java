package dev.skiddy.module.impl;

import dev.skiddy.event.EntitySpawnEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.Setting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.Entity.RemovalReason;

public class AntiTrap extends Module {
   @Override
   public void init() {
      this.setModuleInfo(52, -1, ModuleCategory.DONUT);
      this.addSettings(new Setting[0]);
   }

   @Override
   public void onEnable() {
      super.onEnable();
      if (this.client.player != null) {
         this.clearLoaded();
      }
   }

   @Subscribe
   public void onEntitySpawn(EntitySpawnEvent event) {
      EntityType<?> type = event.packet.getEntityType();
      if (this.isTrap(type)) {
         event.cancel();
      }
   }

   private void clearLoaded() {
      ClientWorld world = this.client.world;
      if (world != null) {
         ArrayList<Entity> traps = new ArrayList<>();
         world.getEntities().forEach(entity -> this.collectTrap(traps, entity));
         traps.forEach(entity -> discard(entity));
      }
   }

   private boolean isTrap(EntityType<?> type) {
      return type != null && (type.equals(EntityType.ARMOR_STAND) || type.equals(EntityType.CHEST_MINECART));
   }

   private static void discard(Entity entity) {
      if (!entity.isRemoved()) {
         entity.remove(RemovalReason.DISCARDED);
      }
   }

   private void collectTrap(List<Entity> list, Entity entity) {
      if (entity != null && this.isTrap(entity.getType())) {
         list.add(entity);
      }
   }
}
