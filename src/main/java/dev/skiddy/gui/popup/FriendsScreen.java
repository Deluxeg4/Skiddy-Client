package dev.skiddy.gui.popup;

import dev.skiddy.SkiddyClient;
import dev.skiddy.animation.Animations;
import dev.skiddy.config.ProfileService;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.Rect;
import dev.skiddy.gui.widget.ContextMenuItem;
import dev.skiddy.gui.widget.HitWidget;
import dev.skiddy.gui.widget.TextField;
import dev.skiddy.module.impl.FriendsModule;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.BooleanSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Keyboard;
import net.minecraft.client.input.KeyInput;

public class FriendsScreen extends PopupScreen {
   private static final Color[] AVATAR_COLORS = new Color[]{
      new Color(10, 132, 255),
      new Color(94, 92, 230),
      new Color(191, 90, 242),
      new Color(255, 55, 95),
      new Color(255, 159, 10),
      new Color(48, 176, 199),
      new Color(48, 209, 88)
   };
   private final TextField textField = new TextField("", 32);
   private List<FriendEntry> entries = List.of();
   private long entriesRevision = -1L;
   private String entriesQuery = "";
   private int friendCount;
   private String name;
   private String removedName;
   private int removedIndex;
   private boolean detailOpen;
   private boolean wide;
   private Rect listBounds;
   private Rect bounds;
   private double listContentHeight;
   private double listScroll;
   private double listScrollTarget;
   private double selectedY = -1.0;
   private double detailProgress;
   private double detailScroll;
   private double detailScrollTarget;
   private double detailMaxScroll;
   private double detailContentHeight;
   private long lastScrollTime;

   public FriendsScreen() {
      super("Friends");
      this.registerTextField("search", this.textField);
      this.textField.setListener(() -> this.onSearchChanged());
   }

   private FriendsModule module() {
      return (FriendsModule)SkiddyClient.skiddyClient.moduleManager.getModule(FriendsModule.class);
   }

   private void saveConfig() {
      ProfileService target = SkiddyClient.skiddyClient.getConfigService();
      target.saveActiveConfig();
   }

   @Override
   public void close() {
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
      return this.textField;
   }

   @Override
   public void tick() {
      this.wide = !(this.popupBounds.width() < 720.0);
      this.detailProgress = this.wide ? 0.0 : (this.detailOpen ? 1.0 : 0.0);
      this.listScroll = Animations.approach(this.listScroll, this.listScrollTarget, 0.12);
      this.detailScroll = Animations.approach(this.detailScroll, this.detailScrollTarget, 0.12);
      this.refreshEntries();
      if (this.name != null && !this.isFriend(this.name)) {
         this.name = null;
      }

      if (this.name == null) {
         this.name = this.firstName();
      }

      FriendEntry entry = this.entry(this.name);
      this.selectedY = entry != null ? entry.y() : -1.0;
   }

   private boolean isDetailAnimating() {
      return this.detailProgress > 0.001 && this.detailProgress < 0.999;
   }

   @Override
   public void renderContent(GuiRenderer renderer) {
      this.listBounds = null;
      this.bounds = null;
      if (this.wide) {
         long listWidth = Math.round(this.popupBounds.width() * 0.54);
         Rect detailBounds = new Rect(this.popupBounds.x() + listWidth, this.popupBounds.y(), this.popupBounds.width() - listWidth, this.popupBounds.height());
         this.renderSidePanel(renderer, detailBounds, true);
         Rect listBounds = new Rect(this.popupBounds.x(), this.popupBounds.y(), listWidth, this.popupBounds.height());
         this.renderList(renderer, listBounds);
         this.renderDetail(renderer, detailBounds);
      } else {
         double slide = this.detailProgress;
         double width = this.popupBounds.width();
         renderer.pushScissorRectangle(this.popupBounds.x(), this.popupBounds.y(), this.popupBounds.width(), this.popupBounds.height());

         try {
            double progress = this.detailProgress;
            double offset = width * slide;
            if (progress < 0.999) {
               Rect listBounds = new Rect(this.popupBounds.x() - offset, this.popupBounds.y(), this.popupBounds.width(), this.popupBounds.height());
               this.renderList(renderer, listBounds);
            }

            if (this.detailProgress > 0.001) {
               Rect detailBounds = new Rect(
                  this.popupBounds.width() + this.popupBounds.x() - offset, this.popupBounds.y(), this.popupBounds.width(), this.popupBounds.height()
               );
               this.renderDetail(renderer, detailBounds);
            }
         } finally {
            renderer.popScissorRectangle();
         }
      }
   }

