package dev.skiddy.gui.popup;

import dev.skiddy.SkiddyClient;
import dev.skiddy.animation.Animations;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.Rect;
import dev.skiddy.gui.widget.ContextMenuItem;
import dev.skiddy.gui.widget.HitWidget;
import dev.skiddy.gui.widget.TextField;
import dev.skiddy.module.impl.ChatMacro;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.ChatMacroEntry;
import dev.skiddy.setting.ChatMacroSetting;
import dev.skiddy.util.KeyUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;

public class ChatMacroScreen extends PopupScreen {
   private final ChatMacroSetting setting;
   private final List<ChatMacroDraft> drafts = new ArrayList<>();
   private final List<Integer> filtered = new ArrayList<>();
   private final TextField searchField = new TextField("", 64);
   private final TextField messageField = new TextField("", 256);
   private boolean loaded;
   private boolean dirty;
   private boolean detailOpen;
   private boolean wide;
   private int editing = -1;
   private int binding = -1;
   private ChatMacroDraft removedDraft;
   private int removedIndex;
   private Rect listBounds;
   private Rect panel;
   private double listContentHeight;
   private double listScroll;
   private double listScrollTarget;
   private double selectedRow = -1.0;
   private double detailProgress;
   private double detailScroll;
   private double detailScrollTarget;
   private double detailContentHeight;
   private double detailMaxScroll;
   private long lastScrollTime;

   public ChatMacroScreen(ChatMacroSetting setting) {
      super("Chat Macros");
      this.setting = setting;
      this.registerTextField("search", this.searchField);
      this.registerTextField("message", this.messageField);
      this.searchField.setListener(() -> this.onSearchChanged());
      this.messageField.setListener(() -> this.onMessageChanged());
   }

   @Override
   public void init() {
      super.init();
      if (!this.loaded) {
         for (ChatMacroEntry entry : this.setting.copyEntries()) {
            this.drafts.add(new ChatMacroDraft(entry.message, entry.key));
         }

         this.loaded = true;
         if (!this.drafts.isEmpty()) {
            this.select(0);
         }
      }
   }

   @Override
   public void close() {
      this.save();
      SkiddyClient.minecraftClient.setScreen(SkiddyClient.skiddyClient.clickGuiScreen);
   }

   @Override
   public double getPopupWidth() {
      return 880.0;
   }

   @Override
   public double getPopupHeight() {
      return 600.0;
   }

   @Override
   public TextField getTypingTarget() {
      return this.searchField;
   }

   private ChatMacro module() {
      return (ChatMacro)SkiddyClient.skiddyClient.moduleManager.getModule(ChatMacro.class);
   }

   @Override
   public void tick() {
      this.wide = this.popupBounds.width() >= 720.0;
      this.detailProgress = !this.wide && this.detailOpen ? 1.0 : 0.0;
      this.listScroll = Animations.approach(this.listScroll, this.listScrollTarget, 0.12);
      this.detailScroll = Animations.approach(this.detailScroll, this.detailScrollTarget, 0.12);
      if (this.dirty && !this.messageField.isFocused()) {
         this.save();
      }

      String query = this.searchField.getText().strip().toLowerCase(Locale.ROOT);
      this.filtered.clear();

      for (int i = 0; i < this.drafts.size(); i++) {
         if (query.isEmpty() || this.drafts.get(i).message.toLowerCase(Locale.ROOT).contains(query)) {
            this.filtered.add(i);
         }
      }

      int selectedPosition = this.filtered.indexOf(this.editing);
      this.selectedRow = selectedPosition < 0 ? -1.0 : selectedPosition;
   }

   private boolean isDetailAnimating() {
      return this.detailProgress > 0.001 && this.detailProgress < 0.999;
   }

