package dev.skiddy.module.impl;

import dev.skiddy.SkiddyClient;
import dev.skiddy.event.KeyInputEvent;
import dev.skiddy.event.MouseButtonEvent;
import dev.skiddy.event.MouseScrollEvent;
import dev.skiddy.event.ScreenOpenEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.CameraMode;
import dev.skiddy.module.impl.support.CameraModeState;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.KeyUtils;
import dev.skiddy.util.NumberUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

public class Freecam extends Module {
   private static Freecam freecam;
   public final Vector3d position = new Vector3d();
   public final Vector3d previousPosition = new Vector3d();
   private NumberSetting speed;
   private BooleanSetting continueWalking;
   public float yaw;
   public float pitch;
   public float previousYaw;
   public float previousPitch;
   private Perspective savedPerspective;
   private double currentSpeed;
   private boolean forward;
   private boolean back;
   private boolean right;
   private boolean left;
   private boolean up;
   private boolean down;
   private boolean walkForward;
   private boolean walkBack;
   private boolean walkRight;
   private boolean walkLeft;
   private boolean walkJump;
   private boolean walkSneak;

   public static Freecam getFreecam() {
      return freecam;
   }

   @Override
   public void init() {
      freecam = this;
      this.setModuleInfo(186, -1, ModuleCategory.MISC);
      this.speed = new NumberSetting(167, 1.0, 10.0, 1.0, 0.1);
      this.continueWalking = new BooleanSetting(106, true);
      Setting[] settings = new Setting[]{this.speed, this.continueWalking};
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      if (this.client.player != null && this.client.world != null) {
         CameraModeState.setActive(CameraMode.FREECAM, true);
         FreeLook freeLook = FreeLook.getFreeLook();
         if (freeLook != null && freeLook.isEnabled()) {
            freeLook.setEnabled(false);
         }

         this.client.options.getFovEffectScale().setValue(0.0);
         this.client.options.getBobView().setValue(false);
         this.yaw = this.client.player.getYaw();
         this.pitch = this.client.player.getPitch();
         this.savedPerspective = this.client.options.getPerspective();
         this.currentSpeed = this.speed.getValue();
         NumberUtil.copy(this.position, this.client.gameRenderer.getCamera().getCameraPos());
         NumberUtil.copy(this.previousPosition, this.client.gameRenderer.getCamera().getCameraPos());
         if (this.client.options.getPerspective() == Perspective.THIRD_PERSON_FRONT) {
            this.yaw = (float)(this.yaw + 180.0);
            this.pitch = -this.pitch;
         }

         this.previousYaw = this.yaw;
         this.previousPitch = this.pitch;
         if (this.continueWalking.isValue()) {
            this.walkForward = this.client.options.forwardKey.isPressed();
            this.walkBack = this.client.options.backKey.isPressed();
            this.walkRight = this.client.options.rightKey.isPressed();
            this.walkLeft = this.client.options.leftKey.isPressed();
            this.walkJump = this.client.options.jumpKey.isPressed();
            this.walkSneak = this.client.options.sneakKey.isPressed();
            this.down = false;
            this.up = false;
            this.left = false;
            this.right = false;
            this.back = false;
            this.forward = false;
         } else {
            this.forward = this.client.options.forwardKey.isPressed();
            this.back = this.client.options.backKey.isPressed();
            this.right = this.client.options.rightKey.isPressed();
            this.left = this.client.options.leftKey.isPressed();
            this.up = this.client.options.jumpKey.isPressed();
            this.down = this.client.options.sneakKey.isPressed();
            this.releaseKeys();
         }

         super.onEnable();
      } else {
         this.disableWithMessage("Join a world before enabling.");
      }
   }

   @Override
   public void onDisable() {
      CameraModeState.setActive(CameraMode.FREECAM, false);
      if (this.client.player != null) {
         this.walkSneak = false;
         this.walkJump = false;
         this.walkLeft = false;
         this.walkRight = false;
         this.walkBack = false;
         this.walkForward = false;
         this.releaseKeys();
         this.previousPosition.set(this.position);
         this.previousYaw = this.yaw;
         this.previousPitch = this.pitch;
         super.onDisable();
      }
   }

   private void releaseKeys() {
      this.client.options.forwardKey.setPressed(false);
      this.client.options.backKey.setPressed(false);
      this.client.options.rightKey.setPressed(false);
      this.client.options.leftKey.setPressed(false);
      this.client.options.jumpKey.setPressed(false);
      KeyUtils.setSneaking(false);
   }

