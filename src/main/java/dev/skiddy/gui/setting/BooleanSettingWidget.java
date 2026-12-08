package dev.skiddy.gui.setting;

import dev.skiddy.animation.Animations;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.GuiScale;
import dev.skiddy.gui.ModuleWidget;
import dev.skiddy.gui.TextWrapper;
import dev.skiddy.gui.Theme;
import dev.skiddy.gui.widget.ToggleSwitch;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.Setting;
import java.util.List;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.KeyInput;

public class BooleanSettingWidget extends SettingWidget {
   private final BooleanSetting booleanSetting;
   private double toggleProgress;
   private List<String> nameLines = List.of();
   private long fontGeneration = -1L;
   private int wrapWidth;
   private double wrapScale;

   public BooleanSettingWidget(ModuleWidget owner, Setting setting, int offsetY) {
      super(owner, setting, offsetY);
      this.booleanSetting = (BooleanSetting)setting;
      this.toggleProgress = this.booleanSetting.isValue() ? 1.0 : 0.0;
   }

   @Override
   public void renderContent(GuiRenderer renderer, int mouseX, int mouseY, float delta) {
      this.toggleProgress = Animations.approach(this.toggleProgress, this.booleanSetting.isValue() ? 1.0 : 0.0, 0.1);
      long fontVersion = FontManager.getGeneration();
      double guiScale = GuiScale.getRenderScale();
      if (this.nameLines.isEmpty() || this.fontGeneration != fontVersion || this.wrapWidth != this.getWidth() || this.wrapScale != guiScale) {
         this.nameLines = TextWrapper.wrap(this.getLabel(), this.getWidth() - 60);
         this.fontGeneration = fontVersion;
         this.wrapWidth = this.getWidth();
         this.wrapScale = guiScale;
      }

      int lineCount = Math.min(2, this.nameLines.size());
      double lineHeight = renderer.fontHeight() + 3.0;
      double firstLineY = renderer.centerTextY(this.getY(), this.getHeight()) - (lineCount - 1) * lineHeight / 2.0;

      for (int line = 0; line < lineCount; line++) {
         renderer.drawText(this.nameLines.get(line), this.getX() + 10, firstLineY + line * lineHeight, TEXT);
      }

      ToggleSwitch.drawSwitch(
         renderer, ToggleSwitch.switchX(this.getX(), this.getWidth()), this.getY() + this.getHeight() / 2.0, this.toggleProgress, Theme.accent()
      );
   }

   @Override
   public void keyPressed(KeyInput input) {
      if (this.hovered && this.owner.expanded && input.getKeycode() == 259) {
         this.booleanSetting.reset();
      }
   }

   @Override
   public void mouseClicked(Click click, boolean doubleClick) {
      if (this.isHovered(click.x(), click.y()) && click.button() == 0) {
         this.booleanSetting.toggle();
      }
   }

   @Override
   public void reset() {
      super.reset();
      this.toggleProgress = this.booleanSetting.isValue() ? 1.0 : 0.0;
   }
}