   @Override
   public void renderContent(GuiRenderer renderer) {
      this.listBounds = null;
      this.panel = null;
      if (this.wide) {
         double listWidth = Math.round(this.popupBounds.width() * 0.58);
         Rect detailBounds = new Rect(this.popupBounds.x() + listWidth, this.popupBounds.y(), this.popupBounds.width() - listWidth, this.popupBounds.height());
         this.renderSidePanel(renderer, detailBounds, true);
         this.renderList(renderer, new Rect(this.popupBounds.x(), this.popupBounds.y(), listWidth, this.popupBounds.height()));
         this.renderDetail(renderer, detailBounds);
      } else {
         double slide = this.detailProgress * this.popupBounds.width();
         renderer.pushScissorRectangle(this.popupBounds.x(), this.popupBounds.y(), this.popupBounds.width(), this.popupBounds.height());

         try {
            if (this.detailProgress < 0.999) {
               this.renderList(renderer, new Rect(this.popupBounds.x() - slide, this.popupBounds.y(), this.popupBounds.width(), this.popupBounds.height()));
            }

            if (this.detailProgress > 0.001) {
               this.renderDetail(
                  renderer,
                  new Rect(this.popupBounds.x() + this.popupBounds.width() - slide, this.popupBounds.y(), this.popupBounds.width(), this.popupBounds.height())
               );
            }
         } finally {
            renderer.popScissorRectangle();
         }
      }
   }

   private void renderList(GuiRenderer renderer, Rect bounds) {
      double left = bounds.x() + 24.0;
      double right = bounds.right() - 24.0;
      double top = bounds.y() + 18.0;
      this.drawHeading(renderer, "Chat Macros", left, top);
      double buttonX = right - 32.0;
      if (!this.wide) {
         this.closeButton(renderer, new Rect(buttonX, top + 4.0, 32.0, 32.0));
         buttonX -= 38.0;
      }

      this.iconButton(renderer, "add", "plus", new Rect(buttonX, top + 4.0, 32.0, 32.0), 15.0, () -> this.addMacro());
      double searchY = top + 54.0;
      this.searchField(renderer, "search", this.searchField, new Rect(left, searchY, right - left, 36.0), "Search");
      double headerY = searchY + 50.0;
      this.drawText(renderer, "MACROS", left + 2.0, this.textY(renderer, headerY, 16.0, 11.5), 11.5, PopupScreen.SECONDARY_LABEL);
      String count = this.drafts.size() + " of 50";
      this.drawText(
         renderer, count, right - 2.0 - this.textWidth(renderer, count, 11.5), this.textY(renderer, headerY, 16.0, 11.5), 11.5, PopupScreen.TERTIARY_LABEL
      );
      double listTop = headerY + 24.0;
      Rect list = new Rect(bounds.x() + 12.0, listTop, bounds.width() - 24.0, Math.max(0.0, bounds.bottom() - 14.0 - listTop));
      this.listBounds = list;
      this.listContentHeight = this.filtered.size() * 58.0 - 2.0;
      double maxScroll = Math.max(0.0, this.listContentHeight - list.height());
      this.listScrollTarget = PopupScreen.clamp(this.listScrollTarget, 0.0, maxScroll);
      this.listScroll = PopupScreen.clamp(this.listScroll, 0.0, maxScroll);
      renderer.pushScissorRectangle(list.x(), list.y(), list.width(), list.height());
      boolean emptyState = this.filtered.isEmpty();

      try {
         if (emptyState) {
            boolean searching = !this.searchField.getText().isBlank();
            double centerY = list.y() + Math.min(list.height(), 220.0) / 2.0;
            this.drawLabel(
               renderer, searching ? "No Results" : "No Macros", new Rect(list.x(), centerY - 22.0, list.width(), 22.0), 14.8, PopupScreen.LABEL, true
            );
            this.drawLabel(
               renderer,
               searching ? "Try different words." : "Macros you add appear here.",
               new Rect(list.x(), centerY + 2.0, list.width(), 20.0),
               12.5,
               PopupScreen.SECONDARY_LABEL,
               false
            );
         } else {
            if (this.selectedRow >= 0.0) {
               double selectedY = list.y() + this.selectedRow * 58.0 - this.listScroll;
               renderer.drawGlassRect(PopupScreen.ACCENT, list.x(), selectedY, list.right(), selectedY + 56.0, 12.0);
            }

            for (int i = 0; i < this.filtered.size(); i++) {
               double rowTop = list.y() + i * 58.0 - this.listScroll;
               if (!(rowTop + 56.0 <= list.y()) && !(rowTop >= list.bottom())) {
                  this.renderRow(renderer, this.filtered.get(i), new Rect(list.x(), rowTop, list.width(), 56.0), list);
               }
            }
         }
      } finally {
         renderer.popScissorRectangle();
      }

      if (!emptyState) {
         this.scrollbar(renderer, list, this.listScroll, maxScroll, this.listContentHeight, this.lastScrollTime);
      }
   }