   private void renderList(GuiRenderer renderer, Rect bounds) {
      double x = bounds.x();
      double right = bounds.right();
      double y = bounds.y();
      this.drawHeading(renderer, "Friends", x + 24.0, y + 18.0);
      double headerY = y + 18.0;
      double headerX = x + 24.0;
      double searchRight = right - 24.0;
      double buttonX = right - 24.0 - 32.0;
      if (!this.wide) {
         Rect closeBounds = new Rect(buttonX, headerY + 4.0, 32.0, 32.0);
         this.closeButton(renderer, closeBounds);
         buttonX += -38.0;
      }

      Rect addBounds = new Rect(buttonX, headerY + 4.0, 32.0, 32.0);
      this.iconButton(renderer, "add", "plus", addBounds, 15.0, this::openAdd);
      double searchY = headerY + 54.0;
      Rect searchBounds = new Rect(headerX, searchY, searchRight - headerX, 36.0);
      this.searchField(renderer, "search", this.textField, searchBounds, "Search");
      double listX = bounds.x();
      double listWidth = bounds.width();
      double bottom = bounds.bottom();
      double listTop = searchY + 50.0;
      Rect list = new Rect(listX + 12.0, listTop, listWidth - 24.0, Math.max(0.0, bottom - 14.0 - listTop));
      this.listBounds = list;
      double contentHeight = 0.0;
      if (!this.entries.isEmpty()) {
         double lastTop = this.entries.getLast().y();
         double lastHeight = this.entries.getLast().height();
         contentHeight = lastHeight + lastTop + 44.0;
      }

      this.listContentHeight = contentHeight;
      double maxScroll = Math.max(0.0, this.listContentHeight - list.height());
      this.listScrollTarget = PopupScreen.clamp(this.listScrollTarget, 0.0, maxScroll);
      this.listScroll = PopupScreen.clamp(this.listScroll, 0.0, maxScroll);
      renderer.pushScissorRectangle(list.x(), list.y(), list.width(), list.height());

      label101: {
         try {
            if (!this.entries.isEmpty()) {
               if (!(this.selectedY < 0.0)) {
                  double listY = list.y();
                  double selectedTop = this.selectedY + listY - this.listScroll;
                  renderer.drawGlassRect(PopupScreen.ACCENT, list.x(), selectedTop, list.right(), selectedTop + 48.0, 12.0);
               }

               for (FriendEntry row : this.entries) {
                  double listY = list.y();
                  double rowOffset = row.y();
                  double rowTop = rowOffset + listY - this.listScroll;
                  double rowHeight = row.height();
                  double clipTop = list.y();
                  int order = (!(rowHeight + rowTop <= clipTop) ? 1 : 0) - (!(clipTop <= rowHeight + rowTop) ? 1 : 0);
                  if (order > 0 && list.bottom() > rowTop) {
                     if (row.name() == null) {
                        String header = row.header();
                        double textX = list.x() + 14.0;
                        double headerHeight = row.height();
                        double textY = this.textY(renderer, rowTop + 6.0, headerHeight - 6.0, 12.5);
                        this.drawBoldText(renderer, header, textX, textY, 12.5, PopupScreen.SECONDARY_LABEL);
                     } else {
                        String name = row.name();
                        Rect rowBounds = new Rect(list.x(), rowTop, list.width(), 48.0);
                        this.renderRow(renderer, name, rowBounds, list);
                     }
                  }
               }

               double listY = list.y();
               double lastTop = this.entries.getLast().y();
               double lastHeight = this.entries.getLast().height();
               double footerTop = lastHeight + (lastTop + listY) - this.listScroll;
               String countText;
               if (this.friendCount == 1) {
                  countText = "1 Friend";
               } else {
                  countText = this.friendCount + " Friends";
               }

               Rect footerBounds = new Rect(list.x(), footerTop + 8.0, list.width(), 28.0);
               this.drawLabel(renderer, countText, footerBounds, 12.5, PopupScreen.SECONDARY_LABEL, false);
               break label101;
            }

            this.renderListEmpty(renderer, list);
         } finally {
            renderer.popScissorRectangle();
         }

         return;
      }

      double var62 = this.listScroll;
      double var65 = this.listContentHeight;
      long var67 = this.lastScrollTime;
      this.scrollbar(renderer, list, var62, maxScroll, var65, var67);
   }

