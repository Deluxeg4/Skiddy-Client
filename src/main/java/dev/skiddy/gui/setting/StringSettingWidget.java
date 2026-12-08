package dev.skiddy.gui.setting;

import dev.skiddy.SkiddyClient;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.ModuleWidget;
import dev.skiddy.gui.popup.ValueEditorScreen;
import dev.skiddy.setting.Setting;
import dev.skiddy.setting.StringSetting;
import net.minecraft.client.gui.Click;

public class StringSettingWidget extends SettingWidget {
   private final StringSetting stringSetting;

   public StringSettingWidget(ModuleWidget owner, Setting setting, int offsetY) {
      super(owner, setting, offsetY);
      this.stringSetting = (StringSetting)setting;
   }

   @Override
   public void renderContent(GuiRenderer renderer, int mouseX, int mouseY, float delta) {
      String text = this.stringSetting.getValue().isEmpty() ? "Edit..." : this.stringSetting.getValue();
      this.renderValueBox(renderer, mouseX, mouseY, text);
   }

   @Override
   public void mouseClicked(Click click, boolean doubleClick) {
      if (this.isHovered(click.x(), click.y()) && click.button() == 0) {
         SkiddyClient.minecraftClient.setScreen(new ValueEditorScreen(this.stringSetting));
      }

      super.mouseClicked(click, doubleClick);
   }
}
