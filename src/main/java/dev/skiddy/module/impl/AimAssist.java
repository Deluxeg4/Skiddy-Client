package dev.skiddy.module.impl;

import dev.skiddy.SkiddyClient;
import dev.skiddy.event.HudRenderEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.AimTargetPart;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.ItemSetting;
import dev.skiddy.setting.NumberRangeSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;
import org.lwjgl.glfw.GLFW;

public class AimAssist extends Module {
   private BooleanSetting onlySlot;
   private NumberSetting slot;
   private BooleanSetting onlyItem;
   private ItemSetting item;
   private BooleanSetting onLeftClick;
   private EnumSetting<AimTargetPart> aimAt;
   private BooleanSetting stopAtTargetVert;
   private BooleanSetting stopAtTargetHoriz;
   private NumberSetting radius;
   private NumberSetting fov;
   private NumberRangeSetting verticalSpeed;
   private NumberRangeSetting horizontalSpeed;
   private BooleanSetting onlyInFov;
   private BooleanSetting onlyIfExposed;
   private BooleanSetting ignoreFriends;
   private BooleanSetting horizontal;
   private BooleanSetting vertical;
   private float verticalSpeedFactor;
   private float horizontalSpeedFactor;
   private FriendsModule friendsModule;

   @Override
   public void init() {
      this.setModuleInfo(237, -1, ModuleCategory.COMBAT);
      this.onlySlot = new BooleanSetting(139, false);
      this.slot = new NumberSetting(131, 1.0, 9.0, 1.0, 1.0);
      this.onlyItem = new BooleanSetting(189, false);
      this.item = new ItemSetting(25, Items.DIAMOND_SWORD);
      this.onLeftClick = new BooleanSetting(178, false);
      this.aimAt = new EnumSetting<>(235, AimTargetPart.Chest, AimTargetPart.class);
      this.stopAtTargetVert = new BooleanSetting(228, true);
      this.stopAtTargetHoriz = new BooleanSetting(177, false);
      this.radius = new NumberSetting(151, 0.1, 64.0, 32.0, 0.1);
      this.fov = new NumberSetting(41, 5.0, 360.0, 180.0, 1.0);
      this.verticalSpeed = new NumberRangeSetting(220, 0.0, 10.0, 0.1, 2.0, 4.0);
      this.horizontalSpeed = new NumberRangeSetting(129, 0.0, 10.0, 0.1, 2.0, 4.0);
      this.onlyInFov = new BooleanSetting(198, false);
      this.onlyIfExposed = new BooleanSetting(66, false);
      this.ignoreFriends = new BooleanSetting(138, true);
      this.horizontal = new BooleanSetting(231, true);
      this.vertical = new BooleanSetting(199, true);
      this.slot.setVisibility(this.onlySlot::isValue);
      this.item.setVisibility(this.onlyItem::isValue);
      Setting[] settings = new Setting[]{
         this.onlySlot,
         this.slot,
         this.onlyItem,
         this.item,
         this.onLeftClick,
         this.aimAt,
         this.stopAtTargetVert,
         this.stopAtTargetHoriz,
         this.radius,
         this.fov,
         this.onlyInFov,
         this.onlyIfExposed,
         this.ignoreFriends,
         this.verticalSpeed,
         this.horizontalSpeed,
         this.horizontal,
         this.vertical
      };
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      this.verticalSpeedFactor = this.verticalSpeed.randomFloat();
      this.horizontalSpeedFactor = this.horizontalSpeed.randomFloat();
      this.friendsModule = (FriendsModule)SkiddyClient.skiddyClient.moduleManager.getModule(FriendsModule.class);
      super.onEnable();
   }