   private void renderRow(GuiRenderer renderer, String name, Rect row, Rect clip) {
      boolean selected = name.equals(this.name);
      String rowId = "row:" + name;
      Runnable onClick = () -> this.onRowClick(name);
      this.addHitWidget(renderer, rowId, row, 12.0, onClick, null, clip, 0);
      if (!selected && this.isHovered(row, clip, 0)) {
         renderer.drawGlassRect(PopupScreen.ROW_HOVER, row.x(), row.y(), row.right(), row.bottom(), 12.0);
      }

      double x = row.x();
      double y = row.y();
      double height = row.height();
      Color avatarColor = avatarColor(name);
      String initial = PopupScreen.initial(name);
      this.avatar(renderer, x + 28.0, height * 0.5 + y, 16.0, avatarColor, initial, 13.5);
      double width = row.width();
      String text = this.truncate(renderer, name, width - 70.0, 14.8);
      double textX = row.x();
      double textY = row.y();
      double textHeight = row.height();
      double textTop = this.textY(renderer, textY, textHeight, 14.8);
      this.drawText(renderer, text, textX + 54.0, textTop, 14.8, PopupScreen.LABEL);
   }

   private void renderListEmpty(GuiRenderer renderer, Rect bounds) {
      double centerY = bounds.y() + Math.min(bounds.height(), 220.0) * 0.5;
      boolean hasQuery = !this.textField.getText().isBlank();
      String title = !hasQuery ? "No Friends" : "No Results";
      Rect titleBounds = new Rect(bounds.x(), centerY - 22.0, bounds.width(), 22.0);
      this.drawLabel(renderer, title, titleBounds, 14.8, PopupScreen.LABEL, true);
      String hint = hasQuery ? "Try a different name." : "Players you add appear here.";
      Rect hintBounds = new Rect(bounds.x(), centerY + 2.0, bounds.width(), 20.0);
      this.drawLabel(renderer, hint, hintBounds, 12.5, PopupScreen.SECONDARY_LABEL, false);
   }

   private void renderDetail(GuiRenderer renderer, Rect bounds) {
      this.bounds = bounds;
      double x = bounds.x();
      double width = bounds.width();
      double y = bounds.y();
      renderer.pushScissorRectangle(bounds.x(), bounds.y() + 56.0, bounds.width(), bounds.height() - 56.0);

      double contentTop;
      try {
         double scroll = this.detailScroll;
         double contentX = x + 24.0;
         double contentWidth = width - 48.0;
         contentTop = y + 60.0;
         double contentY = y + 60.0 - scroll;
         double sectionEnd;
         if (this.name == null) {
            sectionEnd = this.renderActions(renderer, contentX, contentY, contentWidth);
         } else {
            sectionEnd = this.renderHeader(renderer, this.name, contentX, contentY, contentWidth);
         }

         double preferencesEnd = this.renderPreferences(renderer, contentX, sectionEnd + 28.0, contentWidth);
         this.detailContentHeight = this.detailScroll + preferencesEnd - contentTop + 20.0;
      } finally {
         renderer.popScissorRectangle();
      }

      this.detailMaxScroll = Math.max(0.0, this.detailContentHeight - (bounds.bottom() - contentTop));
      this.detailScrollTarget = PopupScreen.clamp(this.detailScrollTarget, 0.0, this.detailMaxScroll);
      this.detailScroll = PopupScreen.clamp(this.detailScroll, 0.0, this.detailMaxScroll);
      if (!this.wide) {
         Rect backBounds = new Rect(bounds.x() + 14.0, bounds.y() + 20.0, 110.0, 32.0);
         this.backButton(renderer, backBounds, "Friends", this::closeDetail);
      }

      Rect closeBounds = new Rect(bounds.right() - 52.0, bounds.y() + 20.0, 32.0, 32.0);
      this.closeButton(renderer, closeBounds);
   }