   private void renderRow(GuiRenderer renderer, int index, Rect row, Rect list) {
      ChatMacroDraft draft = this.drafts.get(index);
      boolean selected = index == this.editing;
      this.addHitWidget(renderer, "row:" + index, row, 12.0, () -> this.onRowClick(index), null, list, 0);
      if (!selected && this.isHovered(row, list, 0)) {
         renderer.drawGlassRect(PopupScreen.ROW_HOVER, row.x(), row.y(), row.right(), row.bottom(), 12.0);
      }

      boolean capturing = index == this.binding;
      String keyLabel = capturing ? "Press a Key…" : keyName(draft.keyCode);
      double keyWidth = Math.max(40.0, this.boldTextWidth(renderer, keyLabel, 12.5) + 20.0);
      Rect keyBox = new Rect(row.right() - 14.0 - keyWidth, row.y() + 15.0, keyWidth, 26.0);
      double nameWidth = keyBox.x() - row.x() - 30.0;
      String name = draft.message.isBlank() ? "Untitled Macro" : draft.message;
      this.drawText(
         renderer, this.truncate(renderer, name, nameWidth, 14.8), row.x() + 16.0, this.textY(renderer, row.y() + 9.0, 22.0, 14.8), 14.8, PopupScreen.LABEL
      );
      String type = draft.message.startsWith("/") ? "Command" : "Chat Message";
      this.drawText(
         renderer,
         type,
         row.x() + 16.0,
         this.textY(renderer, row.y() + 31.0, 18.0, 12.5),
         12.5,
         selected ? PopupScreen.SELECTED_SECONDARY_LABEL : PopupScreen.SECONDARY_LABEL
      );
      boolean unbound = draft.keyCode == -1 && !capturing;
      renderer.drawGlassRect(selected ? PopupScreen.SELECTED_FILL : PopupScreen.FILL, keyBox.x(), keyBox.y(), keyBox.right(), keyBox.bottom(), 7.0);
      Color keyColor;
      if (selected) {
         keyColor = PopupScreen.LABEL;
      } else {
         keyColor = capturing ? PopupScreen.LINK : (unbound ? PopupScreen.TERTIARY_LABEL : PopupScreen.LABEL);
      }

      this.drawLabel(renderer, keyLabel, keyBox, 12.5, keyColor, !unbound);
   }

   private void renderDetail(GuiRenderer renderer, Rect panel) {
      this.panel = panel;
      double left = panel.x() + 24.0;
      double width = panel.width() - 48.0;
      double top = panel.y() + 60.0;
      renderer.pushScissorRectangle(panel.x(), panel.y() + 56.0, panel.width(), panel.height() - 56.0);

      try {
         double contentY = top - this.detailScroll;
         double sectionBottom = this.editing >= 0 && this.editing < this.drafts.size()
            ? this.renderEditor(renderer, left, contentY, width)
            : this.renderEmptyDetail(renderer, left, contentY, width);
         double optionsBottom = this.renderOptions(renderer, left, sectionBottom + 28.0, width);
         this.detailContentHeight = optionsBottom + this.detailScroll - top + 20.0;
      } finally {
         renderer.popScissorRectangle();
      }

      double var18 = Math.max(0.0, this.detailContentHeight - (panel.bottom() - top));
      this.detailMaxScroll = var18;
      this.detailScrollTarget = PopupScreen.clamp(this.detailScrollTarget, 0.0, this.detailMaxScroll);
      this.detailScroll = PopupScreen.clamp(this.detailScroll, 0.0, this.detailMaxScroll);
      if (!this.wide) {
         this.backButton(renderer, new Rect(panel.x() + 14.0, panel.y() + 20.0, 130.0, 32.0), "Macros", () -> this.closeDetail());
      }

      this.closeButton(renderer, new Rect(panel.right() - 52.0, panel.y() + 20.0, 32.0, 32.0));
   }

