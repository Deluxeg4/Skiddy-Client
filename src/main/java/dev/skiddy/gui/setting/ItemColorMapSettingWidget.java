package dev.skiddy.gui.setting;

import dev.skiddy.SkiddyClient;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.ModuleWidget;
import dev.skiddy.gui.popup.ItemPickerScreen;
import dev.skiddy.setting.ItemColorMapSetting;
import dev.skiddy.setting.Setting;
import net.minecraft.client.gui.Click;

public class ItemColorMapSettingWidget extends SettingWidget {
   private final ItemColorMapSetting<?> itemColorMapSetting;
   private static final String COLORS_SUFFIX = " colors";

   public ItemColorMapSettingWidget(ModuleWidget owner, Setting setting, int offsetY) {
      super(owner, setting, offsetY);
      this.itemColorMapSetting = (ItemColorMapSetting<?>)setting;
   }

   @Override
   public void renderContent(GuiRenderer renderer, int mouseX, int mouseY, float delta) {
      this.renderValueBox(renderer, mouseX, mouseY, this.itemColorMapSetting.getColors().size() + " colors");
   }

   @Override
   public void mouseClicked(Click click, boolean doubleClick) {
      if (this.isHovered(click.x(), click.y()) && click.button() == 0) {
         SkiddyClient.minecraftClient.setScreen(ItemPickerScreen.forColorMap(this.itemColorMapSetting));
      }

      super.mouseClicked(click, doubleClick);
   }
}
