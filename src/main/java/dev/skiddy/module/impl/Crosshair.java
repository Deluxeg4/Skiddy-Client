package dev.skiddy.module.impl;

import dev.skiddy.SkiddyClient;
import dev.skiddy.event.HudRenderEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.SkiddyScreen;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.ColorPaletteSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import net.minecraft.client.option.Perspective;
import net.minecraft.item.ItemStack;
import net.minecraft.item.consume.UseAction;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public class Crosshair extends Module {
   private static Crosshair crosshair;
   private NumberSetting gap;
   private NumberSetting length;
   private NumberSetting thickness;
   private ColorPaletteSetting color;
   private BooleanSetting outline;
   private BooleanSetting centerDot;
   private BooleanSetting tShaped;
   private BooleanSetting redOnTarget;
   private BooleanSetting showCooldown;
   private BooleanSetting showCharge;

   public static Crosshair getCrosshair() {
      return crosshair;
   }

   @Override
   public void init() {
      crosshair = this;
      this.setModuleInfo(115, -1, ModuleCategory.RENDER);
      this.gap = new NumberSetting(41, 0.0, 10.0, 0.0, 0.5);
      this.length = new NumberSetting(138, 0.5, 15.0, 4.0, 0.5);
      this.thickness = new NumberSetting(235, 0.5, 4.0, 1.0, 0.5);
      this.color = new ColorPaletteSetting(76, 255, 255, 255, 255);
      this.outline = new BooleanSetting(173, true);
      this.centerDot = new BooleanSetting(14, false);
      this.tShaped = new BooleanSetting(111, false);
      this.redOnTarget = new BooleanSetting(208, false);
      this.showCooldown = new BooleanSetting(49, false);
      this.showCharge = new BooleanSetting(146, false);
      Setting[] settings = new Setting[]{
         this.gap, this.length, this.thickness, this.color, this.outline, this.centerDot, this.tShaped, this.redOnTarget, this.showCooldown, this.showCharge
      };
      this.addSettings(settings);
   }

   @Subscribe
   public void onHudRender(HudRenderEvent event) {
      if (this.client.player != null && this.client.options.getPerspective() == Perspective.FIRST_PERSON) {
         float centerX = event.context.getScaledWindowWidth() / 2.0F;
         float centerY = event.context.getScaledWindowHeight() / 2.0F;
         float gap = (float)this.gap.getValue();
         float length = (float)this.length.getValue();
         float halfThickness = (float)this.thickness.getValue() / 2.0F;
         boolean targetingEntity = this.client.crosshairTarget != null && this.client.crosshairTarget.getType() == Type.ENTITY;
         Color baseColor = this.color.getColor();
         int alpha = baseColor.a;
         int color;
         if (this.redOnTarget.isValue() && targetingEntity) {
            color = Color.fromRGBA(255, 60, 60, alpha);
         } else {
            color = baseColor.pack();
         }

         Matrix3x2fStack matrices = event.context.getMatrices();
         matrices.pushMatrix();
         matrices.scale(0.1F, 0.1F);
         if (this.outline.isValue()) {
            int outlineColor = Color.fromRGBA(0, 0, 0, Math.min(200, alpha));
            this.drawCross(event, centerX, centerY, gap, length, halfThickness, outlineColor, 0.5F);
            if (this.centerDot.isValue()) {
               fill(
                  event,
                  centerX - halfThickness - 0.5F,
                  centerY - halfThickness - 0.5F,
                  centerX + halfThickness + 0.5F,
                  centerY + halfThickness + 0.5F,
                  outlineColor
               );
            }
         }

         this.drawCross(event, centerX, centerY, gap, length, halfThickness, color, 0.0F);
         if (this.centerDot.isValue()) {
            fill(event, centerX - halfThickness, centerY - halfThickness, centerX + halfThickness, centerY + halfThickness, color);
         }

         float barY = centerY + gap + length + 3.0F;
         float cooldown;
         if (this.showCooldown.isValue() && (cooldown = this.client.player.getAttackCooldownProgress(event.tickDelta)) < 1.0F) {
            drawProgressBar(event, centerX, barY, cooldown, color);
            barY += 3.0F;
         }

         float useProgress;
         if (this.showCharge.isValue() && (useProgress = this.useProgress()) >= 0.0F) {
            drawProgressBar(event, centerX, barY, useProgress, color);
         }

         matrices.popMatrix();
      }
   }

   private void drawCross(HudRenderEvent event, float x, float y, float gap, float length, float halfThickness, int color, float outline) {
      if (!this.tShaped.isValue()) {
         fill(event, x - halfThickness - outline, y - gap - length - outline, x + halfThickness + outline, y - gap + outline, color);
      }

      fill(event, x - halfThickness - outline, y + gap - outline, x + halfThickness + outline, y + gap + length + outline, color);
      fill(event, x - gap - length - outline, y - halfThickness - outline, x - gap + outline, y + halfThickness + outline, color);
      fill(event, x + gap - outline, y - halfThickness - outline, x + gap + length + outline, y + halfThickness + outline, color);
   }

   private float useProgress() {
      if (!this.client.player.isUsingItem()) {
         return -1.0F;
      }

      ItemStack activeItem = this.client.player.getActiveItem();
      UseAction useAction = activeItem.getUseAction();
      if (useAction != UseAction.BOW && useAction != UseAction.CROSSBOW && useAction != UseAction.SPEAR) {
         return -1.0F;
      }

      float usedTicks = activeItem.getMaxUseTime(this.client.player) - this.client.player.getItemUseTimeLeft();
      return MathHelper.clamp(usedTicks / 20.0F, 0.0F, 1.0F);
   }

   private static void drawProgressBar(HudRenderEvent event, float x, float y, float progress, int color) {
      float halfWidth = 5.5F;
      fill(event, x - halfWidth, y, x + halfWidth, y + 1.0F, -2113929216);
      fill(event, x - halfWidth, y, x - halfWidth + halfWidth * 2.0F * progress, y + 1.0F, color);
   }

   private static void fill(HudRenderEvent event, float x1, float y1, float x2, float y2, int color) {
      event.context.fill(Math.round(x1 * 10.0F), Math.round(y1 * 10.0F), Math.round(x2 * 10.0F), Math.round(y2 * 10.0F), color);
   }

   public static void onRenderCrosshair(CallbackInfo ci) {
      Crosshair crosshair = getCrosshair();
      if (SkiddyClient.minecraftClient.currentScreen instanceof SkiddyScreen || crosshair != null && crosshair.isEnabled()) {
         ci.cancel();
      }
   }
}
