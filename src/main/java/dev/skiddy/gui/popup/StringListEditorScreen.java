package dev.skiddy.gui.popup;

import dev.skiddy.SkiddyClient;
import dev.skiddy.animation.Animations;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.Rect;
import dev.skiddy.gui.widget.HitWidget;
import dev.skiddy.gui.widget.TextField;
import dev.skiddy.setting.StringListSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.input.KeyInput;

public class StringListEditorScreen extends PopupScreen {
   private final StringListSetting setting;
   private final List<StringListEntry> entries = new ArrayList<>();
   private final TextField textField = new TextField("", 256);
   private StringListEntry editing;
   private String editStartText = "";
   private double scroll;
   private double scrollTarget;
   private double contentHeight;
   private long lastScrollTime;
   private boolean scrollToEnd;
   private double popupHeight;
   private Rect rect;

   public StringListEditorScreen(StringListSetting setting) {
      super(setting.getLabel());
      this.setting = setting;

      for (String value : setting.copy()) {
         this.entries.add(new StringListEntry(value));
      }

      this.registerTextField("editor", this.textField);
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
      return this.popupHeight > 0.0 ? this.popupHeight : 600.0;
   }

   @Override
   public void focus(String id) {
      StringListEntry editing = this.editing != null && !"editor".equals(id) ? this.editing : null;
      super.focus(id);
      if (editing != null) {
         this.finishEditing(editing);
      }
   }

   @Override
   public void tick() {
      this.scroll = Animations.approach(this.scroll, this.scrollTarget, 0.12);
   }