   private double renderEditor(GuiRenderer renderer, double left, double top, double width) {
      ChatMacroDraft draft = this.drafts.get(this.editing);
      double messageY = this.sectionHeader(renderer, "MESSAGE", left, top);
      Rect messageBox = new Rect(left, messageY, width, 46.0);
      this.card(renderer, messageBox);
      this.messageField.setPlaceholder("Message or /command");
      double fieldTextY = renderer.centerTextY(messageBox.y(), messageBox.height());
      this.messageField.renderText(renderer, left + 16.0, fieldTextY, width - 32.0);
      this.addHitWidget(renderer, "message", messageBox, 12.0, null, this.messageField, this.panel, 0);
      double hintBottom = this.paragraph(
         renderer, "Start with / to run a command instead of sending a message.", left + 16.0, messageBox.bottom() + 8.0, width - 32.0
      );
      double shortcutY = this.sectionHeader(renderer, "SHORTCUT", left, hintBottom + 22.0);
      boolean bound = draft.keyCode != -1;
      int rows = bound ? 2 : 1;
      Rect shortcutBox = new Rect(left, shortcutY, width, rows * 46.0);
      this.card(renderer, shortcutBox);
      boolean capturing = this.binding == this.editing;
      String keyLabel = capturing ? "Press a Key…" : keyName(draft.keyCode);
      Color keyColor = capturing ? PopupScreen.LINK : PopupScreen.SECONDARY_LABEL;
      this.valueRow(renderer, shortcutBox, rows, "key", "Key", keyLabel, keyColor, this::toggleSelectedBinding);
      if (bound) {
         Rect clearRow = this.listRow(shortcutBox, 1);
         if (this.isHovered(clearRow, this.panel, 0)) {
            this.rowHover(renderer, clearRow, false, true);
         }

         this.drawText(renderer, "Clear Shortcut", clearRow.x() + 16.0, this.textY(renderer, clearRow.y(), clearRow.height(), 14.8), 14.8, PopupScreen.LINK);
         this.addHitWidget(renderer, "clear-key", clearRow, 12.0, () -> this.clearSelectedKey(), null, this.panel, 0);
      }

      double helpBottom = this.paragraph(
         renderer,
         capturing
            ? "Press any key or mouse button. Backspace clears it and Esc cancels."
            : "Each key belongs to one macro, so assigning it here takes it from any other.",
         left + 16.0,
         shortcutBox.bottom() + 8.0,
         width - 32.0
      );
      Rect deleteBox = new Rect(left, helpBottom + 18.0, width, 46.0);
      this.destructiveButton(renderer, "delete", deleteBox, "Delete Macro", this::deleteSelected, this.panel);
      return deleteBox.bottom();
   }

   private void valueRow(GuiRenderer renderer, Rect box, int rows, String id, String label, String value, Color valueColor, Runnable action) {
      int rowIndex = 0;
      Rect row = this.listRow(box, rowIndex);
      if (this.isHovered(row, this.panel, 0)) {
         this.rowHover(renderer, row, true, rowIndex == rows - 1);
      }

      this.drawText(renderer, label, row.x() + 16.0, this.textY(renderer, row.y(), row.height(), 14.8), 14.8, PopupScreen.LABEL);
      double valueWidth = this.textWidth(renderer, value, 14.8);
      this.drawText(renderer, value, row.right() - 16.0 - valueWidth, this.textY(renderer, row.y(), row.height(), 14.8), 14.8, valueColor);
      if (rowIndex < rows - 1) {
         this.rowSeparator(renderer, row, 16.0);
      }

      this.addHitWidget(renderer, id, row, 12.0, action, null, this.panel, 0);
   }

