package dev.skiddy.gui;

import dev.skiddy.render.BlurRenderer;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.EnumSetting;
import net.minecraft.client.input.KeyInput;

public class EnumDropdown {
   private EnumSetting<?> enumSetting;
   private int x;
   private int y;
   private int width;
   private int visibleRows;
   private int scroll;
   private int selectedIndex;
   private final Color backgroundColor = new Color();

   public boolean isOpen() {
      return this.enumSetting != null;
   }

   public void close() {
      this.enumSetting = null;
   }

   public void open(EnumSetting<?> setting, int x, int y, int width) {
      this.enumSetting = setting;
      this.width = Math.min(Math.max(200, width), Math.max(100, GuiScale.screenWidth() - 16));
      this.visibleRows = Math.max(1, Math.min(setting.getValues().size(), (GuiScale.screenHeight() - 24) / 28));
      this.x = Math.max(8, Math.min(x, GuiScale.screenWidth() - this.width - 8));
      this.y = Math.max(8, Math.min(y, GuiScale.screenHeight() - this.visibleRows * 28 - 12 - 8));
      this.selectedIndex = setting.getIndex();
      this.scroll = Math.max(0, this.selectedIndex - this.visibleRows + 1);
   }

   public void render(GuiRenderer renderer, int mouseX, int mouseY) {
      if (this.isOpen()) {
         Color background = BlurRenderer.isEnabled() ? Theme.panel() : Theme.panel(this.backgroundColor, 255);
         renderer.drawGlassPanel(this.x, this.y, this.x + this.width, this.y + this.visibleRows * 28 + 12, 10.0, background, 1.0);

         for (int row = this.scroll; row < Math.min(this.scroll + this.visibleRows, this.enumSetting.getValues().size()); row++) {
            int rowY = this.y + 6 + (row - this.scroll) * 28;
            boolean hovered = mouseX >= this.x && mouseX < this.x + this.width && mouseY >= rowY && mouseY < rowY + 28;
            if (hovered || row == this.selectedIndex) {
               renderer.fillRoundedRect(Theme.accent(45), this.x + 4, rowY, this.x + this.width - 4, rowY + 28, 6.0);
            }

            if (row == this.enumSetting.getIndex()) {
               renderer.fillCircle(Theme.accent(), this.x + 13, rowY + 14.0, 3.0);
            }

            String text = renderer.trimText(((Enum)this.enumSetting.getValues().get(row)).toString(), this.width - 40);
            renderer.drawText(text, this.x + 24, renderer.centerTextY(rowY, 28.0), Theme.TEXT);
         }
      }
   }

   public boolean mouseClicked(int mouseX, int mouseY, int button) {
      if (!this.isOpen()) {
         return false;
      }

      if (button == 0 && mouseX >= this.x && mouseX < this.x + this.width && mouseY >= this.y + 6 && mouseY < this.y + 6 + this.visibleRows * 28) {
         int index = this.scroll + (mouseY - this.y - 6) / 28;
         if (index < this.enumSetting.getValues().size()) {
            this.enumSetting.setIndex(index);
         }
      }

      this.close();
      return true;
   }

   public boolean mouseScrolled(double amount) {
      if (!this.isOpen()) {
         return false;
      }

      this.scroll = Math.max(0, Math.min(this.enumSetting.getValues().size() - this.visibleRows, this.scroll - (int)Math.signum(amount)));
      return true;
   }

   public boolean keyPressed(KeyInput keyInput) {
      if (!this.isOpen()) {
         return false;
      }

      int keyCode = keyInput.getKeycode();
      if (keyCode == 256) {
         this.close();
      } else if (keyCode == 257) {
         this.enumSetting.setIndex(this.selectedIndex);
         this.close();
      } else if (keyCode == 265 || keyCode == 264) {
         this.selectedIndex = Math.floorMod(this.selectedIndex + (keyCode == 265 ? -1 : 1), this.enumSetting.getValues().size());
         if (this.selectedIndex < this.scroll) {
            this.scroll = this.selectedIndex;
         }

         if (this.selectedIndex >= this.scroll + this.visibleRows) {
            this.scroll = this.selectedIndex - this.visibleRows + 1;
         }
      }

      return true;
   }
}