   @Override
   public void renderContent(GuiRenderer renderer) {
      this.textButton(
         renderer, "cancel", "Cancel", this.popupBounds.x() + 14.0, this.popupBounds.y() + 12.0, 34.0, 14.8, false, false, PopupScreen.LINK, () -> this.back()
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
      this.rect = new Rect(this.popupBounds.x(), this.popupBounds.y() + 56.0, this.popupBounds.width(), this.popupBounds.height() - 68.0);
      int count = this.entries.size();
      String description = this.setting.getDescription();
      String helpText = description != null && !description.isBlank() ? description : "Up to 50 entries. Click an entry to edit it.";
      double helpHeight = this.wrap(renderer, helpText, width - 32.0, 12.0).size() * 17;
      this.contentHeight = 34.0 + (count + 1) * 46.0 + 8.0 + helpHeight + 16.0;
      if (this.popupHeight == 0.0) {
         this.popupHeight = PopupScreen.clamp(68.0 + this.contentHeight + 92.0, 320.0, 600.0);
      }

      double maxScroll = Math.max(0.0, this.contentHeight - this.rect.height());
      if (this.scrollToEnd) {
         this.scrollToEnd = false;
         this.scrollTarget = maxScroll;
      }

      this.scrollTarget = PopupScreen.clamp(this.scrollTarget, 0.0, maxScroll);
      this.scroll = PopupScreen.clamp(this.scroll, 0.0, maxScroll);
      renderer.pushScissorRectangle(this.rect.x(), this.rect.y(), this.rect.width(), this.rect.height());

      try {
         double listTop = this.sectionHeader(renderer, count == 1 ? "1 ENTRY" : count + " ENTRIES", left, this.rect.y() + 12.0 - this.scroll);
         Rect listBox = new Rect(left, listTop, width, (count + 1) * 46.0);
         this.card(renderer, listBox);

         for (int index = 0; index < count; index++) {
            this.renderEntry(renderer, listBox, index, count + 1, this.entries.get(index));
         }

         this.renderAddRow(renderer, listBox, count);
         this.paragraph(renderer, helpText, left + 16.0, listBox.bottom() + 8.0, width - 32.0);
      } finally {
         renderer.popScissorRectangle();
      }

      this.scrollbar(renderer, this.rect, this.scroll, maxScroll, this.contentHeight, this.lastScrollTime);
   }

   private void renderEntry(GuiRenderer renderer, Rect listBox, int index, int rowCount, StringListEntry entry) {
      Rect row = this.listRow(listBox, index);
      if (!(row.bottom() < this.rect.y()) && !(row.y() > this.rect.bottom())) {
         double textLeft = row.x() + 46.0;
         if (this.editing == entry) {
            this.textFieldRow(
               renderer, "editor", this.textField, new Rect(textLeft - 16.0, row.y(), row.right() - textLeft + 16.0, row.height()), 0.0, "New Entry", this.rect
            );
         } else {
            Rect textBox = new Rect(textLeft - 8.0, row.y(), row.right() - textLeft + 8.0, row.height());
            if (this.isHovered(textBox, this.rect, 0)) {
               this.rowHover(renderer, row, index == 0, false);
            }

            this.drawText(
               renderer,
               this.truncate(renderer, entry.text, row.right() - textLeft - 16.0, 14.8),
               textLeft,
               this.textY(renderer, row.y(), row.height(), 14.8),
               14.8,
               PopupScreen.LABEL
            );
            this.addHitWidget(renderer, "row:" + index, textBox, 0.0, () -> this.onEdit(entry), null, this.rect, 0);
         }

         Rect deleteBox = new Rect(row.x() + 10.0, row.y() + (row.height() - 26.0) / 2.0, 26.0, 26.0);
         double centerX = deleteBox.x() + 13.0;
         double centerY = deleteBox.y() + 13.0;
         renderer.drawGlassCircle(this.isHovered(deleteBox, this.rect, 0) ? PopupScreen.RED_HOVERED : PopupScreen.RED, centerX, centerY, 10.0);
         renderer.drawGlassRect(PopupScreen.LABEL, centerX - 5.0, centerY - 1.0, centerX + 5.0, centerY + 1.0, 1.0);
         this.addHitWidget(renderer, "delete:" + index, deleteBox, 13.0, () -> this.onRemove(entry), null, this.rect, 0);
         if (index < rowCount - 1) {
            this.rowSeparator(renderer, row, 46.0);
         }
      }
   }

   private void renderAddRow(GuiRenderer renderer, Rect listBox, int count) {
      Rect row = this.listRow(listBox, count);
      if (!(row.bottom() < this.rect.y())) {
         if (!(row.y() > this.rect.bottom())) {
            boolean canAdd = this.entries.size() < 50;
            if (canAdd && this.isHovered(row, this.rect, 0)) {
               this.rowHover(renderer, row, count == 0, true);
            }

            double centerX = row.x() + 23.0;
            double centerY = row.y() + row.height() / 2.0;
            renderer.drawGlassCircle(canAdd ? PopupScreen.GREEN : PopupScreen.GRAY, centerX, centerY, 10.0);
            renderer.drawIcon("plus", centerX - 6.0, centerY - 6.0, 12.0, PopupScreen.LABEL);
            this.drawText(
               renderer,
               canAdd ? "Add Entry" : "Limit Reached",
               row.x() + 46.0,
               this.textY(renderer, row.y(), row.height(), 14.8),
               14.8,
               canAdd ? PopupScreen.LABEL : PopupScreen.SECONDARY_LABEL
            );
            if (canAdd) {
               this.addHitWidget(renderer, "add", row, 12.0, () -> this.addEntry(), null, this.rect, 0);
            }
         }
      }
   }

   private void startEditing(StringListEntry entry) {
      if (this.editing != entry && this.entries.contains(entry)) {
         this.editing = entry;
         this.editStartText = entry.text;
         this.textField.setText(entry.text);
         this.textField.moveCursorToEnd();
         this.focus("editor");
      }
   }

   private void finishEditing(StringListEntry entry) {
      this.editing = null;
      entry.text = this.textField.getText().trim();
      if (entry.text.isEmpty()) {
         int index = this.entries.indexOf(entry);
         this.entries.remove(entry);
         if (!this.editStartText.isEmpty() && index >= 0) {
            String previousText = this.editStartText;
            Runnable undo = () -> this.onUndoRemove(entry, previousText, index);
            this.showToast("Entry Deleted", "Undo", undo);
         }
      }
   }

   private void addEntry() {
      if (this.entries.size() < 50) {
         StringListEntry entry = new StringListEntry("");
         this.entries.add(entry);
         this.startEditing(entry);
         this.scrollToEnd = true;
      }
   }

   private void removeEntry(StringListEntry entry) {
      int index = this.entries.indexOf(entry);
      if (index >= 0) {
         if (this.editing == entry) {
            this.editing = null;
            super.focus(null);
         }

         this.entries.remove(index);
         if (!entry.text.isEmpty()) {
            String previousText = entry.text;
            Runnable undo = () -> this.onUndoRemove(entry, previousText, index);
            this.showToast("Entry Deleted", "Undo", undo);
         }
      }
   }

   private void restoreEntry(StringListEntry entry, String text, int index) {
      if (this.entries.size() < 50 && !this.entries.contains(entry)) {
         entry.text = text;
         this.entries.add(Math.min(index, this.entries.size()), entry);
      }
   }

   private void save() {
      if (this.editing != null) {
         this.focus(null);
      }

      ArrayList<String> values = new ArrayList<>();

      for (StringListEntry entry : this.entries) {
         if (!entry.text.isBlank()) {
            values.add(entry.text.trim());
         }
      }

      this.setting.setValues(values);
      SkiddyClient.minecraftClient.setScreen(SkiddyClient.skiddyClient.clickGuiScreen);
   }

   private void back() {
      SkiddyClient.minecraftClient.setScreen(SkiddyClient.skiddyClient.clickGuiScreen);
   }

   @Override
   public boolean onScroll(double mouseX, double mouseY, double amount) {
      if (this.rect == null) {
         return false;
      }

      if (!this.rect.contains(mouseX, mouseY)) {
         return false;
      }

      this.scrollTarget += -amount * 46.0;
      this.lastScrollTime = System.currentTimeMillis();
      return true;
   }

   @Override
   public void onFocusMoved(HitWidget widget) {
      if (this.rect != null) {
         Rect box = widget.bounds();
         if (box.y() < this.rect.y()) {
            this.scrollTarget = this.scrollTarget - (this.rect.y() - box.y() + 12.0);
         } else {
            if (box.bottom() > this.rect.bottom()) {
               this.scrollTarget = this.scrollTarget + (box.bottom() - this.rect.bottom() + 12.0);
            }
         }
      }
   }

   @Override
   public boolean onEscape() {
      if (this.editing == null) {
         return false;
      }

      this.focus(null);
      return true;
   }

   @Override
   public boolean onKey(KeyInput keyInput, int keyCode, boolean control) {
      if (control && keyCode == 78) {
         this.addEntry();
         return true;
      } else {
         return false;
      }
   }

   private void onUndoRemove(StringListEntry entry, String text, int index) {
      this.restoreEntry(entry, text, index);
   }

   private void onRemove(StringListEntry entry) {
      this.removeEntry(entry);
   }

   private void onEdit(StringListEntry entry) {
      this.startEditing(entry);
   }
}
