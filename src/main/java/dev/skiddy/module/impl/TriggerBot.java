package dev.skiddy.module.impl;

import dev.skiddy.SkiddyClient;
import dev.skiddy.event.AttackEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.ItemSetting;
import dev.skiddy.setting.NumberRangeSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.WorldUtils;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.item.ShieldItem;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult.Type;
import org.lwjgl.glfw.GLFW;

public class TriggerBot extends Module {
   private BooleanSetting onLeftClick;
   private NumberRangeSetting hitDelay;
   private BooleanSetting checkShield;
   private BooleanSetting onlyCrit;
   private BooleanSetting whileAscending;
   private BooleanSetting allEntities;
   private BooleanSetting ignoreFriends;
   private BooleanSetting samePlayer;
   private BooleanSetting onlyItem;
   private ItemSetting item;
   private int delayTicks;
   private FriendsModule friendsModule;

   @Override
   public void init() {
      this.setModuleInfo(16, -1, ModuleCategory.COMBAT);
      this.onLeftClick = new BooleanSetting(128, false);
      this.hitDelay = new NumberRangeSetting(195, 0.0, 20.0, 1.0, 9.0, 11.0);
      this.checkShield = new BooleanSetting(232, false);
      this.onlyCrit = new BooleanSetting(228, false);
      this.whileAscending = new BooleanSetting(210, false);
      this.allEntities = new BooleanSetting(94, false);
      this.ignoreFriends = new BooleanSetting(41, true);
      this.samePlayer = new BooleanSetting(61, false);
      this.onlyItem = new BooleanSetting(51, false);
      this.item = new ItemSetting(171, Items.AIR);
      this.item.setVisibility(this.onlyItem::isValue);
      Setting[] settings = new Setting[]{
         this.onLeftClick,
         this.hitDelay,
         this.checkShield,
         this.whileAscending,
         this.samePlayer,
         this.onlyCrit,
         this.allEntities,
         this.ignoreFriends,
         this.onlyItem,
         this.item
      };
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      this.friendsModule = (FriendsModule)SkiddyClient.skiddyClient.moduleManager.getModule(FriendsModule.class);
      super.onEnable();
   }

   private boolean isHoldingItem() {
      return !this.onlyItem.isValue() ? true : this.client.player.getMainHandStack().getItem() == this.item.getValue();
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.delayTicks > 0) {
         this.delayTicks--;
      } else if (this.client.currentScreen == null) {
         if (this.client.player != null) {
            if (this.isHoldingItem()) {
               if (!this.onLeftClick.isValue() || GLFW.glfwGetMouseButton(this.client.getWindow().getHandle(), 0) == 1) {
                  if (!this.client.player.getOffHandStack().getItem().getComponents().contains(DataComponentTypes.FOOD)
                        && !this.client.player.getMainHandStack().getItem().getComponents().contains(DataComponentTypes.FOOD)
                        && !(this.client.player.getOffHandStack().getItem() instanceof ShieldItem)
                        && !(this.client.player.getMainHandStack().getItem() instanceof ShieldItem)
                     || GLFW.glfwGetMouseButton(this.client.getWindow().getHandle(), 1) != 1) {
                     if (!this.whileAscending.isValue()) {
                        if (!this.client.player.isOnGround()
                           && this.client.player.getVelocity().y > 0.0
                           && !this.client.player.isInFluid()
                           && !this.client.player.getBlockStateAtPos().getBlock().equals(Blocks.COBWEB)) {
                           return;
                        }

                        if (!this.client.player.isOnGround() && this.client.player.fallDistance <= 0.0) {
                           return;
                        }
                     }

                     if (this.client.crosshairTarget instanceof EntityHitResult entityHit) {
                        if (this.client.crosshairTarget.getType() == Type.ENTITY) {
                           Entity target = entityHit.getEntity();
                           if (this.client.player.getAttacking() == null || !this.samePlayer.isValue() || target == this.client.player.getAttacking()) {
                              if (!(target instanceof PlayerEntity) && !(target instanceof ZombieEntity)) {
                                 if (!this.allEntities.isValue()) {
                                    return;
                                 }

                                 if (target == null) {
                                    return;
                                 }
                              }

                              if (target instanceof PlayerEntity targetPlayer) {
                                 if (this.ignoreFriends.isValue() && this.friendsModule != null && this.friendsModule.isFriend(targetPlayer)) {
                                    return;
                                 }

                                 if (this.checkShield.isValue() && targetPlayer.isBlocking() && !WorldUtils.isFacingAway(targetPlayer)) {
                                    return;
                                 }
                              }

                              if (!this.onlyCrit.isValue() || !(this.client.player.fallDistance <= 0.0)) {
                                 WorldUtils.attack(target, true);
                                 this.delayTicks = this.hitDelay.randomInt();
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @Subscribe
   public void onAttack(AttackEvent event) {
      if (GLFW.glfwGetMouseButton(this.client.getWindow().getHandle(), 0) != 1) {
         event.cancel();
      }
   }
}
