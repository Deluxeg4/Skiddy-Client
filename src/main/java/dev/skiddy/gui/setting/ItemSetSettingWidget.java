package dev.skiddy.gui.setting;

import dev.skiddy.SkiddyClient;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.ModuleWidget;
import dev.skiddy.gui.popup.ItemPickerScreen;
import dev.skiddy.setting.ItemSetSetting;
import dev.skiddy.setting.Setting;
import net.minecraft.client.gui.Click;

public class ItemSetSettingWidget extends SettingWidget {
   private final ItemSetSetting<?> itemSetSetting;
   private static final String SELECTED_SUFFIX = " selected";

   public ItemSetSettingWidget(ModuleWidget owner, Setting setting, int offsetY) {
      super(owner, setting, offsetY);
      this.itemSetSetting = (ItemSetSetting<?>)setting;
   }

   @Override
   public void renderContent(GuiRenderer renderer, int mouseX, int mouseY, float delta) {
      this.renderValueBox(renderer, mouseX, mouseY, this.itemSetSetting.getValues().size() + " selected");
   }

   @Override
   public void mouseClicked(Click click, boolean doubleClick) {
      if (this.isHovered(click.x(), click.y()) && click.button() == 0) {
         SkiddyClient.minecraftClient.setScreen(ItemPickerScreen.forItemSet(this.itemSetSetting));
      }

      super.mouseClicked(click, doubleClick);
   }
}
