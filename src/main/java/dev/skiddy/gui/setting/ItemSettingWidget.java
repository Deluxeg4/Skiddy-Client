package dev.skiddy.gui.setting;

import dev.skiddy.SkiddyClient;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.ModuleWidget;
import dev.skiddy.gui.popup.ItemPickerScreen;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.icon.IconSource;
import dev.skiddy.render.icon.IconSources;
import dev.skiddy.setting.ItemSetting;
import dev.skiddy.setting.Setting;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class ItemSettingWidget extends SettingWidget {
   private static final Color BOX_COLOR = new Color(30, 30, 35);
   private static final Color PLACEHOLDER_COLOR = new Color(150, 150, 150, 200);
   private final ItemSetting itemSetting;

   public ItemSettingWidget(ModuleWidget owner, Setting setting, int offsetY) {
      super(owner, setting, offsetY);
      this.itemSetting = (ItemSetting)setting;
   }

   @Override
   public void renderContent(GuiRenderer renderer, int mouseX, int mouseY, float delta) {
      int textX = this.getX() + 10;
      int centerY = this.getPanelY() + this.getModuleOffset() + this.offsetY + this.getHeight() / 2;
      String name = this.getLabel();
      double nameMaxWidth = this.getWidth() - 52;
      renderer.drawText(renderer.trimText(name, nameMaxWidth), textX, renderer.centerTextY(centerY - this.getHeight() / 2.0, this.getHeight()), TEXT);
      double boxX = this.getX() + this.getWidth() - 32;
      int boxSize = 22;
      int boxY = centerY - boxSize / 2;
      renderer.fillRoundedRect(BOX_COLOR, boxX, boxY, boxX + boxSize, boxY + boxSize, 4.0, 4.0, 4.0, 4.0);
      Item item = this.itemSetting.getValue();
      if (item != null && item != Items.AIR) {
         renderer.drawItem(new ItemStack(item), (int)(boxX + 3.0), boxY + 3);
      } else {
         double placeholderX = boxX + boxSize / 2 - renderer.textWidth("?") / 2.0;
         renderer.drawText("?", placeholderX, renderer.centerTextY(boxY, boxSize), PLACEHOLDER_COLOR);
      }
   }

   @Override
   public void mouseClicked(Click click, boolean doubleClick) {
      if (this.isHovered(click.x(), click.y()) && click.button() == 0) {
         SkiddyClient.minecraftClient.setScreen(openPicker(this.itemSetting));
      }

      super.mouseClicked(click, doubleClick);
   }

   public static Screen openPicker(ItemSetting itemSetting) {
      String title = itemSetting.getLabel();
      IconSource<Item> itemList = IconSources.items(itemSetting.getAllowedValues());
      Item current = itemSetting.getValue();
      Item defaultItem = itemSetting.getDefaultValue();
      return ItemPickerScreen.forSingle(title, itemList, current, defaultItem, itemSetting::setValue);
   }
}
