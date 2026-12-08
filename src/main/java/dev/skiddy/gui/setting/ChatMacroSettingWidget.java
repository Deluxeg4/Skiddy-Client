package dev.skiddy.gui.setting;

import dev.skiddy.SkiddyClient;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.ModuleWidget;
import dev.skiddy.gui.popup.ChatMacroScreen;
import dev.skiddy.setting.ChatMacroSetting;
import dev.skiddy.setting.Setting;
import net.minecraft.client.gui.Click;

public class ChatMacroSettingWidget extends SettingWidget {
   private final ChatMacroSetting chatMacroSetting;
   private int lastCount = Integer.MIN_VALUE;
   private String summary = "";

   public ChatMacroSettingWidget(ModuleWidget owner, Setting setting, int offsetY) {
      super(owner, setting, offsetY);
      this.chatMacroSetting = (ChatMacroSetting)setting;
   }

   @Override
   public void renderContent(GuiRenderer renderer, int mouseX, int mouseY, float delta) {
      int count = this.chatMacroSetting.size();
      if (count != this.lastCount) {
         this.lastCount = count;
         this.summary = count + (count == 1 ? " macro" : " macros");
      }

      this.renderValueBox(renderer, mouseX, mouseY, this.summary);
   }

   @Override
   public void mouseClicked(Click click, boolean doubleClick) {
      if (this.isHovered(click.x(), click.y()) && click.button() == 0) {
         SkiddyClient.minecraftClient.setScreen(new ChatMacroScreen(this.chatMacroSetting));
      }

      super.mouseClicked(click, doubleClick);
   }
}