   private double renderEmptyDetail(GuiRenderer renderer, double left, double top, double width) {
      renderer.drawIcon("keybinds", left + (width - 44.0) / 2.0, top + 8.0, 44.0, PopupScreen.TERTIARY_LABEL);
      double titleY = top + 70.0;
      this.drawLabel(renderer, "No Macros Yet", new Rect(left, titleY, width, 26.0), 19.5, PopupScreen.LABEL, true);
      double y = titleY + 30.0;

      for (String element : this.wrap(renderer, "Send a chat message or run a command with a single key.", width - 24.0, 13.5)) {
         this.drawLabel(renderer, element, new Rect(left, y, width, 20.0), 13.5, PopupScreen.SECONDARY_LABEL, false);
         y += 20.0;
      }

      this.accentButton(renderer, "empty-add", new Rect(left + (width - 170.0) / 2.0, y + 16.0, 170.0, 42.0), "Add Macro", () -> this.addMacro(), this.panel);
      return y + 58.0;
   }

   private double renderOptions(GuiRenderer renderer, double left, double top, double width) {
      ChatMacro chatMacro = this.module();
      double sectionY = this.sectionHeader(renderer, "OPTIONS", left, top);
      Rect box = new Rect(left, sectionY, width, 46.0);
      this.card(renderer, box);
      Rect clip = this.panel;
      Runnable toggle = () -> toggleWorkInGuis(chatMacro);
      boolean enabled = chatMacro.workInGuis.isValue();
      this.switchRow(renderer, box, 0, 1, "work-in-guis", "Work in Menus", "Also runs while most menus are open", enabled, toggle, clip);
      return box.bottom();
   }

   private static String keyName(int keyCode) {
      return keyCode == -1 ? "None" : KeyUtils.getKeyName(keyCode);
   }

   private void save() {
      this.dirty = false;
      ArrayList<ChatMacroEntry> entries = new ArrayList<>();

      for (ChatMacroDraft draft : this.drafts) {
         if (!draft.message.isBlank()) {
            entries.add(new ChatMacroEntry(draft.message.strip(), draft.keyCode));
         }
      }

      this.setting.setEntries(entries);
      SkiddyClient.skiddyClient.getConfigService().saveActiveConfig();
   }

   private void select(int index) {
      if (index >= 0 && index < this.drafts.size()) {
         if (this.dirty) {
            this.save();
         }

         if (this.editing != index) {
            this.detailScrollTarget = 0.0;
            this.detailScroll = 0.0;
         }

         this.editing = index;
         this.binding = -1;
         this.messageField.setText(this.drafts.get(index).message);
         this.messageField.moveCursorToEnd();
         if (!this.wide) {
            this.detailOpen = true;
         }
      }
   }

   private void moveSelection(int delta) {
      if (!this.filtered.isEmpty()) {
         int position = this.filtered.indexOf(this.editing);
         int target = position < 0 ? 0 : Math.max(0, Math.min(this.filtered.size() - 1, position + delta));
         this.select(this.filtered.get(target));
         if (!this.wide) {
            this.detailOpen = false;
         }

         if (this.listBounds != null) {
            double rowTop = target * 58.0;
            if (rowTop < this.listScrollTarget) {
               this.listScrollTarget = rowTop;
            } else if (rowTop + 56.0 > this.listScrollTarget + this.listBounds.height()) {
               this.listScrollTarget = rowTop + 56.0 - this.listBounds.height();
            }

            this.lastScrollTime = System.currentTimeMillis();
         }
      }
   }

