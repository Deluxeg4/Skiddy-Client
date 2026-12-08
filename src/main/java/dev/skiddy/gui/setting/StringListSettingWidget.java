package dev.skiddy.gui.setting;

import dev.skiddy.SkiddyClient;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.ModuleWidget;
import dev.skiddy.gui.popup.StringListEditorScreen;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.Setting;
import dev.skiddy.setting.StringListSetting;
import net.minecraft.client.gui.Click;

public class StringListSettingWidget extends SettingWidget {
   private final StringListSetting stringListSetting;
   private final Color boxColor = new Color(30, 30, 35);
   private final float radius = 4.0F;
   private final int rowHeight = 15;
   private long revision = Long.MIN_VALUE;
   private String summary = "";

   public StringListSettingWidget(ModuleWidget owner, Setting setting, int offsetY) {
      super(owner, setting, offsetY);
      this.stringListSetting = (StringListSetting)setting;
   }

   @Override
   public void renderContent(GuiRenderer renderer, int mouseX, int mouseY, float delta) {
      if (this.revision != this.stringListSetting.getRevision()) {
         this.revision = this.stringListSetting.getRevision();
         this.summary = this.stringListSetting.getValues().size() + " entries";
      }

      this.renderValueBox(renderer, mouseX, mouseY, this.summary);
   }

   @Override
   public void mouseClicked(Click click, boolean doubleClick) {
      if (this.isHovered(click.x(), click.y()) && click.button() == 0) {
         SkiddyClient.minecraftClient.setScreen(new StringListEditorScreen(this.stringListSetting));
      }

      super.mouseClicked(click, doubleClick);
   }
}