   @Subscribe
   public void onScreenOpen(ScreenOpenEvent event) {
      this.releaseKeys();
      this.previousPosition.set(this.position);
      this.previousYaw = this.yaw;
      this.previousPitch = this.pitch;
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.getCameraEntity().isInsideWall()) {
         this.client.getCameraEntity().noClip = true;
      }

      if (!this.savedPerspective.isFirstPerson()) {
         this.client.options.setPerspective(Perspective.FIRST_PERSON);
      }

      if (this.continueWalking.isValue()) {
         if (this.walkForward) {
            this.client.options.forwardKey.setPressed(true);
         }

         if (this.walkBack) {
            this.client.options.backKey.setPressed(true);
         }

         if (this.walkRight) {
            this.client.options.rightKey.setPressed(true);
         }

         if (this.walkLeft) {
            this.client.options.leftKey.setPressed(true);
         }

         if (this.walkJump) {
            this.client.options.jumpKey.setPressed(true);
         }

         if (this.walkSneak) {
            this.client.options.sneakKey.setPressed(true);
         }
      }

      Vec3d forwardDir = Vec3d.fromPolar(0.0F, this.yaw);
      Vec3d rightDir = Vec3d.fromPolar(0.0F, this.yaw + 90.0F);
      double deltaX = 0.0;
      double deltaY = 0.0;
      double deltaZ = 0.0;
      double multiplier = 0.5;
      if (this.client.options.sprintKey.isPressed()) {
         multiplier = 1.0;
      }

      boolean movingStraight = false;
      if (this.forward) {
         deltaX += forwardDir.x * multiplier * this.currentSpeed;
         deltaZ += forwardDir.z * multiplier * this.currentSpeed;
         movingStraight = true;
      }

      if (this.back) {
         deltaX -= forwardDir.x * multiplier * this.currentSpeed;
         deltaZ -= forwardDir.z * multiplier * this.currentSpeed;
         movingStraight = true;
      }

      boolean movingSideways = false;
      if (this.right) {
         deltaX += rightDir.x * multiplier * this.currentSpeed;
         deltaZ += rightDir.z * multiplier * this.currentSpeed;
         movingSideways = true;
      }

      if (this.left) {
         deltaX -= rightDir.x * multiplier * this.currentSpeed;
         deltaZ -= rightDir.z * multiplier * this.currentSpeed;
         movingSideways = true;
      }

      if (movingStraight && movingSideways) {
         double diagonalFactor = 1.0 / Math.sqrt(2.0);
         deltaX *= diagonalFactor;
         deltaZ *= diagonalFactor;
      }

      if (this.up) {
         deltaY += multiplier * this.currentSpeed;
      }

      if (this.down) {
         deltaY -= multiplier * this.currentSpeed;
      }