   private void addMacro() {
      if (this.drafts.size() >= 50) {
         AlertDialog alert = new AlertDialog("Macro Limit Reached").message("You can keep up to 50 macros. Delete one to add another.").buttons(null, "OK");
         this.showAlert(alert);
      } else {
         this.searchField.clear();
         this.drafts.add(new ChatMacroDraft("New Macro", -1));
         this.select(this.drafts.size() - 1);
         this.save();
         this.focus("message");
         this.listScrollTarget = Math.max(0.0, this.drafts.size() * 58.0);
      }
   }

   private void delete(int index) {
      if (index >= 0 && index < this.drafts.size()) {
         if (this.dirty) {
            this.save();
         }

         this.removedDraft = this.drafts.remove(index);
         this.removedIndex = index;
         this.binding = -1;
         this.editing = -1;
         this.focus(null);
         this.save();
         if (!this.drafts.isEmpty()) {
            this.select(Math.min(index, this.drafts.size() - 1));
         }

         if (!this.wide) {
            this.detailOpen = false;
         }

         this.showToast("Macro deleted", "Undo", () -> this.undoDelete());
      }
   }

   private void undoDelete() {
      if (this.removedDraft != null && this.drafts.size() < 50) {
         int index = Math.min(this.removedIndex, this.drafts.size());
         if (this.removedDraft.keyCode != -1) {
            for (ChatMacroDraft draft : this.drafts) {
               if (draft.keyCode == this.removedDraft.keyCode) {
                  this.removedDraft.keyCode = -1;
               }
            }
         }

         this.drafts.add(index, this.removedDraft);
         this.removedDraft = null;
         this.select(index);
         this.save();
         this.showToast("Macro restored", false);
      }
   }

   private void toggleBinding(int index) {
      if (index >= 0 && index < this.drafts.size()) {
         if (this.editing != index) {
            this.select(index);
         }

         this.focus(null);
         this.binding = this.binding == index ? -1 : index;
      }
   }

   private void clearKey(int index, int keyCode) {
      if (index >= 0 && index < this.drafts.size()) {
         if (keyCode != -1) {
            for (int i = 0; i < this.drafts.size(); i++) {
               if (i != index && this.drafts.get(i).keyCode == keyCode) {
                  this.drafts.get(i).keyCode = -1;
               }
            }
         }

         this.drafts.get(index).keyCode = keyCode;
         this.binding = -1;
         this.save();
      }
   }

   private void openRowMenu(int index, double mouseX, double mouseY) {
      ArrayList<ContextMenuItem> entries = new ArrayList<>();
      entries.add(new ContextMenuItem("assign", "Assign Key", "keybinds", false, false, () -> this.onMenuAssignKey(index)));
      if (this.drafts.get(index).keyCode != -1) {
         entries.add(new ContextMenuItem("clear", "Clear Key", "x", false, false, () -> this.onMenuClearKey(index)));
      }

      entries.add(new ContextMenuItem("delete", "Delete", "trash", true, true, () -> this.onMenuDelete(index)));
      this.openMenu(entries, mouseX, mouseY, false);
   }