   private double renderHeader(GuiRenderer renderer, String name, double x, double y, double width) {
      Color avatarColor = avatarColor(name);
      String initial = PopupScreen.initial(name);
      this.avatar(renderer, 0.5 * width + x, y + 44.0, 44.0, avatarColor, initial, 36.0);
      double top = y + 102.0;
      this.drawLabel(renderer, name, new Rect(x, top, width, 28.0), 22.0, PopupScreen.LABEL, true);
      this.drawLabel(renderer, "Friend", new Rect(x, top + 28.0, width, 18.0), 12.8, PopupScreen.SECONDARY_LABEL, false);
      double buttonY = top + 64.0;
      double buttonWidth = (width - 16.0) / 3.0;
      Rect renameBounds = new Rect(x, buttonY, buttonWidth, 58.0);
      this.actionButton(renderer, "rename", renameBounds, "edit", "Rename", PopupScreen.LINK, () -> this.onMenuRename(name));
      Rect copyBounds = new Rect(buttonWidth + x + 8.0, buttonY, buttonWidth, 58.0);
      this.actionButton(renderer, "copy", copyBounds, "copy", "Copy Name", PopupScreen.LINK, () -> this.onMenuCopy(name));
      Rect removeBounds = new Rect(buttonWidth + 8.0 + (buttonWidth + 8.0) + x, buttonY, buttonWidth, 58.0);
      this.actionButton(renderer, "remove", removeBounds, "trash", "Remove", PopupScreen.RED, () -> this.removeFriend(name));
      return buttonY + 58.0;
   }

   private void actionButton(GuiRenderer renderer, String id, Rect bounds, String icon, String label, Color color, Runnable onClick) {
      boolean hovered = this.isHovered(bounds, this.bounds, 0);
      renderer.drawGlassRect(hovered ? PopupScreen.FILL_HOVERED : PopupScreen.FILL, bounds.x(), bounds.y(), bounds.right(), bounds.bottom(), 12.0);
      renderer.drawIcon(icon, bounds.x() + (bounds.width() - 18.0) * 0.5, bounds.y() + 11.0, 18.0, color);
      Rect labelBounds = new Rect(bounds.x(), bounds.y() + 33.0, bounds.width(), 16.0);
      this.drawLabel(renderer, label, labelBounds, 11.8, color, false);
      this.addHitWidget(renderer, id, bounds, 12.0, onClick, null, this.bounds, 0);
   }

   private double renderActions(GuiRenderer renderer, double x, double y, double width) {
      FriendsModule module = this.module();
      boolean noFriends = module.friends.size() == 0;
      renderer.drawIcon("friend", (width - 44.0) * 0.5 + x, y + 8.0, 44.0, PopupScreen.TERTIARY_LABEL);
      String title = !noFriends ? "No Friend Selected" : "No Friends Yet";
      double titleY = y + 70.0;
      this.drawLabel(renderer, title, new Rect(x, titleY, width, 26.0), 19.5, PopupScreen.LABEL, true);
      List<String> lines = this.wrap(
         renderer, noFriends ? "Add players you trust so combat modules leave them alone." : "Choose a friend from the list.", width - 24.0, 13.5
      );
      double lineY = titleY + 30.0;

      for (String line : lines) {
         this.drawLabel(renderer, line, new Rect(x, lineY, width, 20.0), 13.5, PopupScreen.SECONDARY_LABEL, false);
         lineY += 20.0;
      }

      if (!noFriends) {
         return lineY;
      }

      Rect addBounds = new Rect((width - 170.0) * 0.5 + x, lineY + 16.0, 170.0, 42.0);
      this.accentButton(renderer, "empty-add", addBounds, "Add Friend", () -> this.openAdd(), this.bounds);
      return lineY + 58.0;
   }

