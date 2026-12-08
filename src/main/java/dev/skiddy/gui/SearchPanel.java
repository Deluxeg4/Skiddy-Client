package dev.skiddy.gui;

import dev.skiddy.SkiddyClient;
import dev.skiddy.animation.Animations;
import dev.skiddy.gui.widget.TextField;
import dev.skiddy.module.Module;
import dev.skiddy.render.color.Color;
import dev.skiddy.util.ColorUtil;
import java.util.Locale;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;

public class SearchPanel extends Panel {
   private final TextField textField = new TextField("", 200);
   private float focus = 0.0F;

   public SearchPanel(int index, ClickGuiScreen screen) {
      super(index, screen);
      this.textField.setListener(() -> this.applyFilter());
      this.buildContent();
   }

   @Override
   public void init() {
      int offset = GuiScale.LAYOUT[0] + GuiScale.LAYOUT[1];

      for (Module element : SkiddyClient.skiddyClient.getModuleManager().getModules()) {
         ModuleWidget widget = new ModuleWidget(this, element, offset);
         this.children.add(widget);
         offset += GuiScale.LAYOUT[0];
      }

      for (ModuleWidget element : this.children) {
         element.setVisible(false);
      }
   }

   @Override
   public void renderHeader(GuiRenderer renderer, float delta) {
      Color color = ColorUtil.accent(255, 1);
      this.drawHeaderIcon(renderer, "search", "Search", color);
   }

   @Override
   public void renderBackgroundHover(GuiRenderer renderer, int mouseX, int mouseY, float delta) {
      super.renderBackgroundHover(renderer, mouseX, mouseY, delta);
      if (this.expanded) {
         this.drawSearchField(renderer, mouseX, mouseY, delta);
      }
   }

   private void drawSearchField(GuiRenderer renderer, int mouseX, int mouseY, float delta) {
      int rowY = this.renderY + GuiScale.LAYOUT[0];
      boolean focused = this.textField.isFocused();
      String text = this.textField.getText();
      this.focus = (float)Animations.approach(this.focus, focused ? 1.0F : 0.0F, 0.1);
      Color accent = ColorUtil.accent(255, 1);
      int left = this.renderX;
      int top = rowY + 4;
      int right = this.renderX + this.width;
      int bottom = rowY + GuiScale.LAYOUT[1] - 4;
      Color background = focused ? new Color(22, 22, 30, 240) : new Color(18, 18, 24, 220);
      Color border = focused ? new Color(accent.getR(), accent.getG(), accent.getB(), 60) : new Color(255, 255, 255, 40);
      if (focused) {
         new Color(accent.getR(), accent.getG(), accent.getB(), 15);
      } else {
         new Color(255, 255, 255, 10);
      }

      renderer.fillRoundedRect(background, left + 4, top, right - 4, bottom, 7.0);
      renderer.drawRoundedOutline(border, left + 4, top, right - 4, bottom, 7.0, 7.0, 7.0, 7.0, 1.0);
      int iconSize = 18;
      int iconX = left + 8;
      int iconY = top + (bottom - top) / 2 - iconSize / 2;
      Color iconColor = focused ? new Color(accent.getR(), accent.getG(), accent.getB(), 200) : new Color(100, 100, 110, 160);
      renderer.drawIcon("magnifying-glass", iconX, iconY, iconSize, iconColor);
      int textX = iconX + iconSize + 6;
      int textY = top + (bottom - top) / 2 - (int)(renderer.fontHeight() / 2.0);
      this.textField.setPlaceholder(focused ? "" : "Search modules..");
      this.textField.renderText(renderer, textX, textY, right - textX - 34);
      if (!text.isEmpty()) {
         int clearSize = 22;
         int clearX = right - clearSize - 6;
         int clearY = top + (bottom - top) / 2 - clearSize / 2;
         boolean hovered = mouseX >= clearX && mouseX <= clearX + clearSize && mouseY >= clearY && mouseY <= clearY + clearSize;
         if (hovered) {
            renderer.fillRoundedRect(new Color(255, 80, 80, 50), clearX - 2, clearY - 2, clearX + clearSize + 2, clearY + clearSize + 2, 4.0, 4.0, 4.0, 4.0);
         }

         Color crossColor = hovered ? new Color(255, 100, 100) : new Color(140, 140, 150, 180);
         double centerX = clearX + clearSize / 2.0;
         double centerY = clearY + clearSize / 2.0;
         renderer.drawLine(centerX - 4.0, centerY - 4.0, centerX + 4.0, centerY + 4.0, crossColor);
         renderer.drawLine(centerX - 4.0, centerY + 4.0, centerX + 4.0, centerY - 4.0, crossColor);
      }
   }

