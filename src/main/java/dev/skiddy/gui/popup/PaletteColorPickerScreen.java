package dev.skiddy.gui.popup;

import dev.skiddy.SkiddyClient;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.ColorPaletteSetting;

public class PaletteColorPickerScreen extends ColorPickerScreen {
   private final ColorPaletteSetting colorPaletteSetting;
   private final Color initialColor;
   private final double initialHue;

   public PaletteColorPickerScreen(ColorPaletteSetting setting_4T) {
      super(setting_4T.getLabel(), setting_4T.getColor(), setting_4T.getHue(), setting_4T.getDefaultColor());
      this.colorPaletteSetting = setting_4T;
      this.initialColor = setting_4T.getColor().copy();
      this.initialHue = setting_4T.getHue();
   }

   @Override
   public void onColorChanged(Color color, double value) {
      this.colorPaletteSetting.setColor(color);
      this.colorPaletteSetting.setHue(value);
   }

   @Override
   public void onDone(Color color, double value) {
      this.colorPaletteSetting.setColor(color);
      this.colorPaletteSetting.setHue(value);
      SkiddyClient.minecraftClient.setScreen(SkiddyClient.skiddyClient.clickGuiScreen);
   }

   @Override
   public void onCancel() {
      this.colorPaletteSetting.setColor(this.initialColor);
      this.colorPaletteSetting.setHue(this.initialHue);
      SkiddyClient.minecraftClient.setScreen(SkiddyClient.skiddyClient.clickGuiScreen);
   }
}