   @Subscribe
   public void onHudRender(HudRenderEvent event) {
      if (this.client.player != null && this.client.currentScreen == null) {
         if (!this.onlySlot.isValue() || this.client.player.getInventory().getSelectedSlot() == this.slot.getInt() - 1) {
            if (!this.onlyItem.isValue() || this.client.player.getMainHandStack().getItem() == this.item.getValue()) {
               if (!this.onLeftClick.isValue() || GLFW.glfwGetMouseButton(this.client.getWindow().getHandle(), 0) == 1) {
                  PlayerEntity target = this.findTarget();
                  if (target != null) {
                     Vec3d aimPos = target.getEntityPos();
                     if (this.aimAt.getValue() == AimTargetPart.Head) {
                        aimPos = aimPos.add(0.0, 1.62, 0.0);
                     } else if (this.aimAt.getValue() == AimTargetPart.Chest) {
                        aimPos = aimPos.add(0.0, 1.0, 0.0);
                     } else if (this.aimAt.getValue() == AimTargetPart.Legs) {
                        aimPos = aimPos.add(0.0, 0.5, 0.0);
                     }

                     float[] rotations = this.rotationsTo(aimPos);
                     double angle = this.angleDistanceTo(rotations[0], rotations[1]);
                     if (!(angle > (double)this.fov.getInt() / this.getDataValue(Long.MAX_VALUE))) {
                        float yawSpeed = this.horizontalSpeedFactor / 50.0F;
                        float pitchSpeed = this.verticalSpeedFactor / 50.0F;
                        float newYaw = this.interpolateAngle(yawSpeed, this.client.player.getYaw(), rotations[0]);
                        float newPitch = this.interpolateAngle(pitchSpeed, this.client.player.getPitch(), rotations[1]);
                        if (this.horizontal.isValue() && (!this.stopAtTargetHoriz.isValue() || !this.isCrosshairOn(target))) {
                           this.client.player.setYaw(newYaw);
                        }

                        if (this.vertical.isValue() && (!this.stopAtTargetVert.isValue() || !this.isCrosshairOn(target))) {
                           this.client.player.setPitch(newPitch);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private PlayerEntity findTarget() {
      PlayerEntity best = null;
      double bestDistance = this.radius.getFloat();

      for (PlayerEntity player : this.client.world.getPlayers()) {
         if (player != this.client.player
            && !player.isDead()
            && !(player.getHealth() <= 0.0F)
            && (!this.ignoreFriends.isValue() || this.friendsModule == null || !this.friendsModule.isFriend(player))) {
            double distance = this.client.player.distanceTo(player);
            if (!(distance > this.radius.getFloat())) {
               if (this.onlyInFov.isValue()) {
                  Vec3d chest = player.getEntityPos().add(0.0, 1.0, 0.0);
                  float[] rotations = this.rotationsTo(chest);
                  double angle = this.angleDistanceTo(rotations[0], rotations[1]);
                  if (angle > this.fov.getInt() / 2.0) {
                     continue;
                  }
               }

               if ((!this.onlyIfExposed.isValue() || this.isExposed(player)) && distance < bestDistance) {
                  bestDistance = distance;
                  best = player;
               }
            }
         }
      }

      return best;
   }

   private float[] rotationsTo(Vec3d target) {
      Vec3d eyes = this.client.player.getEyePos();
      double dx = target.x - eyes.x;
      double dy = target.y - eyes.y;
      double dz = target.z - eyes.z;
      double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, horizontalDistance)));
      return new float[]{yaw, pitch};
   }

   private double angleDistanceTo(float yaw, float pitch) {
      float yawDifference = MathHelper.wrapDegrees(yaw - this.client.player.getYaw());
      float pitchDifference = pitch - this.client.player.getPitch();
      return Math.sqrt(yawDifference * yawDifference + pitchDifference * pitchDifference);
   }

   private boolean isCrosshairOn(PlayerEntity target) {
      HitResult hit = this.client.crosshairTarget;
      return hit instanceof EntityHitResult ? ((EntityHitResult)hit).getEntity() == target : false;
   }

   private boolean isExposed(PlayerEntity target) {
      Vec3d eyes = this.client.player.getEyePos();
      Vec3d targetEyes = target.getEyePos();
      Vec3d targetChest = target.getEntityPos().add(0.0, 1.0, 0.0);
      Vec3d targetFeet = target.getEntityPos();
      return this.canSee(eyes, targetEyes) || this.canSee(eyes, targetChest) || this.canSee(eyes, targetFeet);
   }

   private boolean canSee(Vec3d from, Vec3d to) {
      return this.client.world.raycast(new RaycastContext(from, to, ShapeType.COLLIDER, FluidHandling.NONE, this.client.player)).getType() == Type.MISS;
   }

   public float interpolateAngle(float speed, float current, float target) {
      return current + MathHelper.wrapDegrees(target - current) * speed;
   }
}