   @Override
   public Color getAccent(int index) {
      return ColorUtil.accent(255, index);
   }

   @Override
   public int getRowHeight() {
      return GuiScale.LAYOUT[0];
   }

   @Override
   public int getContentOffset() {
      return GuiScale.LAYOUT[0] + GuiScale.LAYOUT[1];
   }

   private void applyFilter() {
      String query = this.textField.getText().toLowerCase(Locale.ROOT).replace(" ", "");
      if (!query.isEmpty()) {
         int shown = 0;

         for (ModuleWidget widget : this.children) {
            if (shown >= 10) {
               widget.setVisible(false);
            } else {
               String name = widget.getName().toLowerCase(Locale.ROOT).replace(" ", "");
               boolean matches = name.contains(query);
               widget.setVisible(matches);
               if (matches) {
                  shown++;
               }
            }
         }
      } else {
         for (ModuleWidget widget : this.children) {
            widget.setVisible(false);
         }
      }
   }

   public boolean handleSearchKey(KeyInput keyInput) {
      if (this.expanded && this.textField.isFocused() && keyInput.getKeycode() != 256) {
         this.textField.keyPressed(keyInput);
         return true;
      } else {
         return false;
      }
   }

   @Override
   public void keyPressed(KeyInput keyInput) {
      super.keyPressed(keyInput);
   }

   public void charTyped(CharInput charInput) {
      if (this.expanded && this.textField.isFocused()) {
         int codepoint = charInput.codepoint();
         if (Character.isLetterOrDigit(codepoint) || codepoint == 32 || codepoint == 45 || codepoint == 95) {
            this.textField.charTyped(charInput);
         }
      }
   }

   @Override
   public void mouseClicked(Click click, boolean doubled) {
      if (!this.isInside(click.x(), click.y())) {
         this.textField.setFocused(false);
      } else {
         if (this.expanded && this.isOverSearchField(click.x(), click.y())) {
            this.textField.setFocused(true);
            this.textField.mouseClicked(click.x(), click.y());
            this.textField.setFocused(true);
            if (!this.textField.getText().isEmpty()) {
               int right = this.renderX + this.width;
               int top = this.renderY + GuiScale.LAYOUT[0] + 4;
               int bottom = this.renderY + GuiScale.LAYOUT[0] + GuiScale.LAYOUT[1] - 4;
               int clearSize = 22;
               int clearX = right - clearSize - 6;
               int clearY = top + (bottom - top) / 2 - clearSize / 2;
               if (click.x() >= clearX && click.x() <= clearX + clearSize && click.y() >= clearY && click.y() <= clearY + clearSize) {
                  this.textField.clear();
                  return;
               }
            }
         } else {
            this.textField.setFocused(false);
         }

         super.mouseClicked(click, doubled);
      }
   }

   @Override
   public void reset() {
      super.reset();
      this.textField.setFocused(true);
   }

   private boolean isOverSearchField(double x, double y) {
      int rowY = this.renderY + GuiScale.LAYOUT[0];
      return x > this.renderX && x < this.renderX + this.width && y > rowY && y < rowY + GuiScale.LAYOUT[1];
   }
}
