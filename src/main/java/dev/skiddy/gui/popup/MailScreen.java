package dev.skiddy.gui.popup;

import dev.skiddy.SkiddyClient;
import dev.skiddy.animation.Animations;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.Rect;
import dev.skiddy.gui.widget.HitWidget;
import dev.skiddy.gui.widget.TextField;
import dev.skiddy.mail.MailMessage;
import dev.skiddy.mail.MailService;
import dev.skiddy.mail.NotificationPriority;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.text.FontManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.input.KeyInput;

public class MailScreen extends PopupScreen {
   private static final String[] FILTER_LABELS = new String[]{"All", "Unread"};
   private final MailService inbox;
   private final TextField textField = new TextField("", 160);
   private final Runnable[] filterActions = new Runnable[]{() -> this.showAll(), () -> this.showUnread()};
   private final Map<String, List<String>> rowLineCache = new HashMap<>();
   private List<MailRow> rows = List.of();
   private long rowsVersion = -1L;
   private String rowsQuery = "";
   private boolean rowsUnreadOnly;
   private String[] filterLabels = FILTER_LABELS;
   private int unreadCount = -1;
   private String footerText = "";
   private MailMessage mailMessage;
   private boolean unreadOnly;
   private boolean detailOpen;
   private boolean wide;
   private Rect listBounds;
   private Rect area;
   private double listContentHeight;
   private double listScroll;
   private double listScrollTarget;
   private double selectedRow = -1.0;
   private double filterThumb;
   private double detailProgress;
   private double detailScroll;
   private double detailScrollTarget;
   private double detailContentHeight;
   private double detailMaxScroll;
   private double width;
   private double rowCacheScale;
   private long lastScrollTime;
   private long rowCacheFontGeneration = -1L;
   private String wrappedMessageId;
   private double wrappedWidth;
   private double wrappedScale;
   private long wrappedFontGeneration = -1L;
   private List<String> titleLines = List.of();
   private List<String> bodyLines = List.of();

   public MailScreen(MailService inbox) {
      super("Mail");
      this.inbox = inbox;
      this.registerTextField("search", this.textField);
      this.textField.setListener(() -> this.onSearchChanged());
   }

   @Override
   public void close() {
      SkiddyClient.minecraftClient.setScreen(SkiddyClient.skiddyClient.clickGuiScreen);
   }

