package dev.skiddy.gui.setting;

import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.ModuleWidget;
import dev.skiddy.gui.Theme;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.Setting;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.KeyInput;

public class EnumSettingWidget extends SettingWidget {
   private final EnumSetting<?> enumSetting;
   private int boxX;
   private int boxY;
   private int boxWidth;

   public EnumSettingWidget(ModuleWidget owner, Setting setting, int offsetY) {
      super(owner, setting, offsetY);
      this.enumSetting = (EnumSetting<?>)setting;
   }

   @Override
   public void renderContent(GuiRenderer renderer, int mouseX, int mouseY, float delta) {
      this.boxWidth = (int)Math.min(this.getWidth() * 0.63, Math.max(85.0, renderer.textWidth(this.enumSetting.getValue().toString()) + 28.0));
      this.boxX = this.getX() + this.getWidth() - this.boxWidth - 8;
      this.boxY = this.getY() + (this.getHeight() - 24) / 2;
      renderer.fillRoundedRect(
         this.isHovered(mouseX, mouseY) ? Theme.fieldHovered() : Theme.field(), this.boxX, this.boxY, this.boxX + this.boxWidth, this.boxY + 24, 7.0
      );
      String name = this.getLabel();
      double nameMaxWidth = this.boxX - this.getX() - 17;
      renderer.drawText(renderer.trimText(name, nameMaxWidth), this.getX() + 9, this.getY() + (this.getHeight() - renderer.fontHeight()) / 2.0, TEXT);
      String value = this.enumSetting.getValue().toString();
      renderer.drawText(
         renderer.trimText(value, this.boxWidth - 26), this.boxX + 8, this.getY() + (this.getHeight() - renderer.fontHeight()) / 2.0, this.accent
      );
      renderer.fillTriangle(
         this.boxX + this.boxWidth - 16,
         this.boxY + 10,
         this.boxX + this.boxWidth - 8,
         this.boxY + 10,
         this.boxX + this.boxWidth - 12,
         this.boxY + 15,
         Theme.TEXT_SECONDARY
      );
   }

   @Override
   public void keyPressed(KeyInput input) {
      if (this.hovered && this.owner.expanded) {
         if (input.getKeycode() == 259) {
            this.enumSetting.reset();
         } else if (input.getKeycode() == 262) {
            this.enumSetting.next();
         } else {
            if (input.getKeycode() == 263) {
               this.enumSetting.previous();
            }
         }
      }
   }

   @Override
   public void mouseClicked(Click click, boolean doubleClick) {
      if (this.isHovered(click.x(), click.y())) {
         if (click.button() == 0) {
            this.owner.panel.screen.openDropdown(this.enumSetting, this.boxX, this.boxY + 26, this.boxWidth);
         } else if (click.button() == 1) {
            this.enumSetting.previous();
         } else {
            if (click.button() == 2) {
               this.enumSetting.reset();
            }
         }
      }
   }

   @Override
   public Object getTooltipValue() {
      return this.enumSetting.getValue();
   }
}
