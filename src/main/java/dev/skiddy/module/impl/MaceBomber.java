package dev.skiddy.module.impl;

import dev.skiddy.SkiddyClient;
import dev.skiddy.event.HudRenderEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.MaceBomberState;
import dev.skiddy.module.impl.mode.MaceBomberTargetMode;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.setting.StringSetting;
import dev.skiddy.util.EnchantmentUtils;
import dev.skiddy.util.InventoryUtils;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil.Type;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class MaceBomber extends Module {
   private EnumSetting<MaceBomberTargetMode> targetPriority;
   private StringSetting targetName;
   private BooleanSetting ignoreFriends;
   private MaceBomberState state = MaceBomberState.IDLE;
   private PlayerEntity target = null;
   private Vec3d lastTargetPos = null;
   private Vec3d targetVelocity = Vec3d.ZERO;
   private int stateTicks = 0;
   private float targetYaw = 0.0F;
   private float targetPitch = 0.0F;
   private float rotationSpeed = 0.5F;
   private boolean rotating = false;
   private FriendsModule friendsModule;

   @Override
   public void init() {
      this.setModuleInfo(33, -1, ModuleCategory.COMBAT);
      this.targetPriority = new EnumSetting<>(84, MaceBomberTargetMode.Nearest, MaceBomberTargetMode.class);
      this.targetName = new StringSetting(30, "");
      this.ignoreFriends = new BooleanSetting(178, true);
      Setting[] settings = new Setting[]{this.targetPriority, this.targetName, this.ignoreFriends};
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      this.friendsModule = (FriendsModule)SkiddyClient.skiddyClient.moduleManager.getModule(FriendsModule.class);
      super.onEnable();
      this.reset();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.reset();
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.player != null && this.client.world != null) {
         if (this.client.currentScreen == null) {
            this.stateTicks++;
            switch (this.state) {
               case IDLE:
                  this.updateRotation();
                  break;
               case CIRCLING:
                  this.tickCircling();
                  break;
               case STRIKING:
                  this.tickFlying();
            }
         }
      }
   }

   @Subscribe
   public void onHudRender(HudRenderEvent event) {
      if (this.client.player != null && this.client.world != null) {
         if (this.rotating) {
            this.client.player.setYaw(this.lerpAngle(this.rotationSpeed, this.client.player.getYaw(), this.targetYaw));
            this.client.player.setPitch(this.lerpAngle(this.rotationSpeed, this.client.player.getPitch(), this.targetPitch));
         }
      }
   }

   private void updateRotation() {
      this.rotating = false;
      if (!this.client.player.isOnGround()) {
         if (this.client.player.isGliding()) {
            this.target = this.findTarget();
            if (this.target != null) {
               this.setState(MaceBomberState.CIRCLING);
            }
         }
      }
   }

   private void tickCircling() {
      if (this.client.player.isOnGround()) {
         this.reset();
      } else if (!this.client.player.isGliding()) {
         this.setState(MaceBomberState.STRIKING);
      } else {
         this.target = this.findTarget();
         if (this.target == null) {
            this.setState(MaceBomberState.IDLE);
         } else {
            this.trackTarget();
            Vec3d playerPos = this.client.player.getEntityPos();
            Vec3d targetPos = this.target.getEntityPos();
            Vec3d velocity = this.client.player.getVelocity();
            double heightAbove = playerPos.y - targetPos.y;
            double distance = this.horizontalDistance(playerPos, targetPos);
            double horizontalSpeed = velocity.horizontalLength();
            double fallTime = Math.sqrt(2.0 * Math.max(heightAbove, 1.0) / 0.08);
            Vec3d predictedSelf = new Vec3d(playerPos.x + velocity.x * fallTime * 0.7, targetPos.y, playerPos.z + velocity.z * fallTime * 0.7);
            Vec3d predictedTarget = targetPos.add(this.targetVelocity.x * fallTime, 0.0, this.targetVelocity.z * fallTime);
            double predictedDistance = this.horizontalDistance(predictedSelf, predictedTarget);
            double strikeRadius = this.getDataValue(0L) / 100.0;
            boolean inHeightWindow = heightAbove > 5.0 && heightAbove < 14.0;
            boolean closeEnough = predictedDistance < strikeRadius;
            if (closeEnough && inHeightWindow) {
               this.swapToChestplate();
               this.hasMace();
               this.setState(MaceBomberState.STRIKING);
            } else {
               boolean approach = distance > 15.0 || distance > 8.0 && horizontalSpeed < 0.5;
               float yaw;
               float pitch;
               if (approach) {
                  double lead = Math.min(horizontalSpeed > 0.2 ? distance / horizontalSpeed : 40.0, 50.0);
                  Vec3d aimPoint = targetPos.add(this.targetVelocity.x * lead, 0.0, this.targetVelocity.z * lead);
                  double dx = aimPoint.x - playerPos.x;
                  double dz = aimPoint.z - playerPos.z;
                  yaw = (float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
                  double aimDistance = this.horizontalDistance(playerPos, aimPoint);
                  if (aimDistance > 40.0) {
                     pitch = 20.0F;
                  } else if (aimDistance > 25.0) {
                     pitch = 30.0F;
                  } else if (aimDistance > 15.0) {
                     pitch = 40.0F;
                  } else {
                     pitch = 50.0F;
                  }
               } else {
                  yaw = (float)Math.toDegrees(Math.atan2(predictedTarget.z - predictedSelf.z, predictedTarget.x - predictedSelf.x)) - 90.0F;
                  if (horizontalSpeed > 1.0) {
                     pitch = 75.0F;
                  } else if (horizontalSpeed > 0.6) {
                     pitch = 65.0F;
                  } else if (horizontalSpeed > 0.3) {
                     pitch = 55.0F;
                  } else {
                     pitch = 45.0F;
                  }

                  if (predictedDistance > 8.0 && horizontalSpeed < 0.4) {
                     pitch = 35.0F;
                  }
               }

               this.rotationSpeed = (float)MathHelper.clamp(0.3 + horizontalSpeed * 0.2, 0.3, 0.6);
               this.targetYaw = yaw;
               this.targetPitch = pitch;
               this.rotating = true;
               if (this.stateTicks > 400) {
                  this.swapToChestplate();
                  this.setState(MaceBomberState.STRIKING);
               }
            }
         }
      }
   }

   private void tickFlying() {
      if (this.client.player.isGliding()) {
         this.swapToChestplate();
      }

      this.target = this.findTarget();
      this.hasMace();
      this.trackTarget();
      if (this.target != null && !this.target.isDead() && !this.target.isRemoved()) {
         Vec3d playerPos = this.client.player.getEntityPos();
         Vec3d targetPos = this.target.getEntityPos();
         Vec3d velocity = this.client.player.getVelocity();
         double heightAbove = playerPos.y - targetPos.y;
         double fallSpeed = Math.abs(velocity.y);
         if (fallSpeed < 0.5) {
            fallSpeed = 0.5;
         }

         double lead = Math.min(heightAbove / fallSpeed, 20.0);
         Vec3d aimPoint = targetPos.add(this.targetVelocity.x * lead, 0.0, this.targetVelocity.z * lead).add(0.0, this.target.getHeight() / 2.0F, 0.0);
         this.aimAt(aimPoint);
      }

      KeyBinding.onKeyPressed(Type.MOUSE.createFromCode(0));
      if (this.client.player.isOnGround()) {
         this.reset();
      }
   }

   private void aimAt(Vec3d point) {
      Vec3d delta = point.subtract(this.client.player.getEyePos());
      double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
      double distance = delta.length();
      float yaw = (float)Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0F;
      float pitch = (float)(-Math.toDegrees(Math.atan2(delta.y, horizontal)));
      float clampedPitch = MathHelper.clamp(pitch, -90.0F, 90.0F);
      this.rotationSpeed = distance < 5.0 ? 0.7F : 0.5F;
      this.targetYaw = yaw;
      this.targetPitch = clampedPitch;
      this.rotating = true;
   }

   private float lerpAngle(float speed, float current, float target) {
      return current + MathHelper.wrapDegrees(target - current) * speed;
   }

   private void swapToChestplate() {
      if (this.wearingElytra()) {
         int slot = this.chestplateSlot();
         if (slot != -1) {
            int previousSlot = this.client.player.getInventory().getSelectedSlot();
            this.client.player.getInventory().setSelectedSlot(slot);
            this.client.interactionManager.interactItem(this.client.player, Hand.MAIN_HAND);
            this.client.player.getInventory().setSelectedSlot(previousSlot);
         }
      }
   }

   private int chestplateSlot() {
      for (int slot = 0; slot < 9; slot++) {
         ItemStack stack = this.client.player.getInventory().getStack(slot);
         if (EnchantmentUtils.isChestArmor(stack.getItem())) {
            return slot;
         }
      }

      return -1;
   }

   private boolean wearingElytra() {
      return this.client.player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA);
   }

   private boolean hasMace() {
      return this.client.player.getMainHandStack().isOf(Items.MACE) ? true : InventoryUtils.selectItem(Items.MACE);
   }

   private void trackTarget() {
      if (this.target != null) {
         Vec3d position = this.target.getEntityPos();
         if (this.lastTargetPos != null) {
            this.targetVelocity = position.subtract(this.lastTargetPos);
         }

         this.lastTargetPos = position;
      }
   }

   private double horizontalDistance(Vec3d from, Vec3d to) {
      double dx = from.x - to.x;
      double dz = from.z - to.z;
      return Math.sqrt(dx * dx + dz * dz);
   }

   private PlayerEntity findTarget() {
      if (this.targetPriority.is(MaceBomberTargetMode.Named)) {
         return this.findNamedTarget();
      }

      List<AbstractClientPlayerEntity> candidates = this.client
         .world
         .getPlayers()
         .stream()
         .filter(player -> this.isOtherPlayer(player))
         .filter(player -> isAlive(player))
         .filter(player -> this.isNotFriend(player))
         .collect(Collectors.toList());
      if (candidates.isEmpty()) {
         return null;
      }

      return switch ((MaceBomberTargetMode)this.targetPriority.getValue()) {
         case Nearest -> (AbstractClientPlayerEntity)candidates.stream().min(Comparator.comparingDouble(this.client.player::distanceTo)).orElse(null);
         case Named -> null;
      };
   }

   private PlayerEntity findNamedTarget() {
      String name = this.targetName.getValue();
      return name != null && !name.isEmpty()
         ? this.client
            .world
            .getPlayers()
            .stream()
            .filter(player -> this.isOtherPlayer(player))
            .filter(player -> isAlive(player))
            .filter(player -> hasName(name, player))
            .filter(player -> this.isNotFriend(player))
            .findFirst()
            .orElse(null)
         : null;
   }

   private void setState(MaceBomberState state) {
      this.state = state;
      this.stateTicks = 0;
   }

   private void reset() {
      this.state = MaceBomberState.IDLE;
      this.target = null;
      this.lastTargetPos = null;
      this.targetVelocity = Vec3d.ZERO;
      this.stateTicks = 0;
      this.rotating = false;
   }

   private boolean isIgnoredFriend(PlayerEntity player) {
      if (!this.ignoreFriends.isValue()) {
         return false;
      } else if (this.friendsModule == null) {
         return false;
      } else {
         return !this.friendsModule.antiAttack.isValue() ? false : this.friendsModule.isFriend(player);
      }
   }

   private static boolean hasName(String name, AbstractClientPlayerEntity player) {
      return player.getName().getString().equalsIgnoreCase(name);
   }

   private boolean isNotFriend(AbstractClientPlayerEntity player) {
      return !this.isIgnoredFriend(player);
   }

   private static boolean isAlive(AbstractClientPlayerEntity player) {
      return !player.isDead() && !player.isRemoved();
   }

   private boolean isOtherPlayer(AbstractClientPlayerEntity player) {
      return player != this.client.player;
   }
}