   @Override
   public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
      if (SkiddyClient.minecraftClient.currentScreen == this
         && SkiddyClient.skiddyClient.previousScreen != null
         && SkiddyClient.skiddyClient.previousScreen != this) {
         SkiddyClient.skiddyClient.previousScreen.render(context, 0, 0, deltaTicks);
      }
   }

   @Override
   public double getPopupWidth() {
      return 940.0;
   }

   @Override
   public double getPopupHeight() {
      return 620.0;
   }

   @Override
   public TextField getTypingTarget() {
      return this.textField;
   }

   @Override
   public void tick() {
      this.wide = this.popupBounds.width() >= 760.0;
      this.filterThumb = this.unreadOnly ? 1.0 : 0.0;
      this.detailProgress = this.wide ? 0.0 : (this.detailOpen ? 1.0 : 0.0);
      this.listScroll = Animations.approach(this.listScroll, this.listScrollTarget, 0.12);
      this.detailScroll = Animations.approach(this.detailScroll, this.detailScrollTarget, 0.12);
      this.refreshRows();
      int selectedIndex = this.rowIndex(this.mailMessage);
      this.selectedRow = selectedIndex < 0 ? -1.0 : selectedIndex;
   }

   private boolean isDetailAnimating() {
      return this.detailProgress > 0.001 && this.detailProgress < 0.999;
   }

   @Override
   public void renderContent(GuiRenderer renderer) {
      this.listBounds = null;
      this.area = null;
      if (this.wide) {
         double listWidth = Math.round(this.popupBounds.width() * 0.42);
         Rect listArea = new Rect(this.popupBounds.x(), this.popupBounds.y(), listWidth, this.popupBounds.height());
         this.renderSidePanel(renderer, listArea, false);
         this.renderList(renderer, listArea);
         this.renderDetail(
            renderer, new Rect(this.popupBounds.x() + listWidth, this.popupBounds.y(), this.popupBounds.width() - listWidth, this.popupBounds.height())
         );
      } else {
         double slideOffset = this.detailProgress * this.popupBounds.width();
         renderer.pushScissorRectangle(this.popupBounds.x(), this.popupBounds.y(), this.popupBounds.width(), this.popupBounds.height());

         try {
            if (this.detailProgress < 0.999) {
               this.renderList(
                  renderer, new Rect(this.popupBounds.x() - slideOffset, this.popupBounds.y(), this.popupBounds.width(), this.popupBounds.height())
               );
            }

            if (this.detailProgress > 0.001) {
               this.renderDetail(
                  renderer,
                  new Rect(
                     this.popupBounds.x() + this.popupBounds.width() - slideOffset, this.popupBounds.y(), this.popupBounds.width(), this.popupBounds.height()
                  )
               );
            }
         } finally {
            renderer.popScissorRectangle();
         }
      }
   }

   private void renderList(GuiRenderer renderer, Rect area) {
      double left = area.x() + 20.0;
      double right = area.right() - 20.0;
      double top = area.y() + 18.0;
      this.drawHeading(renderer, "Inbox", left, top);
      double buttonRight = right;
      if (!this.wide) {
         this.closeButton(renderer, new Rect(buttonRight - 32.0, top + 4.0, 32.0, 32.0));
         buttonRight -= 40.0;
      }

      if (this.inbox.getUnreadCount() > 0) {
         this.textButton(
            renderer, "mark-read", "Mark All Read", buttonRight + 6.0, top + 4.0, 32.0, 13.8, false, true, PopupScreen.LINK, this.inbox::markAllRead
         );
      }

      double searchTop = top + 54.0;
      this.searchField(renderer, "search", this.textField, new Rect(left, searchTop, right - left, 36.0), "Search");
      double filterTop = searchTop + 48.0;
      this.segmentedControl(
         renderer,
         "filter",
         new Rect(left, filterTop, right - left, 32.0),
         this.filterLabels,
         this.unreadOnly ? 1 : 0,
         this.filterThumb,
         this.filterActions,
         12.5
      );
      double listTop = filterTop + 44.0;
      Rect list = new Rect(area.x() + 10.0, listTop, area.width() - 20.0, Math.max(0.0, area.bottom() - 40.0 - listTop));
      this.listBounds = list;
      this.listContentHeight = this.rows.size() * 98.0 - 2.0;
      double maxScroll = Math.max(0.0, this.listContentHeight - list.height());
      this.listScrollTarget = PopupScreen.clamp(this.listScrollTarget, 0.0, maxScroll);
      this.listScroll = PopupScreen.clamp(this.listScroll, 0.0, maxScroll);
      renderer.pushScissorRectangle(list.x(), list.y(), list.width(), list.height());

      try {
         if (this.rows.isEmpty()) {
            this.renderListEmpty(renderer, list);
         } else {
            if (this.selectedRow >= 0.0) {
               double selectedY = list.y() + this.selectedRow * 98.0 - this.listScroll;
               renderer.drawGlassRect(PopupScreen.ACCENT, list.x(), selectedY, list.right(), selectedY + 96.0, 12.0);
            }

            for (int i = 0; i < this.rows.size(); i++) {
               double rowY = list.y() + i * 98.0 - this.listScroll;
               if (!(rowY + 96.0 <= list.y()) && !(rowY >= list.bottom())) {
                  this.renderRow(renderer, this.rows.get(i), new Rect(list.x(), rowY, list.width(), 96.0), list);
               }
            }
         }
      } finally {
         renderer.popScissorRectangle();
      }

      this.scrollbar(renderer, list, this.listScroll, maxScroll, this.listContentHeight, this.lastScrollTime);
      renderer.fillBox(area.x(), area.bottom() - 40.0, area.right() - 1.0, area.bottom() - 39.0, PopupScreen.SEPARATOR);
      this.drawLabel(renderer, this.footerText, new Rect(area.x(), area.bottom() - 34.0, area.width(), 22.0), 11.8, PopupScreen.TERTIARY_LABEL, false);
   }

   private void renderRow(GuiRenderer renderer, MailRow row, Rect bounds, Rect clip) {
      MailMessage message = row.getMailMessage();
      boolean selected = this.mailMessage != null && message.getId().equals(this.mailMessage.getId());
      boolean unread = !message.isRead();
      this.addHitWidget(renderer, "row:" + message.getId(), bounds, 12.0, () -> this.onRowClick(message), null, clip, 0);
      if (!selected && this.isHovered(bounds, clip, 0)) {
         renderer.drawGlassRect(PopupScreen.ROW_HOVER, bounds.x(), bounds.y(), bounds.right(), bounds.bottom(), 12.0);
      }

      if (unread) {
         renderer.drawGlassCircle(selected ? PopupScreen.LABEL : PopupScreen.ACCENT, bounds.x() + 13.0, bounds.y() + 21.0, 4.5);
      }

      double textLeft = bounds.x() + 26.0;
      double textRight = bounds.right() - 14.0;
      double dateWidth = this.textWidth(renderer, row.time(), 12.0);
      this.drawText(
         renderer,
         row.time(),
         textRight - dateWidth,
         this.textY(renderer, bounds.y() + 11.0, 20.0, 12.0),
         12.0,
         selected ? PopupScreen.SELECTED_SECONDARY_LABEL : PopupScreen.SECONDARY_LABEL
      );
      double senderWidth = textRight - dateWidth - textLeft - 12.0;
      if (unread) {
         this.drawBoldText(
            renderer,
            this.truncate(renderer, "Skiddy", senderWidth, 14.8),
            textLeft,
            this.textY(renderer, bounds.y() + 11.0, 20.0, 14.8),
            14.8,
            PopupScreen.LABEL
         );
      } else {
         this.drawText(
            renderer,
            this.truncate(renderer, "Skiddy", senderWidth, 14.8),
            textLeft,
            this.textY(renderer, bounds.y() + 11.0, 20.0, 14.8),
            14.8,
            PopupScreen.LABEL
         );
      }

      double titleWidth = textRight - textLeft;
      if (message.getNotificationPriority() != NotificationPriority.NORMAL) {
         String badgeLabel = priorityLabel(message);
         double badgeWidth = this.boldTextWidth(renderer, badgeLabel, 11.0) + 14.0;
         Rect badge = new Rect(textRight - badgeWidth, bounds.y() + 33.0, badgeWidth, 18.0);
         Color badgeColor = priorityColor(message);
         renderer.drawGlassRect(
            selected
               ? PopupScreen.SELECTED_FILL
               : (message.getNotificationPriority() == NotificationPriority.CRITICAL ? PopupScreen.RED_TINT : PopupScreen.ORANGE_TINT),
            badge.x(),
            badge.y(),
            badge.right(),
            badge.bottom(),
            9.0
         );
         this.drawLabel(renderer, badgeLabel, badge, 11.0, selected ? PopupScreen.LABEL : badgeColor, true);
         titleWidth -= badgeWidth + 8.0;
      }

      this.drawText(
         renderer,
         this.truncate(renderer, message.getTitle(), titleWidth, 13.5),
         textLeft,
         this.textY(renderer, bounds.y() + 32.0, 20.0, 13.5),
         13.5,
         PopupScreen.LABEL
      );
      List<String> previewLines = this.rowLines(renderer, row, textRight - textLeft);
      Color previewColor = selected ? PopupScreen.SELECTED_SECONDARY_LABEL : PopupScreen.SECONDARY_LABEL;

      for (int line = 0; line < previewLines.size(); line++) {
         this.drawText(renderer, previewLines.get(line), textLeft, this.textY(renderer, bounds.y() + 54.0 + line * 18, 18.0, 12.5), 12.5, previewColor);
      }
   }

   private void renderListEmpty(GuiRenderer renderer, Rect list) {
      double centerY = list.y() + Math.min(list.height(), 220.0) / 2.0;
      boolean searching = !this.textField.getText().isBlank();
      String title = searching ? "No Results" : (this.unreadOnly ? "All Caught Up" : "No Mail");
      String subtitle = searching ? "Try a different search." : (this.unreadOnly ? "You've read every message." : "Updates from the Skiddy team show up here.");
      this.drawLabel(renderer, title, new Rect(list.x(), centerY - 22.0, list.width(), 22.0), 14.8, PopupScreen.LABEL, true);
      this.drawLabel(renderer, subtitle, new Rect(list.x(), centerY + 2.0, list.width(), 20.0), 12.5, PopupScreen.SECONDARY_LABEL, false);
   }

   private void renderDetail(GuiRenderer renderer, Rect area) {
      this.area = area;
      if (this.mailMessage == null) {
         this.emptyState(renderer, area, "mail", "No Message Selected", "Choose a message to read it here.");
         if (!this.wide) {
            this.backButton(renderer, new Rect(area.x() + 14.0, area.y() + 20.0, 110.0, 32.0), "Inbox", () -> this.closeDetail());
         }

         this.closeButton(renderer, new Rect(area.right() - 52.0, area.y() + 20.0, 32.0, 32.0));
      } else {
         double contentX = area.x() + 36.0;
         double contentWidth = area.width() - 72.0;
         double contentTop = area.y() + 70.0;
         this.wrapMessage(renderer, contentWidth);
         renderer.pushScissorRectangle(area.x(), area.y() + 60.0, area.width(), area.height() - 60.0);

         try {
            double y = contentTop - this.detailScroll;

            for (String element : this.titleLines) {
               this.drawBoldText(renderer, element, contentX, this.textY(renderer, y, 30.0, 22.0), 22.0, PopupScreen.LABEL);
               y += 30.0;
            }

            double headerY = y + 14.0;
            this.avatar(renderer, contentX + 20.0, headerY + 20.0, 20.0, PopupScreen.ACCENT, "K", 16.0);
            this.drawBoldText(renderer, "Skiddy", contentX + 52.0, this.textY(renderer, headerY + 2.0, 20.0, 14.8), 14.8, PopupScreen.LABEL);
            this.drawText(
               renderer,
               this.truncate(renderer, PopupScreen.formatDateTime(this.mailMessage.getTime()), contentWidth - 52.0, 12.5),
               contentX + 52.0,
               this.textY(renderer, headerY + 22.0, 18.0, 12.5),
               12.5,
               PopupScreen.SECONDARY_LABEL
            );
            double metaY = headerY + 52.0;
            if (this.mailMessage.getNotificationPriority() != NotificationPriority.NORMAL) {
               String badgeLabel = priorityLabel(this.mailMessage);
               double badgeWidth = this.boldTextWidth(renderer, badgeLabel, 11.8) + 18.0;
               boolean critical = this.mailMessage.getNotificationPriority() == NotificationPriority.CRITICAL;
               renderer.drawGlassRect(critical ? PopupScreen.RED_TINT : PopupScreen.ORANGE_TINT, contentX, metaY, contentX + badgeWidth, metaY + 22.0, 11.0);
               this.drawLabel(renderer, badgeLabel, new Rect(contentX, metaY, badgeWidth, 22.0), 11.8, priorityColor(this.mailMessage), true);
               metaY += 34.0;
            }

            renderer.fillBox(contentX, metaY, contentX + contentWidth, metaY + 1.0, PopupScreen.SEPARATOR);
            double bodyY = metaY + 20.0;

            for (String bodyLine : this.bodyLines) {
               if (bodyY + 22.0 >= area.y() && bodyY < area.bottom()) {
                  this.drawText(renderer, bodyLine, contentX, bodyY, 14.8, PopupScreen.LABEL);
               }

               bodyY += 22.0;
            }

            this.detailContentHeight = bodyY + this.detailScroll - contentTop + 20.0;
         } finally {
            renderer.popScissorRectangle();
         }

         this.detailMaxScroll = Math.max(0.0, this.detailContentHeight - (area.bottom() - contentTop));
         this.detailScrollTarget = PopupScreen.clamp(this.detailScrollTarget, 0.0, this.detailMaxScroll);
         this.detailScroll = PopupScreen.clamp(this.detailScroll, 0.0, this.detailMaxScroll);
         int var22 = this.rowIndex(this.mailMessage);
         double closeX = area.right() - 52.0;
         this.closeButton(renderer, new Rect(closeX, area.y() + 20.0, 32.0, 32.0));
         if (var22 < this.rows.size() - 1 && var22 >= 0) {
            this.iconButton(renderer, "next", "chevron-down", new Rect(closeX - 40.0, area.y() + 20.0, 32.0, 32.0), 18.0, () -> this.selectNext());
         }

         if (var22 > 0) {
            this.iconButton(renderer, "previous", "chevron-up", new Rect(closeX - 76.0, area.y() + 20.0, 32.0, 32.0), 18.0, () -> this.selectPrevious());
         }

         if (!this.wide) {
            this.backButton(renderer, new Rect(area.x() + 14.0, area.y() + 20.0, 110.0, 32.0), "Inbox", () -> this.closeDetail());
         }
      }
   }

   private void wrapMessage(GuiRenderer renderer, double width) {
      long fontVersion = FontManager.getGeneration();
      if (!this.mailMessage.getId().equals(this.wrappedMessageId)
         || width != this.wrappedWidth
         || this.scale != this.wrappedScale
         || fontVersion != this.wrappedFontGeneration) {
         this.titleLines = this.wrap(renderer, this.mailMessage.getTitle(), width, 22.0);
         String body = this.mailMessage.getText().isBlank() ? "This message has no content." : this.mailMessage.getText();
         this.bodyLines = this.wrap(renderer, body, width, 14.8);
         this.wrappedMessageId = this.mailMessage.getId();
         this.wrappedWidth = width;
         this.wrappedScale = this.scale;
         this.wrappedFontGeneration = fontVersion;
      }
   }

   private List<String> rowLines(GuiRenderer renderer, MailRow row, double width) {
      long fontVersion = FontManager.getGeneration();
      if (width != this.width || this.scale != this.rowCacheScale || fontVersion != this.rowCacheFontGeneration) {
         this.rowLineCache.clear();
         this.width = width;
         this.rowCacheScale = this.scale;
         this.rowCacheFontGeneration = fontVersion;
      }

      List<String> cached = this.rowLineCache.get(row.getMailMessage().getId());
      if (cached != null) {
         return cached;
      }

      List<String> lines = this.wrap(renderer, row.preview(), width, 12.5);
      List<String> preview;
      if (lines.size() > 2) {
         String firstLine = lines.get(0);
         preview = List.of(firstLine, this.truncate(renderer, lines.get(1) + "…", width, 12.5));
      } else {
         preview = lines;
      }

      this.rowLineCache.put(row.getMailMessage().getId(), preview);
      return preview;
   }

   private static String priorityLabel(MailMessage message) {
      return message.getNotificationPriority() == NotificationPriority.CRITICAL ? "Critical" : "Important";
   }

   private static Color priorityColor(MailMessage message) {
      return message.getNotificationPriority() == NotificationPriority.CRITICAL ? PopupScreen.RED : PopupScreen.ORANGE;
   }

   private void refreshRows() {
      long version = this.inbox.getVersion();
      String query = this.textField.getText().strip().toLowerCase(Locale.ROOT);
      if (version != this.rowsVersion || !query.equals(this.rowsQuery) || this.unreadOnly != this.rowsUnreadOnly) {
         List<MailMessage> messages = this.inbox.getMessages();
         ArrayList<MailRow> rows = new ArrayList<>();

         for (MailMessage message : messages) {
            if (!this.unreadOnly || !message.isRead() || this.mailMessage != null && message.getId().equals(this.mailMessage.getId())) {
               String body = bodyPreview(message.getText());
               if (query.isEmpty() || message.getTitle().toLowerCase(Locale.ROOT).contains(query) || body.toLowerCase(Locale.ROOT).contains(query)) {
                  rows.add(new MailRow(message, PopupScreen.formatShortDate(message.getTime()), body));
               }
            }
         }

         this.rows = rows;
         if (this.mailMessage != null) {
            MailMessage match = null;

            for (MailMessage candidate : messages) {
               if (candidate.getId().equals(this.mailMessage.getId())) {
                  match = candidate;
               }
            }

            this.mailMessage = match;
         }

         int unreadCount = this.inbox.getUnreadCount();
         if (unreadCount != this.unreadCount) {
            this.filterLabels = unreadCount > 0 ? new String[]{"All", "Unread (" + unreadCount + ")"} : FILTER_LABELS;
            this.unreadCount = unreadCount;
         }

         StringBuilder summary = new StringBuilder();
         int total = messages.size();
         summary.append(total);
         summary.append(messages.size() == 1 ? " Message" : " Messages");
         summary.append(unreadCount > 0 ? "  ·  " + unreadCount + " Unread" : "");
         this.footerText = summary.toString();
         this.rowsVersion = version;
         this.rowsQuery = query;
         this.rowsUnreadOnly = this.unreadOnly;
      }
   }

   private int rowIndex(MailMessage message) {
      if (message == null) {
         return -1;
      }

      for (int index = 0; index < this.rows.size(); index++) {
         if (this.rows.get(index).getMailMessage().getId().equals(message.getId())) {
            return index;
         }
      }

      return -1;
   }

   private void select(MailMessage message) {
      if (this.mailMessage == null || !this.mailMessage.getId().equals(message.getId())) {
         this.detailScrollTarget = 0.0;
         this.detailScroll = 0.0;
      }

      this.mailMessage = message;
      if (!message.isRead()) {
         this.inbox.markRead(message);
      }

      if (!this.wide) {
         this.detailOpen = true;
      }
   }

   private boolean moveSelection(int delta) {
      int target = this.rowIndex(this.mailMessage) + delta;
      if (this.mailMessage != null && target >= 0 && target < this.rows.size()) {
         this.select(this.rows.get(target).getMailMessage());
         if (this.listBounds != null) {
            double rowTop = target * 98.0;
            if (rowTop < this.listScrollTarget) {
               this.listScrollTarget = rowTop;
            } else if (rowTop + 96.0 > this.listScrollTarget + this.listBounds.height()) {
               this.listScrollTarget = rowTop + 96.0 - this.listBounds.height();
            }

            this.lastScrollTime = System.currentTimeMillis();
         }

         return true;
      } else {
         return false;
      }
   }

   private void setUnreadOnly(boolean unreadOnly) {
      if (this.unreadOnly != unreadOnly) {
         this.unreadOnly = unreadOnly;
         this.rowsVersion = -1L;
         this.listScrollTarget = 0.0;
         this.listScroll = 0.0;
      }
   }

   private static String bodyPreview(String text) {
      StringBuilder normalized = new StringBuilder(text.length());
      boolean pendingSpace = false;

      for (int i = 0; i < text.length(); i++) {
         char c = text.charAt(i);
         if (Character.isWhitespace(c)) {
            pendingSpace = normalized.length() > 0;
         } else {
            if (pendingSpace) {
               normalized.append(' ');
               pendingSpace = false;
            }

            normalized.append(c);
         }
      }

      return normalized.toString();
   }

   @Override
   public boolean onClick(HitWidget hit, int button, boolean doubleClick, double mouseX, double mouseY) {
      return this.isDetailAnimating();
   }

   @Override
   public boolean onScroll(double mouseX, double mouseY, double amount) {
      if (this.listBounds != null && this.listBounds.contains(mouseX, mouseY)) {
         this.listScrollTarget = PopupScreen.clamp(this.listScrollTarget - amount * 98.0, 0.0, Math.max(0.0, this.listContentHeight - this.listBounds.height()));
         this.lastScrollTime = System.currentTimeMillis();
         return true;
      } else if (this.area != null && this.area.contains(mouseX, mouseY)) {
         this.detailScrollTarget = PopupScreen.clamp(this.detailScrollTarget - amount * 48.0, 0.0, this.detailMaxScroll);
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
   public boolean onKey(KeyInput keyInput, int keyCode, boolean modifier) {
      boolean confirm = keyCode == 257 || keyCode == 335;
      if (!this.textField.isFocused()) {
         if (modifier && keyCode == 70) {
            this.focus("search");
            this.textField.moveCursorToEnd();
            return true;
         }

         if (confirm) {
            if (this.keyboardFocus && this.focusedId != null) {
               return false;
            }

            if (this.mailMessage == null && !this.rows.isEmpty()) {
               this.select(this.rows.getFirst().getMailMessage());
               return true;
            }
         }

         if (keyCode != 264 && keyCode != 265) {
            if (keyCode != 267 && keyCode != 266) {
               return false;
            }

            double page = this.area == null ? 300.0 : this.area.height() - 100.0;
            this.detailScrollTarget = PopupScreen.clamp(this.detailScrollTarget + (keyCode == 267 ? page : -page), 0.0, this.detailMaxScroll);
            return true;
         } else if (this.mailMessage == null && !this.rows.isEmpty()) {
            this.select(this.rows.getFirst().getMailMessage());
            return true;
         } else {
            this.moveSelection(keyCode == 264 ? 1 : -1);
            return true;
         }
      } else {
         if (!confirm && keyCode != 264) {
            return false;
         }

         this.focus(null);
         if (this.rows.isEmpty()) {
            return true;
         }

         if (this.mailMessage == null || this.rowIndex(this.mailMessage) < 0) {
            this.select(this.rows.getFirst().getMailMessage());
         }

         return true;
      }
   }

   private void selectPrevious() {
      this.moveSelection(-1);
   }

   private void selectNext() {
      this.moveSelection(1);
   }

   private void closeDetail() {
      this.detailOpen = false;
   }

   private void onRowClick(MailMessage message) {
      this.select(message);
   }

   private void onSearchChanged() {
      this.rowsVersion = -1L;
      this.listScrollTarget = 0.0;
   }

   private void showUnread() {
      this.setUnreadOnly(true);
   }

   private void showAll() {
      this.setUnreadOnly(false);
   }
}
