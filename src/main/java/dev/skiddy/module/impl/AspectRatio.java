package dev.skiddy.module.impl;

import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.AspectRatioPreset;
import dev.skiddy.module.impl.mode.PresetMode;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;

public class AspectRatio extends Module {
   private static AspectRatio aspectRatio;
   private EnumSetting<PresetMode> mode;
   private EnumSetting<AspectRatioPreset> ratio;
   private NumberSetting stretchX;
   private NumberSetting stretchY;
   private BooleanSetting stretchHand;

   @Override
   public void init() {
      aspectRatio = this;
      this.setModuleInfo(161, -1, ModuleCategory.RENDER);
      this.mode = new EnumSetting<>(25, PresetMode.Preset, PresetMode.class);
      this.ratio = new EnumSetting<>(66, AspectRatioPreset.STRETCHED_4_3, AspectRatioPreset.class);
      this.stretchX = new NumberSetting(112, 0.25, 4.0, 1.33, 0.01);
      this.stretchY = new NumberSetting(148, 0.25, 4.0, 1.0, 0.01);
      this.stretchHand = new BooleanSetting(190, true);
      this.ratio.setVisibility(this::isPreset);
      this.stretchX.setVisibility(this::isCustom);
      this.stretchY.setVisibility(this::isCustom);
      Setting[] settings = new Setting[]{this.mode, this.ratio, this.stretchX, this.stretchY, this.stretchHand};
      this.addSettings(settings);
   }

   public static AspectRatio getAspectRatio() {
      return aspectRatio;
   }

   public float scaleX() {
      if (!this.isEnabled()) {
         return 1.0F;
      }

      if (!this.mode.is(PresetMode.Preset)) {
         return this.stretchX.getFloat();
      }

      if (this.client == null) {
         return 1.0F;
      }

      if (this.client.getWindow() == null) {
         return 1.0F;
      }

      if (this.client.getWindow().getFramebufferHeight() == 0) {
         return 1.0F;
      }

      float windowRatio = (float)this.client.getWindow().getFramebufferWidth() / this.client.getWindow().getFramebufferHeight();
      return Math.max(0.2F, Math.min(5.0F, windowRatio / this.ratio.getValue().ratio));
   }

   public float scaleY() {
      if (!this.isEnabled()) {
         return 1.0F;
      } else {
         return !this.mode.is(PresetMode.Preset) ? this.stretchY.getFloat() : 1.0F;
      }
   }

   public boolean stretchesHand() {
      if (!this.isEnabled()) {
         return false;
      } else {
         return !this.stretchHand.isValue() ? false : this.scaleX() != 1.0F || this.scaleY() != 1.0F;
      }
   }

   public static float adjustFov(float fov, float ratio) {
      return (float)Math.toDegrees(2.0 * Math.atan(Math.tan(Math.toRadians(fov) / 2.0) / ratio));
   }

   private boolean isCustom() {
      return this.mode.is(PresetMode.Custom);
   }

   private boolean isPreset() {
      return this.mode.is(PresetMode.Preset);
   }
}
