package dev.skiddy.module.impl;

import dev.skiddy.animation.EasingMode;
import dev.skiddy.event.HudRenderEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldJoinEvent;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.CameraMode;
import dev.skiddy.module.impl.mode.FreeLookPerspective;
import dev.skiddy.module.impl.support.CameraModeState;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.KeyUtils;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

public class FreeLook extends Module {
   private static FreeLook freeLook;
   public EnumSetting<FreeLookPerspective> mode;
   public NumberSetting sensitivity;
   public EnumSetting<EasingMode> arrowLerp;
   public BooleanSetting lookThroughWalls;
   public BooleanSetting arrowKeys;
   public NumberSetting arrowSpeed;
   public BooleanSetting invertKeyLogic;
   public BooleanSetting holdMode;
   public float yaw;
   public float pitch;
   private float targetYaw;
   private float targetPitch;
   private float playerTargetYaw;
   private float playerTargetPitch;
   private static final String NO_WORLD_MESSAGE = "Join a world before enabling.";

   public static FreeLook getFreeLook() {
      return freeLook;
   }

   @Override
   public void init() {
      freeLook = this;
      this.setModuleInfo(107, -1, ModuleCategory.RENDER);
      this.mode = new EnumSetting<>(106, FreeLookPerspective.Camera, FreeLookPerspective.class);
      this.sensitivity = new NumberSetting(167, 1.0, 10.0, 3.0, 1.0);
      this.arrowLerp = new EnumSetting<>(9, EasingMode.Normal, EasingMode.class);
      this.lookThroughWalls = new BooleanSetting(197, false);
      this.arrowKeys = new BooleanSetting(14, false);
      this.arrowSpeed = new NumberSetting(238, 1.0, 10.0, 1.0, 1.0);
      this.invertKeyLogic = new BooleanSetting(37, false);
      this.holdMode = new BooleanSetting(51, true);
      this.lookThroughWalls.onChanged(() -> this.updateCameraMode());
      this.arrowSpeed.setVisibility(this.arrowKeys::isValue);
      this.arrowLerp.setVisibility(this.arrowKeys::isValue);
      this.invertKeyLogic.setVisibility(this.arrowKeys::isValue);
      Setting[] settings = new Setting[]{
         this.mode, this.holdMode, this.sensitivity, this.lookThroughWalls, this.arrowKeys, this.arrowSpeed, this.arrowLerp, this.invertKeyLogic
      };
      this.addSettings(settings);
   }

   @Override
   public boolean isHoldMode() {
      return this.holdMode.isValue();
   }

   @Subscribe
   public void onWorldJoin(WorldJoinEvent event) {
      this.setEnabled(false);
   }

   public static double easeOut(double from, double to, float progress) {
      double overshoot = 1.70158;
      double scaledOvershoot = 2.70158;
      double eased = 1.0 - Math.pow(1.0 - progress, 3.0);
      return from + MathHelper.wrapDegrees(to - from) * (1.0 + scaledOvershoot * Math.pow(eased - 1.0, 3.0) + overshoot * Math.pow(eased - 1.0, 2.0));
   }

   @Override
   public void onEnable() {
      if (this.client.options != null && this.client.player != null && this.client.world != null) {
         this.updateCameraMode();
         Freecam freecam = Freecam.getFreecam();
         if (freecam != null && freecam.isEnabled()) {
            freecam.setEnabled(false);
         }

         this.yaw = this.client.player.getYaw();
         this.pitch = this.client.player.getPitch();
         this.targetYaw = this.yaw;
         this.targetPitch = this.pitch;
         this.playerTargetYaw = this.yaw;
         this.playerTargetPitch = this.pitch;
         if (this.client.options.getPerspective() != Perspective.THIRD_PERSON_BACK) {
            this.client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
         }
      } else {
         this.disableWithMessage("Join a world before enabling.");
      }
   }

