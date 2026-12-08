package dev.skiddy.gui.setting;

import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.ModuleWidget;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.NumberRangeSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.NumberUtil;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.KeyInput;
import net.minecraft.util.math.MathHelper;

public class RangeSettingWidget extends SettingWidget {
   private static final Color TRACK = new Color(60, 60, 65);
   private static final Color KNOB = new Color(240, 240, 240);
   private final NumberRangeSetting numberRangeSetting;
   public double lowerKnobX;
   public double upperKnobX;
   private boolean draggingLower;
   private boolean draggingUpper;
   private double lowerTargetX;
   private double upperTargetX;
   private double cachedLower = Double.NaN;
   private double cachedUpper = Double.NaN;
   private String valueText = "";
   private static final String RANGE_SEPARATOR = " - ";

   public RangeSettingWidget(ModuleWidget owner, Setting setting, int offsetY) {
      super(owner, setting, offsetY);
      this.numberRangeSetting = (NumberRangeSetting)setting;
      this.lowerKnobX = this.getX();
      this.upperKnobX = this.getX() + this.getWidth();
   }

   @Override
   public void renderContent(GuiRenderer renderer, int mouseX, int mouseY, float delta) {
      this.lowerTargetX = (this.numberRangeSetting.getLower() - this.numberRangeSetting.getMinimum())
            / (this.numberRangeSetting.getMaximum() - this.numberRangeSetting.getMinimum())
            * (this.getWidth() - 20)
         + 10.0;
      this.upperTargetX = (this.numberRangeSetting.getUpper() - this.numberRangeSetting.getMinimum())
            / (this.numberRangeSetting.getMaximum() - this.numberRangeSetting.getMinimum())
            * (this.getWidth() - 20)
         + 10.0;
      this.lowerKnobX = this.lowerTargetX;
      this.upperKnobX = this.upperTargetX;
      int trackY = this.getPanelY() + this.offsetY + this.getModuleOffset() + 54;
      int trackX = this.getX() + 10;
      int trackWidth = this.getWidth() - 20;
      renderer.drawGlassRect(TRACK, trackX, trackY, trackX + trackWidth, trackY + 4.0F, 2.0);
      if (this.upperKnobX > this.lowerKnobX) {
         renderer.drawGlassRect(this.accent, trackX + this.lowerKnobX - 10.0, trackY, trackX + this.upperKnobX - 10.0, trackY + 4.0F, 2.0);
      }

      String rangeText = this.getValueText();
      renderer.centerTextY(this.getY(), 32.0);
      renderer.textWidth(rangeText);
      String name = this.getLabel();
      renderer.drawText(renderer.trimText(name, this.getWidth() - 20), this.getX() + 10, renderer.centerTextY(this.getY(), 26.0), TEXT);
      renderer.drawText(
         rangeText,
         this.getX() + this.getWidth() - 10 - renderer.textWidth(rangeText, 0.85),
         renderer.centerTextY(this.getY() + 26, 22.0, 0.85),
         this.accent,
         0.85
      );
      float knobY = trackY + 2.0F - 4.0F;
      renderer.drawGlassRect(KNOB, (float)(trackX + this.lowerKnobX - 10.0 - 4.0), knobY, (float)(trackX + this.lowerKnobX - 10.0 + 4.0), knobY + 8.0F, 4.0);
      renderer.drawGlassRect(KNOB, (float)(trackX + this.upperKnobX - 10.0 - 4.0), knobY, (float)(trackX + this.upperKnobX - 10.0 + 4.0), knobY + 8.0F, 4.0);
   }

   private String getValueText() {
      double low = this.numberRangeSetting.getLower();
      double high = this.numberRangeSetting.getUpper();
      if (low != this.cachedLower || high != this.cachedUpper) {
         this.cachedLower = low;
         this.cachedUpper = high;
         this.valueText = low == high ? this.format(low) : this.format(low) + " - " + this.format(high);
      }

      return this.valueText;
   }

   private String format(double value) {
      return NumberUtil.formatForStep(value, this.numberRangeSetting.getStep());
   }

   @Override
   public void mouseClicked(Click click, boolean doubleClick) {
      if (click.button() == 0 && this.isHovered(click.x(), click.y())) {
         if (this.isOverLowerKnob(click.x(), click.y())) {
            this.draggingLower = true;
            this.dragLower(click.x());
         } else if (this.isOverUpperKnob(click.x(), click.y())) {
            this.draggingUpper = true;
            this.dragUpper(click.x());
         } else if (click.x() < this.getX() + this.lowerTargetX) {
            this.draggingLower = true;
            this.dragLower(click.x());
         } else if (click.x() > this.getX() + this.upperTargetX) {
            this.draggingUpper = true;
            this.dragUpper(click.x());
         } else if (click.x() - (this.getX() + this.lowerTargetX) < this.getX() + this.upperTargetX - click.x()) {
            this.draggingLower = true;
            this.dragLower(click.x());
         } else {
            this.draggingUpper = true;
            this.dragUpper(click.x());
         }
      }

      super.mouseClicked(click, doubleClick);
   }

   @Override
   public void keyPressed(KeyInput input) {
      if (this.hovered && input.getKeycode() == 259) {
         this.numberRangeSetting.setUpper(this.numberRangeSetting.getDefaultUpper());
         this.numberRangeSetting.setLower(this.numberRangeSetting.getDefaultLower());
      }

      super.keyPressed(input);
   }

   public boolean isOverLowerKnob(double mouseX, double mouseY) {
      if (!this.isHovered(mouseX, mouseY)) {
         return false;
      } else {
         return !(mouseX > this.getX() + this.lowerTargetX - 8.0) ? false : mouseX < this.getX() + this.lowerTargetX + 8.0;
      }
   }

   public boolean isOverUpperKnob(double mouseX, double mouseY) {
      if (!this.isHovered(mouseX, mouseY)) {
         return false;
      } else {
         return !(mouseX > this.getX() + this.upperTargetX - 8.0) ? false : mouseX < this.getX() + this.upperTargetX + 8.0;
      }
   }

   @Override
   public void mouseReleased(Click click) {
      if (click.button() == 0) {
         this.draggingLower = false;
         this.draggingUpper = false;
      }

      super.mouseReleased(click);
   }

   @Override
   public void mouseDragged(Click click, double deltaX, double deltaY) {
      if (this.draggingLower) {
         this.dragLower(click.x());
      }

      if (this.draggingUpper) {
         this.dragUpper(click.x());
      }

      super.mouseDragged(click, deltaX, deltaY);
   }

   private void dragLower(double mouseX) {
      double offset = mouseX - (this.getX() + 10);
      double progress = MathHelper.clamp(offset / (this.getWidth() - 20), 0.0, 1.0);
      double value = NumberUtil.roundToStep(
         progress * (this.numberRangeSetting.getMaximum() - this.numberRangeSetting.getMinimum()) + this.numberRangeSetting.getMinimum(),
         this.numberRangeSetting.getStep()
      );
      this.numberRangeSetting.setLower(Math.min(value, this.numberRangeSetting.getUpper()));
   }

   private void dragUpper(double mouseX) {
      double offset = mouseX - (this.getX() + 10);
      double progress = MathHelper.clamp(offset / (this.getWidth() - 20), 0.0, 1.0);
      double value = NumberUtil.roundToStep(
         progress * (this.numberRangeSetting.getMaximum() - this.numberRangeSetting.getMinimum()) + this.numberRangeSetting.getMinimum(),
         this.numberRangeSetting.getStep()
      );
      this.numberRangeSetting.setUpper(Math.max(value, this.numberRangeSetting.getLower()));
   }
}
