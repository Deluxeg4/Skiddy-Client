package dev.skiddy.gui.setting;

import dev.skiddy.animation.Animations;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.GuiScale;
import dev.skiddy.gui.ModuleWidget;
import dev.skiddy.module.impl.ClickGUI;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.NumberUtil;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.KeyInput;
import net.minecraft.util.math.MathHelper;

public class NumberSliderWidget extends SettingWidget {
   private final NumberSetting numberSetting;
   private static final Color TRACK = new Color(30, 30, 35, 200);
   public boolean dragging;
   public double knobTargetX;
   public double knobX = 0.0;
   public float hoverProgress = 0.0F;
   private double cachedValue = Double.NaN;
   private String valueText = "";

   public NumberSliderWidget(ModuleWidget owner, Setting setting, int offsetY) {
      super(owner, setting, offsetY);
      this.numberSetting = (NumberSetting)setting;
   }

   @Override
   public void renderContent(GuiRenderer renderer, int mouseX, int mouseY, float delta) {
      int trackX = this.getX() + 10;
      int trackWidth = this.getWidth() - 20;
      double progress = (this.numberSetting.getValue() - this.numberSetting.getMinimum()) / (this.numberSetting.getMaximum() - this.numberSetting.getMinimum());
      double clamped = MathHelper.clamp(progress, 0.0, 1.0);
      this.knobTargetX = 10.0 + clamped * trackWidth;
      this.knobX = this.knobTargetX;
      float hoverTarget = !this.dragging && !this.isHovered(mouseX, mouseY) ? 0.0F : 1.0F;
      this.hoverProgress = (float)Animations.approach(this.hoverProgress, hoverTarget, 0.1);
      if (Math.abs(this.hoverProgress - hoverTarget) < 0.005F) {
         this.hoverProgress = hoverTarget;
      }

      this.hoverProgress = MathHelper.clamp(this.hoverProgress, 0.0F, 1.0F);
      double trackY = this.getPanelY() + this.offsetY + this.getModuleOffset() + 40.0 - 2.0;
      double fillRight = this.getX() + this.knobX;
      renderer.drawGlassRect(TRACK, trackX, trackY, trackX + trackWidth, trackY + 4.0, 2.0);
      if (fillRight > trackX + 0.5) {
         renderer.drawGlassRect(this.accent, trackX, trackY, fillRight, trackY + 4.0, 2.0);
      }

      String valueText = this.getValueText();
      double textY = renderer.centerTextY(this.getY(), 32.0);
      double valueWidth = renderer.textWidth(valueText);
      int valueX = (int)(this.getX() + this.getWidth() - valueWidth - 10.0);
      String name = this.getLabel();
      renderer.drawText(renderer.trimText(name, valueX - this.getX() - 20), this.getX() + 10, textY, TEXT);
      renderer.drawText(valueText, valueX, textY, this.accent);
   }

   private String getValueText() {
      double value = this.numberSetting.getValue();
      if (value != this.cachedValue) {
         this.cachedValue = value;
         if (this.numberSetting == ClickGUI.guiScale) {
            this.valueText = NumberUtil.formatForStep(value, this.numberSetting.getStep()) + "x";
         } else {
            this.valueText = NumberUtil.formatForStep(value, this.numberSetting.getStep());
         }
      }

      return this.valueText;
   }

   private void drag(double mouseX) {
      double offset = mouseX - (this.getX() + 10);
      double progress = MathHelper.clamp(offset / (this.getWidth() - 20), 0.0, 1.0);
      this.numberSetting
         .setValue(
            NumberUtil.roundToStep(
               progress * (this.numberSetting.getMaximum() - this.numberSetting.getMinimum()) + this.numberSetting.getMinimum(), this.numberSetting.getStep()
            )
         );
   }

   @Override
   public void keyPressed(KeyInput input) {
      if (this.hovered && this.owner.expanded && input.getKeycode() == 259) {
         this.numberSetting.setValue(this.numberSetting.getDefaultValue());
      }

      super.keyPressed(input);
   }

   @Override
   public void mouseClicked(Click click, boolean doubleClick) {
      if (this.isHovered(click.x(), click.y()) && click.button() == 0) {
         this.dragging = true;
         if (this.numberSetting == ClickGUI.guiScale) {
            GuiScale.lockScale();
         }

         this.drag(click.x());
      }

      super.mouseClicked(click, doubleClick);
   }

   @Override
   public void mouseReleased(Click click) {
      if (this.dragging && click.button() == 0) {
         this.dragging = false;
         if (this.numberSetting == ClickGUI.guiScale) {
            GuiScale.unlockScale();
         }
      }

      super.mouseReleased(click);
   }

   @Override
   public void reset() {
      this.dragging = false;
      if (this.numberSetting == ClickGUI.guiScale) {
         GuiScale.unlockScale();
      }

      super.reset();
   }

   @Override
   public void mouseDragged(Click click, double deltaX, double deltaY) {
      if (this.dragging) {
         this.drag(click.x());
      }

      super.mouseDragged(click, deltaX, deltaY);
   }
}