   private double renderPreferences(GuiRenderer renderer, double x, double y, double width) {
      FriendsModule module = this.module();
      double sectionY = this.sectionHeader(renderer, "PREFERENCES", x, y);
      Rect section = new Rect(x, sectionY, width, 138.0);
      this.card(renderer, section);
      boolean antiAttack = module.antiAttack.isValue();
      this.switchRow(
         renderer, section, 0, 3, "anti-attack", "Anti Attack", "Doesn't let you hit friends", antiAttack, () -> this.toggleAntiAttack(module), this.bounds
      );
      boolean antiTrigger = module.antiTriggerBot.isValue();
      this.switchRow(
         renderer,
         section,
         1,
         3,
         "anti-trigger",
         "Anti Trigger Bot",
         "Disables aim assist for friends",
         antiTrigger,
         () -> this.toggleAntiTriggerBot(module),
         this.bounds
      );
      boolean greenHitbox = module.greenHitbox.isValue();
      this.switchRow(
         renderer,
         section,
         2,
         3,
         "green-hitbox",
         "Green Hitboxes",
         "Shows friends' hitboxes in green",
         greenHitbox,
         () -> this.toggleGreenHitbox(module),
         this.bounds
      );
      return this.paragraph(renderer, "These apply to every player on your list.", x + 16.0, section.bottom() + 8.0, width - 32.0);
   }

   private static Color avatarColor(String name) {
      Color[] palette = AVATAR_COLORS;
      int hash = name.toLowerCase(Locale.ROOT).hashCode();
      return palette[Math.floorMod(hash, AVATAR_COLORS.length)];
   }

   private void refreshEntries() {
      FriendsModule module = this.module();
      long revision = module.friends.getRevision();
      String query = this.textField.getText().strip().toLowerCase(Locale.ROOT);
      if (revision != this.entriesRevision || !query.equals(this.entriesQuery)) {
         List<String> filtered = new ArrayList<>();

         for (String name : this.module().friends.getValues()) {
            if (query.isEmpty() || name.toLowerCase(Locale.ROOT).contains(query)) {
               filtered.add(name);
            }
         }

         filtered.sort(String.CASE_INSENSITIVE_ORDER);
         List<FriendEntry> rows = new ArrayList<>(filtered.size() + 8);
         String previousHeader = null;
         double rowY = 0.0;

         for (String name : filtered) {
            String header = PopupScreen.initial(name);
            String groupLabel;
            if (Character.isDigit(header.codePointAt(0))) {
               groupLabel = "#";
               header = "#";
            } else {
               groupLabel = "#";
               if (groupLabel.equals(header)) {
                  groupLabel = "#";
                  header = "#";
               } else {
                  groupLabel = header;
               }
            }

            if (groupLabel.equals(previousHeader)) {
               header = previousHeader;
            } else {
               rows.add(new FriendEntry(null, header, rowY, 30.0));
               rowY += 30.0;
            }

            rows.add(new FriendEntry(name, header, rowY, 48.0));
            rowY += 50.0;
            previousHeader = header;
         }

         this.entries = rows;
         this.friendCount = filtered.size();
         this.entriesRevision = revision;
         this.entriesQuery = query;
      }
   }

   private boolean isFriend(String name) {
      for (String entry : this.module().friends.getValues()) {
         if (entry.equals(name)) {
            return true;
         }
      }

      return false;
   }

   private FriendEntry entry(String name) {
      if (name == null) {
         return null;
      }

      for (FriendEntry row : this.entries) {
         if (name.equals(row.name())) {
            return row;
         }
      }

      return null;
   }

   private String firstName() {
      for (FriendEntry entry : this.entries) {
         if (entry.name() != null) {
            return entry.name();
         }
      }

      return null;
   }

   private void select(String name) {
      if (!name.equals(this.name)) {
         this.detailScrollTarget = 0.0;
         this.detailScroll = 0.0;
      }

      this.name = name;
      if (!this.wide) {
         this.detailOpen = true;
      }
   }

   private void moveSelection(int delta) {
      List<String> names = new ArrayList<>();

      for (FriendEntry entry : this.entries) {
         if (entry.name() != null) {
            names.add(entry.name());
         }
      }

      if (!names.isEmpty()) {
         int index = names.indexOf(this.name);
         int target = index < 0 ? 0 : Math.max(0, Math.min(names.size() - 1, index + delta));
         this.select(names.get(target));
         if (!this.wide) {
            this.detailOpen = false;
         }

         FriendEntry selected = this.entry(this.name);
         if (selected != null && this.listBounds != null) {
            if (!(this.listScrollTarget <= selected.y())) {
               this.listScrollTarget = selected.y();
            } else if (selected.y() + 48.0 > this.listBounds.height() + this.listScrollTarget) {
               this.listScrollTarget = selected.y() + 48.0 - this.listBounds.height();
            }

            this.lastScrollTime = System.currentTimeMillis();
         }
      }
   }

