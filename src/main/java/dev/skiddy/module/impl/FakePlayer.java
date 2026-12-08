package dev.skiddy.module.impl;

import dev.skiddy.event.AttackEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.support.FakePlayerEntity;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.hit.EntityHitResult;

public class FakePlayer extends Module {
   private NumberSetting health;
   private BooleanSetting copyInventory;
   private BooleanSetting respawn;
   private FakePlayerEntity fakePlayerEntity;
   private boolean spawned;
   private static final String NO_WORLD_MESSAGE = "Join a world before enabling.";

   @Override
   public void init() {
      this.setModuleInfo(232, -1, ModuleCategory.MISC);
      this.health = new NumberSetting(197, 1.0, 20.0, 20.0, 1.0);
      this.copyInventory = new BooleanSetting(53, true);
      this.respawn = new BooleanSetting(66, true);
      Setting[] settings = new Setting[]{this.health, this.copyInventory, this.respawn};
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      if (this.client.player != null && this.client.world != null) {
         this.spawned = true;
         super.onEnable();
      } else {
         this.disableWithMessage("Join a world before enabling.");
      }
   }

   @Override
   public void onDisable() {
      this.despawn();
      this.spawned = false;
      super.onDisable();
   }

   private void spawn() {
      this.despawn();
      ClientPlayerEntity player = this.client.player;
      float health = this.health.getFloat();
      boolean flag = this.copyInventory.isValue();
      this.fakePlayerEntity = new FakePlayerEntity(player, health, flag);
      this.fakePlayerEntity.setId(-1337);
      this.fakePlayerEntity.spawn();
      this.spawned = false;
   }

   private void despawn() {
      if (this.fakePlayerEntity != null) {
         this.fakePlayerEntity.despawn();
         this.fakePlayerEntity = null;
      }
   }

   @Subscribe
   public void onAttack(AttackEvent event) {
      if (this.fakePlayerEntity != null && this.client.player != null) {
         if (this.client.crosshairTarget instanceof EntityHitResult entityHit) {
            if (entityHit.getEntity() == this.fakePlayerEntity) {
               this.fakePlayerEntity.hurtTime = 10;
               this.fakePlayerEntity.maxHurtTime = 10;
               float damage = this.client.player.getAttackCooldownProgress(0.5F) * 4.0F;
               float newHealth = this.fakePlayerEntity.getHealth() - damage;
               if (newHealth <= 0.0F) {
                  this.fakePlayerEntity.setHealth(this.health.getFloat());
               } else {
                  this.fakePlayerEntity.setHealth(newHealth);
               }
            }
         }
      }
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.player != null && this.client.world != null) {
         if (this.spawned || this.fakePlayerEntity != null && this.fakePlayerEntity.isRemoved() && this.respawn.isValue()) {
            this.spawn();
         }
      }
   }
}
