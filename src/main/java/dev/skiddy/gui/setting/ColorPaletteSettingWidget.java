package dev.skiddy.gui.setting;

import dev.skiddy.SkiddyClient;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.ModuleWidget;
import dev.skiddy.gui.popup.PaletteColorPickerScreen;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.ColorPaletteSetting;
import dev.skiddy.setting.Setting;
import net.minecraft.client.gui.Click;

public class ColorPaletteSettingWidget extends SettingWidget {
   private final ColorPaletteSetting colorPaletteSetting;
   private static final Color SWATCH_BORDER = new Color(58, 58, 70, 255);
   private final Color swatchColor = new Color();

   public ColorPaletteSettingWidget(ModuleWidget owner, Setting setting, int offsetY) {
      super(owner, setting, offsetY);
      this.colorPaletteSetting = (ColorPaletteSetting)setting;
   }

   @Override
   public void renderContent(GuiRenderer renderer, int mouseX, int mouseY, float delta) {
      int top = this.getPanelY() + this.getModuleOffset() + this.offsetY;
      int centerY = top + this.getHeight() / 2;
      String name = this.getLabel();
      double nameMaxWidth = this.getWidth() - 50;
      renderer.drawText(renderer.trimText(name, nameMaxWidth), this.getX() + 10, renderer.centerTextY(top, this.getHeight()), TEXT);
      Color color = this.colorPaletteSetting.getColor();
      int boxX = this.getX() + this.getWidth() - 20 - 10;
      int boxY = centerY - 10;
      renderer.drawGlassRect(SWATCH_BORDER, boxX, boxY, boxX + 20, boxY + 20, 5.0);
      renderer.drawGlassRect(this.swatchColor.set(color).setA(255), boxX + 2, boxY + 2, boxX + 20 - 2, boxY + 20 - 2, 3.0);
   }

   @Override
   public void mouseClicked(Click click, boolean doubleClick) {
      if (this.isHovered(click.x(), click.y()) && click.button() == 0) {
         SkiddyClient.minecraftClient.setScreen(new PaletteColorPickerScreen(this.colorPaletteSetting));
      }

      super.mouseClicked(click, doubleClick);
   }
}