   private void togglePreference(BooleanSetting setting) {
      setting.toggle();
      this.saveConfig();
   }

   private void openAdd() {
      AlertDialog dialog = new AlertDialog("Add Friend")
         .message("Enter the player's Minecraft name.")
         .messageBox("", "Player Name", 16)
         .buttons("Cancel", "Add");
      dialog = dialog.onConfirm(() -> this.onAddConfirm());
      this.showAlert(dialog);
   }

   private void openRename(String name) {
      AlertDialog dialog = new AlertDialog("Rename Friend")
         .message("Update the name if the player changed it.")
         .messageBox(name, "Player Name", 16)
         .buttons("Cancel", "Save");
      dialog = dialog.onConfirm(() -> this.onRenameConfirm(name));
      this.showAlert(dialog);
   }

   private void confirmName(String oldName) {
      String name = this.getAlertInput().strip();
      if (name.isEmpty()) {
         this.setAlertError("Enter a player name.");
      } else {
         for (int i = 0; i < name.length(); i++) {
            if (Character.isWhitespace(name.charAt(i))) {
               this.setAlertError("Names can't contain spaces.");
               return;
            }
         }

         List<String> friends = this.module().friends.copy();
         int index;
         if (oldName != null) {
            index = friends.indexOf(oldName);
            if (index < 0) {
               this.setAlertError("This friend was removed.");
               return;
            }
         } else {
            index = -1;
         }

         for (int j = 0; j < friends.size(); j++) {
            if (index != j && friends.get(j).equalsIgnoreCase(name)) {
               this.setAlertError("That player is already on your list.");
               return;
            }
         }

         if (index >= 0) {
            friends.set(index, name);
         } else {
            friends.add(name);
         }

         this.module().friends.setValues(friends);
         this.saveConfig();
         this.closeAlert();
         this.textField.clear();
         this.select(name);
         if (!this.wide) {
            this.detailOpen = true;
         }

         this.showToast(index < 0 ? "Added " + name : "Friend updated", false);
      }
   }

   private void copyName(String name) {
      Keyboard keyboard = SkiddyClient.minecraftClient.keyboard;
      keyboard.setClipboard(name);
      this.showToast("Name copied", false);
   }

   private void remove(String name) {
      List<String> friends = this.module().friends.copy();
      int index = friends.indexOf(name);
      if (index >= 0) {
         friends.remove(index);
         this.module().friends.setValues(friends);
         this.saveConfig();
         this.removedName = name;
         this.removedIndex = index;
         this.name = null;
         if (!this.wide) {
            this.detailOpen = false;
         }

         String message = "Removed " + name;
         this.showToast(message, "Undo", () -> this.undoRemove());
      }
   }

   private void undoRemove() {
      if (this.removedName != null) {
         List<String> friends = this.module().friends.copy();

         for (String entry : friends) {
            if (entry.equalsIgnoreCase(this.removedName)) {
               this.removedName = null;
               return;
            }
         }

         friends.add(Math.min(this.removedIndex, friends.size()), this.removedName);
         this.module().friends.setValues(friends);
         this.saveConfig();
         this.name = this.removedName;
         this.removedName = null;
         this.showToast("Restored " + this.name, false);
      }
   }

   private void openRowMenu(String name, double mouseX, double mouseY) {
      List<ContextMenuItem> actions = new ArrayList<>();
      actions.add(new ContextMenuItem("rename", "Rename", "edit", false, false, () -> this.onMenuRename(name)));
      actions.add(new ContextMenuItem("copy", "Copy Name", "copy", false, false, () -> this.onMenuCopy(name)));
      actions.add(new ContextMenuItem("remove", "Remove", "trash", true, true, () -> this.removeFriend(name)));
      this.openMenu(actions, mouseX, mouseY, false);
   }