   @Override
   public void onDisable() {
      CameraModeState.setActive(CameraMode.FREE_LOOK, false);
      if (this.client.options != null) {
         if (this.client.options.getPerspective() != Perspective.FIRST_PERSON) {
            this.client.options.setPerspective(Perspective.FIRST_PERSON);
         }
      }
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.lookThroughWalls.isValue()) {
         if (this.client.getCameraEntity() != null) {
            if (this.client.getCameraEntity().isInsideWall()) {
               this.client.getCameraEntity().noClip = true;
            }
         }
      }
   }

   private void updateCameraMode() {
      CameraMode feature = CameraMode.FREE_LOOK;
      boolean active = this.isEnabled() && this.lookThroughWalls.isValue();
      CameraModeState.setActive(feature, active);
   }

   @Subscribe
   public void onHudRender(HudRenderEvent event) {
      if (this.arrowKeys.isValue()) {
         float step = this.arrowSpeed.getFloat() * 0.5F;
         float speed = 0.15F;
         label96:
         switch ((FreeLookPerspective)this.mode.getValue()) {
            case Player:
               if (this.invertKeyLogic.isValue()) {
                  if (KeyUtils.isKeyDown(263)) {
                     this.targetYaw -= step;
                  }

                  if (KeyUtils.isKeyDown(262)) {
                     this.targetYaw += step;
                  }

                  if (KeyUtils.isKeyDown(265)) {
                     this.targetPitch -= step;
                  }

                  if (KeyUtils.isKeyDown(264)) {
                     this.targetPitch += step;
                  }
               } else {
                  if (KeyUtils.isKeyDown(263)) {
                     this.targetYaw += step;
                  }

                  if (KeyUtils.isKeyDown(262)) {
                     this.targetYaw -= step;
                  }

                  if (KeyUtils.isKeyDown(265)) {
                     this.targetPitch += step;
                  }

                  if (KeyUtils.isKeyDown(264)) {
                     this.targetPitch -= step;
                  }
               }

               switch ((EasingMode)this.arrowLerp.getValue()) {
                  case Normal:
                     this.yaw = this.lerpAngle(speed, this.yaw, this.targetYaw);
                     this.pitch = this.lerpAngle(speed, this.pitch, this.targetPitch);
                     break label96;
                  case Smoothstep:
                     this.yaw = (float)this.smoothStep(speed, this.yaw, this.targetYaw);
                     this.pitch = (float)this.smoothStep(speed, this.pitch, this.targetPitch);
                     break label96;
                  case EaseOut:
                     this.yaw = (float)easeOut(this.yaw, this.targetYaw, speed);
                     this.pitch = (float)easeOut(this.pitch, this.targetPitch, speed);
                  default:
                     break label96;
               }
            case Camera:
               assert this.client.player != null;
               if (this.invertKeyLogic.isValue()) {
                  if (KeyUtils.isKeyDown(263)) {
                     this.playerTargetYaw -= step;
                  }

                  if (KeyUtils.isKeyDown(262)) {
                     this.playerTargetYaw += step;
                  }

                  if (KeyUtils.isKeyDown(265)) {
                     this.playerTargetPitch -= step;
                  }

                  if (KeyUtils.isKeyDown(264)) {
                     this.playerTargetPitch += step;
                  }
               } else {
                  if (KeyUtils.isKeyDown(263)) {
                     this.playerTargetYaw += step;
                  }

                  if (KeyUtils.isKeyDown(262)) {
                     this.playerTargetYaw -= step;
                  }

                  if (KeyUtils.isKeyDown(265)) {
                     this.playerTargetPitch += step;
                  }

                  if (KeyUtils.isKeyDown(264)) {
                     this.playerTargetPitch -= step;
                  }
               }

               switch ((EasingMode)this.arrowLerp.getValue()) {
                  case Normal: {
                     float newYaw = this.lerpAngle(speed, this.client.player.getYaw(), this.playerTargetYaw);
                     float newPitch = this.lerpAngle(speed, this.client.player.getPitch(), this.playerTargetPitch);
                     this.client.player.setYaw(newYaw);
                     this.client.player.setPitch(newPitch);
                     break;
                  }
                  case Smoothstep: {
                     float newYaw = (float)this.smoothStep(speed, this.client.player.getYaw(), this.playerTargetYaw);
                     float newPitch = (float)this.smoothStep(speed, this.client.player.getPitch(), this.playerTargetPitch);
                     this.client.player.setYaw(newYaw);
                     this.client.player.setPitch(newPitch);
                     break;
                  }
                  case EaseOut: {
                     float newYaw = (float)easeOut(this.client.player.getYaw(), this.playerTargetYaw, speed);
                     float newPitch = (float)easeOut(this.client.player.getPitch(), this.playerTargetPitch, speed);
                     this.client.player.setYaw(newYaw);
                     this.client.player.setPitch(newPitch);
                  }
               }
         }
      }

      this.targetPitch = MathHelper.clamp(this.targetPitch, -90.0F, 90.0F);
      this.pitch = MathHelper.clamp(this.pitch, -90.0F, 90.0F);
      this.playerTargetPitch = MathHelper.clamp(this.playerTargetPitch, -90.0F, 90.0F);
      if (this.client.player != null) {
         this.client.player.setPitch(MathHelper.clamp(this.client.player.getPitch(), -90.0F, 90.0F));
      }
   }

   public float lerpAngle(float speed, float from, float to) {
      return from + MathHelper.wrapDegrees(to - from) * speed;
   }

   public double smoothStep(double progress, double from, double to) {
      double t = Math.max(0.0, Math.min(1.0, progress));
      return from + MathHelper.wrapDegrees(to - from) * (t * t * (3.0 - 2.0 * t));
   }

   public static void modifyRotation(Args args) {
      FreeLook freeLook = getFreeLook();
      if (freeLook.isEnabled()) {
         args.set(0, freeLook.yaw);
         args.set(1, freeLook.pitch);
      }
   }

   public static void onClipToSpace(float value, CallbackInfoReturnable<Float> cir) {
      FreeLook freeLook = getFreeLook();
      if (freeLook.isEnabled() && freeLook.lookThroughWalls.isValue()) {
         cir.setReturnValue(value);
      }
   }

   public static void onChangeLookDirection(ClientPlayerEntity player, double cursorDeltaX, double cursorDeltaY) {
      FreeLook freeLook = getFreeLook();
      if (freeLook == null || !freeLook.isEnabled()) {
         player.changeLookDirection(cursorDeltaX, cursorDeltaY);
      } else if (!freeLook.mode.is(FreeLookPerspective.Camera)) {
         player.changeLookDirection(cursorDeltaX, cursorDeltaY);
      } else {
         freeLook.yaw = freeLook.yaw + (float)(cursorDeltaX / (10.0 / freeLook.sensitivity.getValue()));
         freeLook.pitch = freeLook.pitch + (float)(cursorDeltaY / (10.0 / freeLook.sensitivity.getValue()));
         if (Math.abs(freeLook.pitch) > 90.0F) {
            freeLook.pitch = freeLook.pitch > 0.0F ? 90.0F : -90.0F;
         }
      }
   }
}