      this.previousPosition.set(this.position);
      this.position.set(this.position.x + deltaX, this.position.y + deltaY, this.position.z + deltaZ);
   }

   @Subscribe
   public void onKeyInput(KeyInputEvent event) {
      if (!KeyUtils.isKeyDown(292)) {
         boolean cancel = true;
         if (this.client.options.forwardKey.matchesKey(event.input)) {
            this.forward = event.action != 0;
            this.client.options.forwardKey.setPressed(false);
         } else if (this.client.options.backKey.matchesKey(event.input)) {
            this.back = event.action != 0;
            this.client.options.backKey.setPressed(false);
         } else if (this.client.options.rightKey.matchesKey(event.input)) {
            this.right = event.action != 0;
            this.client.options.rightKey.setPressed(false);
         } else if (this.client.options.leftKey.matchesKey(event.input)) {
            this.left = event.action != 0;
            this.client.options.leftKey.setPressed(false);
         } else if (this.client.options.jumpKey.matchesKey(event.input)) {
            this.up = event.action != 0;
            this.client.options.jumpKey.setPressed(false);
         } else if (this.client.options.sneakKey.matchesKey(event.input)) {
            this.down = event.action != 0;
            KeyUtils.setSneaking(false);
         } else {
            cancel = false;
         }

         if (cancel) {
            event.cancel();
         }
      }
   }

   @Subscribe
   public void onMouseButton(MouseButtonEvent event) {
      boolean cancel = true;
      if (this.client.options.forwardKey.matchesMouse(event.click)) {
         this.forward = event.action != 0;
         this.client.options.forwardKey.setPressed(false);
      } else if (this.client.options.backKey.matchesMouse(event.click)) {
         this.back = event.action != 0;
         this.client.options.backKey.setPressed(false);
      } else if (this.client.options.rightKey.matchesMouse(event.click)) {
         this.right = event.action != 0;
         this.client.options.rightKey.setPressed(false);
      } else if (this.client.options.leftKey.matchesMouse(event.click)) {
         this.left = event.action != 0;
         this.client.options.leftKey.setPressed(false);
      } else if (this.client.options.jumpKey.matchesMouse(event.click)) {
         this.up = event.action != 0;
         this.client.options.jumpKey.setPressed(false);
      } else if (this.client.options.sneakKey.matchesMouse(event.click)) {
         this.down = event.action != 0;
         KeyUtils.setSneaking(false);
      } else {
         cancel = false;
      }

      if (cancel) {
         event.cancel();
      }
   }

   @Subscribe
   public void onMouseScroll(MouseScrollEvent event) {
      if (this.client.currentScreen == null) {
         this.currentSpeed = this.currentSpeed + event.amount * 0.25 * this.currentSpeed;
         if (this.currentSpeed < 0.1) {
            this.currentSpeed = 0.1;
         }

         event.cancel();
      }
   }

   public void rotate(double deltaYaw, double deltaPitch) {
      this.previousYaw = this.yaw;
      this.previousPitch = this.pitch;
      this.yaw = (float)(this.yaw + deltaYaw);
      this.pitch = (float)(this.pitch + deltaPitch);
      this.pitch = MathHelper.clamp(this.pitch, -90.0F, 90.0F);
   }

   public double lerpX(float tickDelta) {
      return MathHelper.lerp(tickDelta, this.previousPosition.x, this.position.x);
   }

   public double lerpY(float tickDelta) {
      return MathHelper.lerp(tickDelta, this.previousPosition.y, this.position.y);
   }

   public double lerpZ(float tickDelta) {
      return MathHelper.lerp(tickDelta, this.previousPosition.z, this.position.z);
   }

   public double getYaw(float tickDelta) {
      return MathHelper.lerp(tickDelta, this.previousYaw, this.yaw);
   }

   public double getPitch(float tickDelta) {
      return MathHelper.lerp(tickDelta, this.previousPitch, this.pitch);
   }

   public static void onChangeLookDirection(Entity entity, double deltaX, double deltaY, CallbackInfo ci) {
      if (entity == SkiddyClient.minecraftClient.player) {
         Freecam freecam = getFreecam();
         if (freecam.isEnabled()) {
            freecam.rotate(deltaX * 0.15, deltaY * 0.15);
            ci.cancel();
         }
      }
   }

   public static void modifyCameraPos(Args args, float tickDelta) {
      Freecam freecam = getFreecam();
      if (freecam.isEnabled()) {
         args.set(0, freecam.lerpX(tickDelta));
         args.set(1, freecam.lerpY(tickDelta));
         args.set(2, freecam.lerpZ(tickDelta));
      }
   }

   public static void modifyCameraRotation(Args args, float tickDelta) {
      Freecam freecam = getFreecam();
      if (freecam.isEnabled()) {
         args.set(0, (float)freecam.getYaw(tickDelta));
         args.set(1, (float)freecam.getPitch(tickDelta));
      }
   }

   public static boolean onClipToSpace(CallbackInfoReturnable<Float> cir) {
      if (getFreecam().isEnabled()) {
         cir.setReturnValue(0.0F);
         return true;
      } else {
         return false;
      }
   }

   public static boolean isSpectator(boolean value) {
      return getFreecam().isEnabled() || value;
   }

   public static ChunkSectionPos cameraSection(ChunkSectionPos sectionPos, MinecraftClient client) {
      Freecam freecam = getFreecam();
      if (!freecam.isEnabled()) {
         return sectionPos;
      }

      float tickProgress = client.getRenderTickCounter().getTickProgress(true);
      return ChunkSectionPos.from(
         ChunkSectionPos.getSectionCoord(MathHelper.floor(freecam.lerpX(tickProgress))),
         ChunkSectionPos.getSectionCoord(MathHelper.floor(freecam.lerpY(tickProgress))),
         ChunkSectionPos.getSectionCoord(MathHelper.floor(freecam.lerpZ(tickProgress)))
      );
   }
}