   @Override
   public boolean onClick(HitWidget clicked, int button, boolean doubleClick, double mouseX, double mouseY) {
      if (this.isDetailAnimating()) {
         return true;
      }

      if (this.binding >= 0) {
         if (button != 0) {
            this.clearKey(this.binding, button);
            return true;
         }

         if (clicked == null || !clicked.id().equals("key")) {
            this.binding = -1;
         }
      }

      if (clicked != null && clicked.id().startsWith("row:")) {
         int row = Integer.parseInt(clicked.id().substring(4));
         if (button == 1) {
            clicked.action().run();
            if (!this.wide) {
               this.detailOpen = false;
            }

            this.openRowMenu(row, mouseX, mouseY);
            return true;
         } else if (button == 0 && doubleClick) {
            clicked.action().run();
            this.focus("message");
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   @Override
   public boolean onScroll(double mouseX, double mouseY, double amount) {
      if (this.listBounds != null && this.listBounds.contains(mouseX, mouseY)) {
         this.listScrollTarget = PopupScreen.clamp(this.listScrollTarget - amount * 58.0, 0.0, Math.max(0.0, this.listContentHeight - this.listBounds.height()));
         this.lastScrollTime = System.currentTimeMillis();
         return true;
      } else if (this.panel != null && this.panel.contains(mouseX, mouseY)) {
         this.detailScrollTarget = PopupScreen.clamp(this.detailScrollTarget - amount * 48.0, 0.0, this.detailMaxScroll);
         return true;
      } else {
         return false;
      }
   }

   @Override
   public boolean onEscape() {
      if (this.binding >= 0) {
         this.binding = -1;
         return true;
      } else if (this.searchField.isFocused() || this.messageField.isFocused()) {
         this.focus(null);
         return true;
      } else if (!this.wide && this.detailOpen) {
         this.detailOpen = false;
         return true;
      } else {
         return false;
      }
   }

   @Override
   public boolean onKey(KeyInput keyInput, int keyCode, boolean ctrlDown) {
      if (this.binding >= 0) {
         this.clearKey(this.binding, keyCode != 259 && keyCode != 261 ? keyCode : -1);
         return true;
      }

      boolean enter = keyCode == 257 || keyCode == 335;
      if (this.searchField.isFocused()) {
         if (!enter && keyCode != 264) {
            return false;
         }

         this.focus(null);
         if (keyCode == 264) {
            this.moveSelection(1);
         }

         return true;
      } else if (this.messageField.isFocused()) {
         if (enter) {
            this.focus(null);
            return true;
         } else {
            return false;
         }
      } else {
         if (ctrlDown && keyCode == 70) {
            this.focus("search");
            this.searchField.moveCursorToEnd();
            return true;
         }

         if (ctrlDown && keyCode == 78) {
            this.addMacro();
            return true;
         }

         if (enter) {
            if (this.keyboardFocus && this.focusedId != null) {
               return false;
            }

            if (this.editing >= 0) {
               this.focus("message");
               this.messageField.moveCursorToEnd();
               return true;
            }
         }

         if (keyCode != 265 && keyCode != 264) {
            if ((keyCode == 261 || keyCode == 259) && this.editing >= 0) {
               this.delete(this.editing);
               return true;
            } else {
               return false;
            }
         } else {
            this.moveSelection(keyCode == 265 ? -1 : 1);
            return true;
         }
      }
   }

   @Override
   public boolean onChar(CharInput charInput) {
      return this.binding >= 0;
   }

   @Override
   public void onFocusMoved(HitWidget focused) {
      if (this.panel != null && focused.clip() == this.panel) {
         if (focused.bounds().y() < this.panel.y() + 56.0) {
            this.detailScrollTarget = this.detailScrollTarget - (this.panel.y() + 56.0 - focused.bounds().y() + 12.0);
         } else {
            if (focused.bounds().bottom() > this.panel.bottom()) {
               this.detailScrollTarget = this.detailScrollTarget + (focused.bounds().bottom() - this.panel.bottom() + 12.0);
            }
         }
      }
   }

   private void onMenuDelete(int index) {
      this.delete(index);
   }

   private void onMenuClearKey(int index) {
      this.clearKey(index, -1);
   }

   private void onMenuAssignKey(int index) {
      this.toggleBinding(index);
   }

   private static void toggleWorkInGuis(ChatMacro chatMacro) {
      chatMacro.workInGuis.toggle();
      SkiddyClient.skiddyClient.getConfigService().saveActiveConfig();
   }

   private void deleteSelected() {
      this.delete(this.editing);
   }

   private void clearSelectedKey() {
      this.clearKey(this.editing, -1);
   }

   private void toggleSelectedBinding() {
      this.toggleBinding(this.editing);
   }

   private void closeDetail() {
      this.detailOpen = false;
   }

   private void onRowClick(int index) {
      this.select(index);
   }

   private void onMessageChanged() {
      if (this.editing >= 0 && this.editing < this.drafts.size()) {
         this.drafts.get(this.editing).message = this.messageField.getText();
         this.dirty = true;
      }
   }

   private void onSearchChanged() {
      this.listScrollTarget = 0.0;
   }
}
