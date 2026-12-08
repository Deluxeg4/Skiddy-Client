package dev.skiddy.module.impl;

import dev.skiddy.event.ItemUseEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.KeybindSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.KeyUtils;
import dev.skiddy.util.WorldUtils;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.explosion.ExplosionImpl;

public class AutoCrystal extends Module {
   private KeybindSetting activateKey;
   private BooleanSetting stopOnKill;
   private BooleanSetting fakePunch;
   private BooleanSetting damageTick;
   private NumberSetting placeDelay;
   private NumberSetting breakDelay;
   public boolean active;
   private int placeCooldown;
   private int breakCooldown;

   @Override
   public void init() {
      this.setModuleInfo(234, -1, ModuleCategory.COMBAT);
      this.activateKey = new KeybindSetting(140, 1, false);
      this.stopOnKill = new BooleanSetting(193, false);
      this.fakePunch = new BooleanSetting(77, false);
      this.damageTick = new BooleanSetting(41, false);
      this.placeDelay = new NumberSetting(0, 0.0, 20.0, 0.0, 1.0);
      this.breakDelay = new NumberSetting(132, 0.0, 20.0, 0.0, 1.0);
      Setting[] settings = new Setting[]{this.stopOnKill, this.fakePunch, this.damageTick, this.activateKey, this.placeDelay, this.breakDelay};
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      this.resetCooldowns();
      super.onEnable();
   }

   private void resetCooldowns() {
      this.placeCooldown = 0;
      this.breakCooldown = 0;
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.currentScreen == null) {
         if (!this.stopOnKill.isValue() || !WorldUtils.isEnemyNearby()) {
            this.tickCooldowns();
            if (!this.client.player.isUsingItem()) {
               if (this.isActivated()) {
                  if (this.client.player.getMainHandStack().getItem() == Items.END_CRYSTAL) {
                     this.step();
                  }
               }
            }
         }
      }
   }

   private void tickCooldowns() {
      if (this.placeCooldown > 0) {
         this.placeCooldown--;
      }

      if (this.breakCooldown > 0) {
         this.breakCooldown--;
      }
   }

   private boolean isActivated() {
      int keyCode = this.activateKey.getKey();
      if (keyCode == -1) {
         return true;
      }

      if (KeyUtils.isKeyDown(keyCode)) {
         return true;
      }

      this.resetCooldowns();
      return false;
   }

   private void step() {
      HitResult hit = this.client.crosshairTarget;
      if (hit instanceof BlockHitResult) {
         this.handleHit((BlockHitResult)hit);
      } else {
         hit = this.client.crosshairTarget;
         if (hit instanceof EntityHitResult) {
            this.breakCrystal((EntityHitResult)hit);
         }
      }
   }

   private void handleHit(BlockHitResult hit) {
      if (hit.getType() == Type.MISS) {
         this.fakePunch();
      } else if (hit.getType() == Type.BLOCK) {
         BlockPos pos = hit.getBlockPos();
         Block block = this.client.world.getBlockState(pos).getBlock();
         boolean onBase = block == Blocks.OBSIDIAN || block == Blocks.BEDROCK;
         if (this.placeCooldown == 0 && onBase && this.canPlaceCrystal(pos)) {
            WorldUtils.interactBlock(hit, true);
            this.placeCooldown = this.placeDelay.getInt();
         }

         if (this.fakePunch.isValue()) {
            if (this.breakCooldown == 0) {
               if (!onBase) {
                  this.client.interactionManager.attackBlock(pos, hit.getSide());
                  this.client.player.swingHand(Hand.MAIN_HAND);
                  this.client.world.spawnBlockBreakingParticle(pos, hit.getSide());
                  this.client.interactionManager.updateBlockBreakingProgress(pos, hit.getSide());
                  this.breakCooldown = this.breakDelay.getInt();
               }
            }
         }
      }
   }

   private void fakePunch() {
      if (this.fakePunch.isValue()) {
         if (this.breakCooldown <= 0) {
            this.client.player.resetTicksSinceLastAttack();
            this.client.player.swingHand(Hand.MAIN_HAND);
            this.breakCooldown = this.breakDelay.getInt();
         }
      }
   }

   private void breakCrystal(EntityHitResult hit) {
      if (this.breakCooldown <= 0) {
         Entity entity = hit.getEntity();
         if (this.fakePunch.isValue() || entity instanceof EndCrystalEntity || entity instanceof SlimeEntity) {
            if (!this.damageTick.isValue() || !(entity instanceof EndCrystalEntity) || this.canDamage((EndCrystalEntity)entity)) {
               this.client.interactionManager.attackEntity(this.client.player, entity);
               this.client.player.swingHand(Hand.MAIN_HAND);
               this.breakCooldown = this.breakDelay.getInt();
            }
         }
      }
   }

   private boolean canDamage(EndCrystalEntity crystal) {
      double range = this.getDataValue(0L);

      for (PlayerEntity player : this.client.world.getPlayers()) {
         if (player != this.client.player
            && player.isAlive()
            && !player.isSpectator()
            && player.hurtTime <= 0
            && !(player.squaredDistanceTo(crystal) > range)
            && ExplosionImpl.calculateReceivedDamage(crystal.getEntityPos(), player) > 0.0F) {
            return true;
         }
      }

      return false;
   }

   @Subscribe
   public void onItemUsePre(ItemUseEvent event) {
      if (this.client.player.getMainHandStack().getItem() == Items.END_CRYSTAL) {
         if (this.client.crosshairTarget instanceof BlockHitResult blockHit) {
            if (blockHit.getType() == Type.BLOCK) {
               BlockPos pos = blockHit.getBlockPos();
               if (WorldUtils.isBlock(pos, Blocks.OBSIDIAN) || WorldUtils.isBlock(pos, Blocks.BEDROCK)) {
                  event.cancel();
               }
            }
         }
      }
   }

   private boolean canPlaceCrystal(BlockPos pos) {
      BlockPos above = pos.up();
      if (!this.client.world.isAir(above)) {
         return false;
      }

      double x = above.getX();
      double y = above.getY();
      double z = above.getZ();
      Box space = new Box(x, y, z, x + 1.0, y + 2.0, z + 1.0);
      return this.client.world.getOtherEntities(null, space).isEmpty();
   }
}