   @Override
   public boolean onClick(HitWidget context, int button, boolean clickFlag, double mouseX, double mouseY) {
      if (this.isDetailAnimating()) {
         return true;
      }

      if (context != null && context.id().startsWith("row:")) {
         String name = context.id().substring(4);
         if (button == 0) {
            if (!clickFlag) {
               return false;
            }

            context.action().run();
            this.openRename(name);
            return true;
         } else {
            if (button != 1) {
               return false;
            }

            context.action().run();
            if (!this.wide) {
               this.detailOpen = false;
            }

            this.openRowMenu(name, mouseX, mouseY);
            return true;
         }
      } else {
         return false;
      }
   }

   @Override
   public boolean onScroll(double mouseX, double mouseY, double amount) {
      if (this.listBounds != null && this.listBounds.contains(mouseX, mouseY)) {
         double scroll = this.listScrollTarget;
         double maxScroll = Math.max(0.0, this.listContentHeight - this.listBounds.height());
         this.listScrollTarget = PopupScreen.clamp(amount * -50.0 + scroll, 0.0, maxScroll);
         this.lastScrollTime = System.currentTimeMillis();
         return true;
      } else if (this.bounds != null && this.bounds.contains(mouseX, mouseY)) {
         this.detailScrollTarget = PopupScreen.clamp(amount * -48.0 + this.detailScrollTarget, 0.0, this.detailMaxScroll);
         return true;
      } else {
         return false;
      }
   }

   @Override
   public boolean onEscape() {
      if (this.textField.isFocused()) {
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
   public boolean onKey(KeyInput keyInput, int keyCode, boolean control) {
      boolean enter = keyCode == 257 || keyCode == 335;
      boolean searchFocused = this.textField.isFocused();
      if (searchFocused) {
         if (!enter && keyCode != 264) {
            return false;
         }

         this.focus(null);
         if (keyCode != 264) {
            return true;
         }

         this.moveSelection(1);
         return true;
      } else {
         if (control && keyCode == 70) {
            this.focus("search");
            this.textField.moveCursorToEnd();
            return true;
         }

         if (control && keyCode == 78) {
            this.openAdd();
            return true;
         }

         if (enter && this.keyboardFocus && this.focusedId != null) {
            return false;
         }

         if (enter && this.name != null) {
            this.openRename(this.name);
            return true;
         }

         if (keyCode != 265 && keyCode != 264) {
            if ((keyCode == 261 || keyCode == 259) && this.name != null) {
               this.remove(this.name);
               return true;
            } else {
               return false;
            }
         } else {
            this.moveSelection(keyCode != 265 ? 1 : -1);
            return true;
         }
      }
   }

   @Override
   public void onFocusMoved(HitWidget context) {
      if (this.bounds != null && context.clip() == this.bounds) {
         double targetTop = context.bounds().y();
         double viewTop = this.bounds.y();
         if (!(viewTop + 56.0 <= targetTop)) {
            this.detailScrollTarget = this.detailScrollTarget - (this.bounds.y() + 56.0 - context.bounds().y() + 12.0);
         } else if (context.bounds().bottom() > this.bounds.bottom()) {
            this.detailScrollTarget = this.detailScrollTarget + (context.bounds().bottom() - this.bounds.bottom() + 12.0);
         }
      }
   }

   private void onRenameConfirm(String oldName) {
      this.confirmName(oldName);
   }

   private void onAddConfirm() {
      this.confirmName(null);
   }

   private void toggleGreenHitbox(FriendsModule module) {
      this.togglePreference(module.greenHitbox);
   }

   private void toggleAntiTriggerBot(FriendsModule module) {
      this.togglePreference(module.antiTriggerBot);
   }

   private void toggleAntiAttack(FriendsModule module) {
      this.togglePreference(module.antiAttack);
   }

   private void removeFriend(String name) {
      this.remove(name);
   }

   private void onMenuCopy(String name) {
      this.copyName(name);
   }

   private void onMenuRename(String name) {
      this.openRename(name);
   }

   private void closeDetail() {
      this.detailOpen = false;
   }

   private void onRowClick(String name) {
      this.select(name);
   }

   private void onSearchChanged() {
      this.entriesRevision = -1L;
      this.listScrollTarget = 0.0;
   }
}
