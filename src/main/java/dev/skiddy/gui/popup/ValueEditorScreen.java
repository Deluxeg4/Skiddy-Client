package dev.skiddy.gui.popup;

import dev.skiddy.SkiddyClient;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.Rect;
import dev.skiddy.gui.widget.TextField;
import dev.skiddy.setting.StringSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.input.KeyInput;

public class ValueEditorScreen extends PopupScreen {
   private final StringSetting setting;
   private final TextField textField;
   private int lineCount;

   public ValueEditorScreen(StringSetting setting) {
      super(setting.getLabel());
      this.setting = setting;
      this.textField = new TextField(setting.getValue(), 500);
      this.registerTextField("value", this.textField);
      this.focus("value");
      this.textField.moveCursorToEnd();
   }

   @Override
   public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
      if (SkiddyClient.minecraftClient.currentScreen == this && SkiddyClient.skiddyClient.previousScreen != null) {
         SkiddyClient.skiddyClient.previousScreen.render(context, 0, 0, deltaTicks);
      }
   }

   @Override
   public void close() {
      this.save();
   }

   @Override
   public double getPopupWidth() {
      return 520.0;
   }

   @Override
   public double getPopupHeight() {
      return 142 + this.lineCount * 17 + (this.hasDefault() ? 36 : 0);
   }

   @Override
   public void renderContent(GuiRenderer renderer) {
      this.textButton(
         renderer,
         "cancel",
         "Cancel",
         this.popupBounds.x() + 14.0,
         this.popupBounds.y() + 12.0,
         34.0,
         14.8,
         false,
         false,
         PopupScreen.LINK,
         () -> this.cancel()
      );
      this.drawLabel(
         renderer,
         this.setting.getLabel(),
         new Rect(this.popupBounds.x() + 120.0, this.popupBounds.y() + 12.0, this.popupBounds.width() - 240.0, 34.0),
         16.5,
         PopupScreen.LABEL,
         true
      );
      this.textButton(
         renderer, "done", "Done", this.popupBounds.right() - 14.0, this.popupBounds.y() + 12.0, 34.0, 14.8, true, true, PopupScreen.LINK, () -> this.save()
      );
      double left = this.popupBounds.x() + 20.0;
      double width = this.popupBounds.width() - 40.0;
      Rect fieldBox = new Rect(left, this.popupBounds.y() + 64.0, width, 46.0);
      this.card(renderer, fieldBox);
      String name = this.setting.getLabel();
      this.textFieldRow(renderer, "value", this.textField, fieldBox, 12.0, name, (Rect)null);
      double y = fieldBox.bottom() + 8.0;
      String description = this.setting.getDescription();
      int lineCount;
      if (description != null && !description.isBlank()) {
         lineCount = this.wrap(renderer, description, width - 32.0, 12.0).size();
      } else {
         lineCount = 0;
      }

      this.lineCount = lineCount;
      if (this.lineCount > 0) {
         y = this.paragraph(renderer, description, left + 16.0, y, width - 32.0);
      }

      if (this.hasDefault()) {
         boolean changed = !this.textField.getText().equals(this.setting.getDefaultValue());
         this.textButton(
            renderer,
            "reset",
            "Reset to Default",
            left + 10.0,
            y + 6.0,
            30.0,
            14.0,
            false,
            false,
            changed ? PopupScreen.LINK : PopupScreen.TERTIARY_LABEL,
            changed ? () -> this.resetToDefault() : null
         );
      }
   }

   private boolean hasDefault() {
      return !this.setting.getDefaultValue().isEmpty();
   }

   private void resetToDefault() {
      this.textField.setText(this.setting.getDefaultValue());
      this.textField.moveCursorToEnd();
      this.focus("value");
   }

   private void save() {
      this.setting.setValue(this.textField.getText().trim());
      SkiddyClient.minecraftClient.setScreen(SkiddyClient.skiddyClient.clickGuiScreen);
   }

   private void cancel() {
      SkiddyClient.minecraftClient.setScreen(SkiddyClient.skiddyClient.clickGuiScreen);
   }

   @Override
   public boolean onKey(KeyInput keyInput, int keyCode, boolean control) {
      if (keyCode != 257 && keyCode != 335) {
         return false;
      }

      if (this.keyboardFocus && this.focusedId != null && !"value".equals(this.focusedId)) {
         return false;
      }

      this.save();
      return true;
   }

   @Override
   public TextField getTypingTarget() {
      return this.textField;
   }
}
