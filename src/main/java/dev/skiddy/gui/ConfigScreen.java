package dev.skiddy.gui;

import dev.skiddy.SkiddyClient;
import dev.skiddy.animation.Animations;
import dev.skiddy.config.ConfigAction;
import dev.skiddy.config.ConfigProfile;
import dev.skiddy.config.ProfileService;
import dev.skiddy.config.SharedConfig;
import dev.skiddy.config.SharedConfigEntry;
import dev.skiddy.gui.popup.AlertDialog;
import dev.skiddy.gui.popup.ItemPickerScreen;
import dev.skiddy.gui.popup.PopupScreen;
import dev.skiddy.gui.widget.ContextMenuItem;
import dev.skiddy.gui.widget.HitWidget;
import dev.skiddy.gui.widget.TextField;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.icon.IconSource;
import dev.skiddy.render.icon.IconSources;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyInput;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

public class ConfigScreen extends PopupScreen {
   private static final String[] SCOPE_LABELS = new String[]{"Your Configs", "Community"};
   private static final String[] SORT_LABELS = new String[]{"Most Liked", "Newest"};
   private static final Comparator<ConfigProfile> PROFILE_ORDER = ConfigScreen::compareProfiles;
   private static final Item[] DEFAULT_ICONS = new Item[]{
      Items.END_CRYSTAL,
      Items.DIAMOND_SWORD,
      Items.COMPASS,
      Items.SPYGLASS,
      Items.TOTEM_OF_UNDYING,
      Items.ENDER_PEARL,
      Items.GOLDEN_APPLE,
      Items.FILLED_MAP,
      Items.NETHERITE_PICKAXE,
      Items.ELYTRA
   };
   private final ProfileService profileService;
   private final TextField searchField = new TextField("", 64);
   private final Map<String, ItemStack> iconStacks = new HashMap<>();
   private final Map<Item, String> itemNames = new HashMap<>();
   private final Color iconFill = new Color();
   private final Color iconOutline = new Color();
   private final Runnable[] scopeActions = new Runnable[]{() -> this.showOwn(), () -> this.showCommunity()};
   private final Runnable[] sortActions = new Runnable[]{() -> this.sortByLikes(), () -> this.sortNewest()};
   private List<ConfigProfile> profiles = List.of();
   private List<ConfigProfile> ownConfigs = List.of();
   private List<SharedConfig> sharedConfigs = List.of();
   private List<SharedConfigEntry> cachedRows = List.of();
   private List<ConfigProfile> cachedSource;
   private String cachedFilter = "";
   private long cachedAt;
   private boolean rowsDirty = true;
   private boolean community;
   private boolean ownLoaded;
   private boolean communityLoaded;
   private boolean detailOpen;
   private boolean wide;
   private String communitySort = "likes";
   private String shareCode = "";
   private String shareName = "";
   private int configLimit = 3;
   private int selectedId = -1;
   private ConfigProfile actionProfile;
   private ConfigAction action = ConfigAction.NONE;
   private Rect listBounds;
   private Rect detailBounds;
   private double listContentHeight;
   private double detailContentHeight;
   private double detailMaxScroll;
   private double scopeThumb;
   private double sortThumb;
   private double detailProgress;
   private double selectedRow = -1.0;
   private double listScroll;
   private double listScrollTarget;
   private double detailScroll;
   private double detailScrollTarget;
   private long lastScrollTime;

   public ConfigScreen(ProfileService profileService) {
      super("Configs");
      this.profileService = profileService;
      this.registerTextField("search", this.searchField);
      this.searchField.setListener(() -> this.onSearchChanged());
   }

   @Override
   public void init() {
      super.init();
      this.refresh();
   }

   @Override
   public void close() {
      SkiddyClient.minecraftClient.setScreen(SkiddyClient.skiddyClient.clickGuiScreen);
   }

   @Override
   public double getPopupWidth() {
      return 900.0;
   }

   @Override
   public double getPopupHeight() {
      return 600.0;
   }

   @Override
   public TextField getTypingTarget() {
      return this.searchField;
   }

   @Override
   public void tick() {
      double width = this.popupBounds.width();
      this.wide = !(width < 760.0);
      this.scopeThumb = this.community ? 1.0 : 0.0;
      this.sortThumb = "likes".equals(this.communitySort) ? 0.0 : 1.0;
      this.detailProgress = !this.wide && this.detailOpen ? 1.0 : 0.0;
      this.listScroll = Animations.approach(this.listScroll, this.listScrollTarget, 0.12);
      this.detailScroll = Animations.approach(this.detailScroll, this.detailScrollTarget, 0.12);
      int selected = this.selectedRowIndex();
      this.selectedRow = selected >= 0 ? selected : -1.0;
   }

   private boolean isDetailAnimating() {
      return !(this.detailProgress > 0.001) ? false : this.detailProgress < 0.999;
   }

   @Override
   public void renderContent(GuiRenderer renderer) {
      this.listBounds = null;
      this.detailBounds = null;
      if (this.wide) {
         double listWidth = Math.round(this.popupBounds.width() * 0.61);
         Rect detail = new Rect(this.popupBounds.x() + listWidth, this.popupBounds.y(), this.popupBounds.width() - listWidth, this.popupBounds.height());
         this.renderSidePanel(renderer, detail, true);
         Rect list = new Rect(this.popupBounds.x(), this.popupBounds.y(), listWidth, this.popupBounds.height());
         this.renderList(renderer, list);
         this.renderDetail(renderer, detail);
      } else {
         double progress = this.detailProgress;
         double width = this.popupBounds.width();
         renderer.pushScissorRectangle(this.popupBounds.x(), this.popupBounds.y(), this.popupBounds.width(), this.popupBounds.height());

         try {
            double current = this.detailProgress;
            double offset = width * progress;
            if (current < 0.999) {
               double x = this.popupBounds.x();
               double y = this.popupBounds.y();
               double w = this.popupBounds.width();
               double h = this.popupBounds.height();
               this.renderList(renderer, new Rect(x - offset, y, w, h));
            }

            if (this.detailProgress > 0.001) {
               double x = this.popupBounds.x();
               double w = this.popupBounds.width();
               double y = this.popupBounds.y();
               double w2 = this.popupBounds.width();
               double h = this.popupBounds.height();
               this.renderDetail(renderer, new Rect(w + x - offset, y, w2, h));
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
      double titleY = y + 18.0;
      double left = x + 24.0;
      this.drawHeading(renderer, "Configs", left, titleY);
      double contentRight = right - 24.0;
      double buttonX = right - 24.0 - 32.0;
      if (!this.wide) {
         this.closeButton(renderer, new Rect(buttonX, titleY + 4.0, 32.0, 32.0));
         buttonX += -38.0;
      }

      Rect addBounds = new Rect(buttonX, titleY + 4.0, 32.0, 32.0);
      Runnable addAction = () -> this.openAddMenuAt(addBounds);
      this.iconButton(renderer, "add", "plus", addBounds, 15.0, addAction);
      Rect shareBounds = new Rect(buttonX - 36.0, titleY + 4.0, 32.0, 32.0);
      this.iconButton(renderer, "share", "share-up", shareBounds, 16.0, this::openShare);
      double searchY = titleY + 54.0;
      this.searchField(renderer, "search", this.searchField, new Rect(left, searchY, contentRight - left, 36.0), this.community ? "Search Community" : "Search");
      double rowY = searchY + 48.0;
      Rect scopeBounds = new Rect(left, rowY, contentRight - left, 32.0);
      this.segmentedControl(renderer, "scope", scopeBounds, SCOPE_LABELS, this.community ? 1 : 0, this.scopeThumb, this.scopeActions, 12.5);
      rowY += 50.0;
      double listTop;
      if (this.community) {
         double textY = this.textY(renderer, rowY, 26.0, 11.5);
         this.drawText(renderer, "COMMUNITY", left + 2.0, textY, 11.5, PopupScreen.SECONDARY_LABEL);
         Rect sortBounds = new Rect(contentRight - 190.0, rowY, 190.0, 26.0);
         this.segmentedControl(renderer, "sort", sortBounds, SORT_LABELS, "likes".equals(this.communitySort) ? 0 : 1, this.sortThumb, this.sortActions, 11.5);
         listTop = rowY + 36.0;
      } else {
         double textY = this.textY(renderer, rowY, 16.0, 11.5);
         this.drawText(renderer, "YOUR CONFIGS", left + 2.0, textY, 11.5, PopupScreen.SECONDARY_LABEL);
         if (this.ownLoaded) {
            String count = this.ownConfigs.size() + " of " + this.configLimit;
            double countWidth = this.textWidth(renderer, count, 11.5);
            double countY = this.textY(renderer, rowY, 16.0, 11.5);
            this.drawText(renderer, count, contentRight - 2.0 - countWidth, countY, 11.5, PopupScreen.TERTIARY_LABEL);
         }

         listTop = rowY + 24.0;
      }

      boolean dialog = this.community;
      double listX = bounds.x();
      double listWidth = bounds.width();
      double bottom = bounds.bottom();
      double listHeight = Math.max(0.0, bottom - (dialog ? 14.0 : 64.0) - listTop);
      Rect listBounds = new Rect(listX + 12.0, listTop, listWidth - 24.0, listHeight);
      this.listBounds = listBounds;
      this.renderRows(renderer, listBounds);
      if (!this.community) {
         renderer.fillBox(left, bounds.bottom() - 57.0, contentRight, bounds.bottom() - 56.0, PopupScreen.SEPARATOR);
         Rect footerBounds = new Rect(bounds.x() + 12.0, bounds.bottom() - 50.0, 220.0, 38.0);
         this.renderResetButton(renderer, footerBounds);
      }
   }

   private void renderRows(GuiRenderer renderer, Rect bounds) {
      List<SharedConfigEntry> rows = this.rows();
      double rowPitch = this.community ? 74.0 : 62.0;
      double cardHeight = this.community ? 72.0 : 60.0;
      this.listContentHeight = rows.size() * rowPitch - (rowPitch - cardHeight);
      double maxScroll = Math.max(0.0, this.listContentHeight - bounds.height());
      this.listScrollTarget = PopupScreen.clamp(this.listScrollTarget, 0.0, maxScroll);
      this.listScroll = PopupScreen.clamp(this.listScroll, 0.0, maxScroll);
      renderer.pushScissorRectangle(bounds.x(), bounds.y(), bounds.width(), bounds.height());

      try {
         if (rows.isEmpty()) {
            this.renderListEmpty(renderer, bounds);
            return;
         }

         if (!(this.selectedRow < 0.0)) {
            double top = bounds.y();
            double selected = this.selectedRow;
            double scroll = this.listScroll;
            Color highlight = PopupScreen.ACCENT;
            double x = bounds.x();
            double right = bounds.right();
            double selectedY = top + selected * rowPitch - scroll;
            renderer.drawGlassRect(highlight, x, selectedY, right, selectedY + cardHeight, 12.0);
         }

         for (int index = 0; index < rows.size(); index++) {
            double rowY = bounds.y() + index * rowPitch - this.listScroll;
            if (!(rowY + cardHeight <= bounds.y()) && !(bounds.bottom() <= rowY)) {
               Rect rowBounds = new Rect(bounds.x(), rowY, bounds.width(), cardHeight);
               if (this.community) {
                  SharedConfigEntry row = rows.get(index);
                  this.renderCommunityRow(renderer, row, index, rowBounds, bounds);
               } else {
                  SharedConfigEntry row = rows.get(index);
                  this.renderOwnRow(renderer, row, rowBounds, bounds);
               }
            }
         }
      } finally {
         renderer.popScissorRectangle();
      }

      double var27 = this.listScroll;
      double var28 = this.listContentHeight;
      long var31 = this.lastScrollTime;
      this.scrollbar(renderer, bounds, var27, maxScroll, var28, var31);
   }

   private void renderOwnRow(GuiRenderer renderer, SharedConfigEntry row, Rect bounds, Rect clip) {
      long profileId = row.getConfigProfile().id();
      int selectedId = this.selectedId;
      boolean active = profileId == SkiddyClient.activeConfigId;
      String id = "row:" + (int)profileId;
      Runnable select = () -> this.selectRow((int)profileId);
      this.addHitWidget(renderer, id, bounds, 12.0, select, null, clip, 0);
      boolean selected = (int)profileId == selectedId;
      if (!selected && this.isHovered(bounds, clip, 0)) {
         renderer.drawGlassRect(PopupScreen.ROW_HOVER, bounds.x(), bounds.y(), bounds.right(), bounds.bottom(), 12.0);
      }

      Rect iconBounds = new Rect(bounds.x() + 10.0, bounds.y() + 10.0, 40.0, 40.0);
      ConfigProfile profile = row.getConfigProfile();
      this.renderIcon(renderer, iconBounds, 10.0, profile);
      double x = bounds.x();
      double badgeWidth;
      if (active) {
         badgeWidth = this.boldTextWidth(renderer, "Active", 11.5);
         badgeWidth += 18.0;
      } else {
         badgeWidth = 0.0;
      }

      double right = bounds.right();
      String name = row.getConfigProfile().name();
      double textX = x + 62.0;
      double textWidth = right - (x + 62.0) - badgeWidth - 22.0;
      String title = this.truncate(renderer, name, textWidth, 14.8);
      double top = bounds.y();
      double titleY = this.textY(renderer, top + 10.0, 22.0, 14.8);
      this.drawText(renderer, title, textX, titleY, 14.8, PopupScreen.LABEL);
      String description = row.date();
      String subtitle = this.truncate(renderer, description, textWidth, 12.5);
      double subtitleY = this.textY(renderer, bounds.y() + 32.0, 18.0, 12.5);
      this.drawText(renderer, subtitle, textX, subtitleY, 12.5, selected ? PopupScreen.SELECTED_SECONDARY_LABEL : PopupScreen.SECONDARY_LABEL);
      if (active) {
         Rect badge = new Rect(bounds.right() - 14.0 - badgeWidth, bounds.y() + 19.0, badgeWidth, 22.0);
         renderer.drawGlassRect(selected ? PopupScreen.SELECTED_FILL : PopupScreen.GREEN_TINT, badge.x(), badge.y(), badge.right(), badge.bottom(), 11.0);
         this.drawLabel(renderer, "Active", badge, 11.5, selected ? PopupScreen.LABEL : PopupScreen.GREEN, true);
      }
   }

   private void renderCommunityRow(GuiRenderer renderer, SharedConfigEntry row, long index, Rect bounds, Rect clip) {
      long profileId = row.getConfigProfile().id();
      boolean selected = profileId == this.selectedId;
      boolean byLikes = "likes".equals(this.communitySort);
      String id = "row:" + (int)profileId;
      Runnable select = () -> this.selectRow((int)profileId);
      this.addHitWidget(renderer, id, bounds, 12.0, select, null, clip, 0);
      if (!selected && this.isHovered(bounds, clip, 0)) {
         renderer.drawGlassRect(PopupScreen.ROW_HOVER, bounds.x(), bounds.y(), bounds.right(), bounds.bottom(), 12.0);
      }

      double x = bounds.x() + 10.0;
      if (byLikes) {
         String rank = Integer.toString((int)(index + 1L));
         Rect rankBounds = new Rect(bounds.x() + 4.0, bounds.y(), 30.0, bounds.height());
         this.drawLabel(renderer, rank, rankBounds, 15.5, selected ? PopupScreen.LABEL : PopupScreen.SECONDARY_LABEL, true);
         x = bounds.x() + 38.0;
      }

      Rect iconBounds = new Rect(x, bounds.y() + 12.0, 48.0, 48.0);
      ConfigProfile profile = row.getConfigProfile();
      this.renderIcon(renderer, iconBounds, 12.0, profile);
      Rect applyBounds = new Rect(bounds.right() - 14.0 - 72.0, bounds.y() + 22.0, 72.0, 28.0);
      double applyX = applyBounds.x();
      String name = row.getConfigProfile().name();
      double textX = x + 60.0;
      double textWidth = applyX - textX - 14.0;
      String title = this.truncate(renderer, name, textWidth, 14.8);
      double titleY = this.textY(renderer, bounds.y() + 9.0, 20.0, 14.8);
      this.drawText(renderer, title, textX, titleY, 14.8, PopupScreen.LABEL);
      String author = row.description();
      String authorText = this.truncate(renderer, author, textWidth, 12.5);
      double authorY = this.textY(renderer, bounds.y() + 29.0, 17.0, 12.5);
      this.drawText(renderer, authorText, textX, authorY, 12.5, selected ? PopupScreen.SELECTED_SECONDARY_LABEL : PopupScreen.SECONDARY_LABEL);
      String likes = row.likesText();
      double likesY = this.textY(renderer, bounds.y() + 48.0, 15.0, 11.8);
      this.drawText(renderer, likes, textX, likesY, 11.8, selected ? PopupScreen.SELECTED_SECONDARY_LABEL : PopupScreen.TERTIARY_LABEL);
      if (row.liked()) {
         String likesAgain = row.likesText();
         double likesWidth = this.textWidth(renderer, likesAgain, 11.8);
         double likedY = this.textY(renderer, bounds.y() + 48.0, 15.0, 11.8);
         this.drawText(renderer, "· Liked", textX + likesWidth + 6.0, likedY, 11.8, selected ? PopupScreen.LABEL : PopupScreen.PINK);
      }

      String applyId = "apply:" + (int)profileId;
      Runnable apply = () -> this.applyRow((int)profileId);
      this.pillButton(renderer, applyId, applyBounds, "Apply", selected, apply, clip);
   }

   private void renderListEmpty(GuiRenderer renderer, Rect bounds) {
      double centerY = bounds.y() + Math.min(bounds.height(), 220.0) * 0.5;
      boolean loaded = this.community ? this.communityLoaded : this.ownLoaded;
      if (!loaded) {
         double x = bounds.x();
         double width = bounds.width();
         this.spinner(renderer, x + width * 0.5, centerY - 10.0, 9.0, PopupScreen.SECONDARY_LABEL);
         Rect textBounds = new Rect(bounds.x(), centerY + 8.0, bounds.width(), 20.0);
         this.drawLabel(renderer, "Loading…", textBounds, 12.5, PopupScreen.SECONDARY_LABEL, false);
      } else {
         boolean noFilter = this.searchField.getText().isBlank();
         String title;
         String hint;
         if (!noFilter) {
            title = "No Results";
            hint = "Try a different name.";
         } else {
            title = this.community ? "Nothing Here Yet" : "No Configs";
            hint = this.community ? "Shared configs show up here." : "Your saved setups appear here.";
         }

         Rect titleBounds = new Rect(bounds.x(), centerY - 22.0, bounds.width(), 22.0);
         this.drawLabel(renderer, title, titleBounds, 14.8, PopupScreen.LABEL, true);
         Rect hintBounds = new Rect(bounds.x(), centerY + 2.0, bounds.width(), 20.0);
         this.drawLabel(renderer, hint, hintBounds, 12.5, PopupScreen.SECONDARY_LABEL, false);
      }
   }

   private void renderResetButton(GuiRenderer renderer, Rect bounds) {
      if (this.isHovered(bounds, null, 0)) {
         renderer.drawGlassRect(PopupScreen.ROW_HOVER, bounds.x(), bounds.y(), bounds.right(), bounds.bottom(), 10.0);
      }

      double x = bounds.x();
      double y = bounds.y();
      double height = bounds.height();
      renderer.drawIcon("rotate-ccw", x + 12.0, (height - 15.0) * 0.5 + y, 15.0, PopupScreen.RED);
      double textX = bounds.x();
      double textTop = bounds.y();
      double textHeight = bounds.height();
      double textY = this.textY(renderer, textTop, textHeight, 14.0);
      this.drawText(renderer, "Reset All Settings", textX + 36.0, textY, 14.0, PopupScreen.RED);
      this.addHitWidget(renderer, "reset", bounds, 10.0, this::openReset, null, null, 0);
   }

   private void renderDetail(GuiRenderer renderer, Rect bounds) {
      this.detailBounds = bounds;
      ConfigProfile profile = this.selectedProfile();
      double x = bounds.x();
      double width = bounds.width();
      double y = bounds.y();
      if (profile == null) {
         this.renderDetailEmpty(renderer, bounds);
      } else {
         renderer.pushScissorRectangle(bounds.x(), bounds.y() + 56.0, bounds.width(), bounds.height() - 56.0);

         double contentTop;
         try {
            double scroll = this.detailScroll;
            double left = x + 24.0;
            double innerWidth = width - 48.0;
            contentTop = y + 64.0;
            double top = y + 64.0 - scroll;
            double end = this.community
               ? this.renderCommunityDetail(renderer, profile, left, top, innerWidth)
               : this.renderOwnDetail(renderer, profile, left, top, innerWidth);
            this.detailContentHeight = end - top + 24.0;
         } finally {
            renderer.popScissorRectangle();
         }

         this.detailMaxScroll = Math.max(0.0, this.detailContentHeight - (bounds.bottom() - contentTop));
         this.detailScrollTarget = PopupScreen.clamp(this.detailScrollTarget, 0.0, this.detailMaxScroll);
         this.detailScroll = PopupScreen.clamp(this.detailScroll, 0.0, this.detailMaxScroll);
      }

      if (!this.wide) {
         Rect backBounds = new Rect(bounds.x() + 14.0, bounds.y() + 20.0, 110.0, 32.0);
         this.backButton(renderer, backBounds, "Configs", this::closeDetail);
      }

      this.closeButton(renderer, new Rect(bounds.right() - 52.0, bounds.y() + 20.0, 32.0, 32.0));
   }

   private double renderHeader(GuiRenderer renderer, ConfigProfile profile, double x, double y, double width) {
      Rect iconBounds = new Rect((width - 72.0) * 0.5 + x, y, 72.0, 72.0);
      this.renderIcon(renderer, iconBounds, 18.0, profile);
      String name = profile.name();
      double nameY = y + 86.0;
      Rect nameBounds = new Rect(x, nameY, width, 28.0);
      this.drawLabel(renderer, name, nameBounds, 22.0, PopupScreen.LABEL, true);
      return nameY + 30.0;
   }

   private double renderOwnDetail(GuiRenderer renderer, ConfigProfile profile, double x, double y, double width) {
      long profileId = profile.id();
      boolean active = profileId == SkiddyClient.activeConfigId;
      double headerBottom = this.renderHeader(renderer, profile, x, y, width);
      long updated = profile.updatedAt();
      String date = formatDate(updated);
      double dateWidth = this.textWidth(renderer, date, 12.8);
      double activeWidth;
      if (active) {
         double activeTextWidth = this.textWidth(renderer, "Active", 12.8);
         activeWidth = this.textWidth(renderer, "  ·  ", 12.8);
         activeWidth = activeWidth + activeTextWidth + 13.0;
      } else {
         activeWidth = 0.0;
      }

      double offset = Math.max(0.0, (width - (dateWidth + activeWidth)) * 0.5);
      double textY = this.textY(renderer, headerBottom, 18.0, 12.8);
      double textX = offset + x;
      if (active) {
         renderer.drawGlassCircle(PopupScreen.GREEN, textX + 4.0, headerBottom + 9.0, 4.0);
         this.drawText(renderer, "Active", textX + 13.0, textY, 12.8, PopupScreen.GREEN);
         double activeTextWidth = this.textWidth(renderer, "Active", 12.8);
         textX += activeTextWidth + 13.0;
         this.drawText(renderer, "  ·  ", textX, textY, 12.8, PopupScreen.SECONDARY_LABEL);
         textX += this.textWidth(renderer, "  ·  ", 12.8);
      }

      String dateText = this.truncate(renderer, date, width + x - textX, 12.8);
      this.drawText(renderer, dateText, textX, textY, 12.8, PopupScreen.SECONDARY_LABEL);
      double buttonY = headerBottom + 40.0;
      Rect loadBounds = new Rect(x, buttonY, width, 44.0);
      String loadLabel = active ? "Reload Config" : "Load Config";
      this.accentButton(renderer, "load", loadBounds, loadLabel, this::openLoad, this.detailBounds);
      int itemCount = active ? 5 : 4;
      Rect actions = new Rect(x, buttonY + 64.0, width, itemCount * 46.0);
      this.card(renderer, actions);
      Runnable save = () -> this.openSave();
      this.listItem(renderer, actions, 0, itemCount, "save", PopupScreen.INDIGO, "download", "Save Current Settings", null, false, save, this.detailBounds);
      Runnable rename = () -> this.openRename();
      this.listItem(renderer, actions, 1, itemCount, "rename", PopupScreen.ORANGE, "edit", "Rename", null, false, rename, this.detailBounds);
      String iconName = this.iconName(profile);
      Runnable pickIcon = () -> this.pickIcon();
      this.listItem(renderer, actions, 2, itemCount, "icon", PopupScreen.PURPLE, "inventory", "Icon", iconName, false, pickIcon, this.detailBounds);
      Runnable duplicate = () -> this.openDuplicate();
      this.listItem(renderer, actions, 3, itemCount, "duplicate", PopupScreen.GREEN, "copy", "Duplicate", null, false, duplicate, this.detailBounds);
      if (active) {
         Runnable share = () -> this.openShare();
         this.listItem(renderer, actions, 4, itemCount, "share-row", PopupScreen.ACCENT, "share-up", "Share", null, false, share, this.detailBounds);
      }

      double warningBottom = this.paragraph(renderer, "Loading replaces your current modules and settings.", x + 16.0, actions.bottom() + 8.0, width - 32.0);
      Rect deleteBounds = new Rect(x, warningBottom + 18.0, width, 46.0);
      this.destructiveButton(renderer, "delete", deleteBounds, "Delete Config", this::openDelete, this.detailBounds);
      return deleteBounds.bottom();
   }

   private double renderCommunityDetail(GuiRenderer renderer, ConfigProfile profile, double x, double y, double width) {
      SharedConfig details = this.sharedConfig(profile.id());
      boolean hasDetails = details != null;
      boolean liked = hasDetails && details.likedByMe();
      double headerBottom = this.renderHeader(renderer, profile, x, y, width);
      int likeCount = 0;
      if (hasDetails) {
         likeCount = details.likes();
      }

      String likesText = likesText(likeCount);
      double likesWidth = this.textWidth(renderer, likesText, 12.8);
      double likedWidth;
      if (liked) {
         likedWidth = this.textWidth(renderer, "  ·  Liked", 12.8);
      } else {
         likedWidth = 0.0;
      }

      double offset = Math.max(0.0, (width - (likesWidth + likedWidth)) * 0.5);
      double textY = this.textY(renderer, headerBottom, 18.0, 12.8);
      double textX = offset + x;
      this.drawText(renderer, likesText, textX, textY, 12.8, PopupScreen.SECONDARY_LABEL);
      if (liked) {
         double textWidth = this.textWidth(renderer, likesText, 12.8);
         this.drawText(renderer, "  ·  Liked", textX + textWidth, textY, 12.8, PopupScreen.PINK);
      }

      double descriptionTop = headerBottom + 40.0;
      String description;
      if (details != null && details.description() != null && !details.description().isBlank()) {
         description = details.description();
      } else {
         description = "Shared with the Skiddy community.";
      }

      List<String> lines = this.wrap(renderer, description, width - 32.0, 13.5);
      int lineCount = Math.min(8, lines.size());
      Rect descriptionBox = new Rect(x, descriptionTop, width, lineCount * 20 + 26);
      this.card(renderer, descriptionBox);
      if (lineCount > 0) {
         double firstLineY = descriptionTop + 13.0;

         for (int line = 0; line < lineCount; line++) {
            String text = lines.get(line);
            this.drawText(renderer, text, x + 16.0, line * 20 + firstLineY, 13.5, PopupScreen.LABEL);
         }
      }

      double descriptionBottom = descriptionBox.bottom();
      double applyY = descriptionBottom + 20.0;
      Rect applyBounds = new Rect(x, descriptionBottom + 20.0, width, 44.0);
      this.accentButton(renderer, "apply", applyBounds, "Apply Config", this::openApply, this.detailBounds);
      Rect likeRow = new Rect(x, applyY + 64.0, width, 46.0);
      this.card(renderer, likeRow);
      String likeLabel;
      boolean likeActive;
      if (!liked) {
         likeLabel = "Like";
         likeActive = false;
      } else {
         likeLabel = "Liked";
         likeActive = this.requestPending ? !"like".equals(this.requestLabel) : true;
      }

      Runnable toggleLike = () -> this.toggleLike();
      this.listItem(renderer, likeRow, 0, 1, "like", PopupScreen.PINK, "thumbs-up", likeLabel, null, likeActive, toggleLike, this.detailBounds);
      if (this.requestPending && "like".equals(this.requestLabel)) {
         double right = likeRow.right();
         double top = likeRow.y();
         this.spinner(renderer, right - 24.0, top + 23.0, 7.0, PopupScreen.SECONDARY_LABEL);
      }

      return this.paragraph(renderer, "Applying replaces your current modules and settings.", x + 16.0, likeRow.bottom() + 8.0, width - 32.0);
   }

   private void renderDetailEmpty(GuiRenderer renderer, Rect bounds) {
      boolean loaded = this.community ? this.communityLoaded : this.ownLoaded;
      if (!loaded) {
         double x = bounds.x();
         double width = bounds.width();
         double y = bounds.y();
         double height = bounds.height();
         this.spinner(renderer, x + width * 0.5, height * 0.5 + y - 24.0, 11.0, PopupScreen.SECONDARY_LABEL);
      } else if (!this.profiles.isEmpty()) {
         this.emptyState(renderer, bounds, this.community ? "earth" : "configs", "No Config Selected", "Choose a config from the list.");
      } else {
         double cardBottom;
         if (this.community) {
            cardBottom = this.emptyState(renderer, bounds, "earth", "Nothing Here Yet", "Configs shared by other players show up here.");
         } else {
            cardBottom = this.emptyState(
               renderer, bounds, "configs", "No Configs Yet", "Save your current modules and settings as a config, then switch between setups anytime."
            );
         }

         if (!this.community) {
            double x = bounds.x();
            double width = bounds.width();
            Rect newBounds = new Rect(x + (width - 180.0) * 0.5, cardBottom + 18.0, 180.0, 42.0);
            this.accentButton(renderer, "empty-new", newBounds, "New Config", this::openNew, null);
         }
      }
   }

   private void renderIcon(GuiRenderer renderer, Rect bounds, double radius, ConfigProfile profile) {
      Color avatarColor = PopupScreen.avatarColor(profile.id());
      Color fill = this.iconFill.set(avatarColor).setA(64);
      renderer.drawGlassRect(fill, bounds.x(), bounds.y(), bounds.right(), bounds.bottom(), radius);
      Color outline = this.iconOutline.set(avatarColor).setA(110);
      double x = bounds.x();
      double y = bounds.y();
      double right = bounds.right();
      double bottom = bounds.bottom();
      renderer.drawRoundedOutline(outline, x, y, right, bottom, radius, 1.0);
      int scale = Math.max(1, (int)(bounds.width() * 0.8 * 0.0625));
      ItemStack stack = this.iconStack(profile);
      double left = bounds.x();
      double width = bounds.width();
      int size = (int)(16L * scale);
      int itemX = (int)Math.round(left + (width - size) * 0.5);
      double top = bounds.y();
      double height = bounds.height();
      int itemY = (int)Math.round(top + (height - size) * 0.5);
      renderer.drawItemCentered(stack, itemX, itemY, size, (float)(size * 0.0625));
   }

   private Item iconItem(ConfigProfile profile) {
      String itemId = profile.icon();
      if (itemId != null && !itemId.isEmpty()) {
         Identifier id = Identifier.tryParse(itemId);
         if (id != null && Registries.ITEM.containsId(id)) {
            return Registries.ITEM.get(id);
         }
      }

      return DEFAULT_ICONS[Math.floorMod(profile.id(), DEFAULT_ICONS.length)];
   }

   private ItemStack iconStack(ConfigProfile profile) {
      String cacheKey = profile.icon() != null && !profile.icon().isEmpty() ? profile.icon() : "#" + profile.id();
      ItemStack cached = this.iconStacks.get(cacheKey);
      if (cached != null) {
         return cached;
      }

      ItemStack stack = new ItemStack(this.iconItem(profile));
      this.iconStacks.put(cacheKey, stack);
      return stack;
   }

   private String iconName(ConfigProfile profile) {
      Item item = this.iconItem(profile);
      String cached = this.itemNames.get(item);
      if (cached == null) {
         String name = item.getName().getString();
         this.itemNames.put(item, name);
         return name;
      } else {
         return cached;
      }
   }

   private void pickIcon() {
      ConfigProfile profile = this.selectedProfile();
      if (profile != null) {
         if (!this.community) {
            int profileId = profile.id();
            MinecraftClient client = SkiddyClient.minecraftClient;
            IconSource<Item> items = IconSources.items();
            Item current = this.iconItem(profile);
            Item fallback = DEFAULT_ICONS[Math.floorMod(profileId, DEFAULT_ICONS.length)];
            Consumer<Item> onPick = item -> this.setIcon(profileId, item);
            ItemPickerScreen<Item> picker = ItemPickerScreen.forSingle("Config Icon", items, current, fallback, onPick, this);
            client.setScreen(picker);
         }
      }
   }

   private static String likesText(int count) {
      return count == 1 ? "1 like" : count + " likes";
   }

   private static String formatDate(long time) {
      String date = PopupScreen.formatRelativeTime(time);
      if (date.startsWith("Today") || date.startsWith("Yesterday") || date.startsWith("Just")) {
         date = Character.toLowerCase(date.charAt(0)) + date.substring(1);
      }

      return "Edited " + date;
   }

   private List<SharedConfigEntry> rows() {
      long now = System.currentTimeMillis();
      String filter = this.searchField.getText().strip().toLowerCase(Locale.ROOT);
      if (!this.rowsDirty && this.cachedSource == this.profiles && filter.equals(this.cachedFilter) && now - this.cachedAt < 30000L) {
         return this.cachedRows;
      }

      ArrayList<SharedConfigEntry> rows = new ArrayList<>();

      for (ConfigProfile profile : this.profiles) {
         SharedConfig details;
         if (this.community) {
            details = this.sharedConfig(profile.id());
         } else {
            details = null;
         }

         if (filter.isEmpty()
            || profile.name().toLowerCase(Locale.ROOT).contains(filter)
            || details != null && details.description() != null && details.description().toLowerCase(Locale.ROOT).contains(filter)) {
            if (!this.community) {
               long updated = profile.updatedAt();
               String date = formatDate(updated);
               String initial = PopupScreen.initial(profile.name());
               rows.add(new SharedConfigEntry(profile, date, initial, new String(), new String(), false));
            } else {
               String description;
               if (details != null && details.description() != null && !details.description().isBlank()) {
                  description = details.description().replace('\n', ' ');
               } else {
                  description = "Shared with the Skiddy community.";
               }

               String date = new String();
               String initial = PopupScreen.initial(profile.name());
               int likes = 0;
               if (details != null) {
                  likes = details.likes();
               }

               String likesText = likesText(likes);
               boolean liked = details != null && details.likedByMe();
               rows.add(new SharedConfigEntry(profile, date, initial, description, likesText, liked));
            }
         }
      }

      this.cachedRows = rows;
      this.cachedSource = this.profiles;
      this.cachedFilter = filter;
      this.cachedAt = now;
      this.rowsDirty = false;
      return this.cachedRows;
   }

   private int selectedRowIndex() {
      List<SharedConfigEntry> rows = this.rows();

      for (int index = 0; index < rows.size(); index++) {
         SharedConfigEntry row = rows.get(index);
         if (row.getConfigProfile().id() == this.selectedId) {
            return index;
         }
      }

      return -1;
   }

   private ConfigProfile selectedProfile() {
      for (ConfigProfile profile : this.profiles) {
         if (profile.id() == this.selectedId) {
            return profile;
         }
      }

      return null;
   }

   private SharedConfig sharedConfig(int id) {
      for (SharedConfig config : this.sharedConfigs) {
         if (config.id() == id) {
            return config;
         }
      }

      return null;
   }

   private static List<ConfigProfile> toProfiles(List<SharedConfig> details) {
      ArrayList<ConfigProfile> profiles = new ArrayList<>(details.size());

      for (SharedConfig entry : details) {
         int id = entry.id();
         String name = entry.name();
         String icon = entry.icon();
         profiles.add(new ConfigProfile(id, name, 0L, icon));
      }

      return List.copyOf(profiles);
   }

   private void refresh() {
      if (this.community) {
         this.sharedConfigs = List.of();
         this.communityLoaded = true;
         this.profiles = toProfiles(this.sharedConfigs);
      } else {
         List<ConfigProfile> own = this.profileService.listConfigs();
         this.ownConfigs = own == null ? List.of() : own;
         this.configLimit = this.profileService.configLimit();
         this.ownLoaded = true;
         this.profiles = this.ownConfigs;
      }

      this.rowsDirty = true;
      this.selectDefault();
   }

   private void selectDefault() {
      if (this.selectedProfile() == null) {
         this.selectedId = this.profiles.isEmpty() ? -1 : this.profiles.getFirst().id();
         if (!this.community) {
            for (ConfigProfile profile : this.profiles) {
               if (profile.id() == SkiddyClient.activeConfigId) {
                  this.selectedId = profile.id();
                  return;
               }
            }
         }
      }
   }

   private void select(int profileId) {
      if (profileId != this.selectedId) {
         this.selectedId = profileId;
         this.detailScrollTarget = 0.0;
         this.detailScroll = 0.0;
      }

      if (!this.wide) {
         this.detailOpen = true;
      }
   }

   private void moveSelection(int delta) {
      List<SharedConfigEntry> rows = this.rows();
      if (!rows.isEmpty()) {
         int current = this.selectedRowIndex();
         int target = 0;
         if (current >= 0) {
            target = Math.max(0, Math.min(rows.size() - 1, delta + current));
         }

         SharedConfigEntry row = rows.get(target);
         this.select(row.getConfigProfile().id());
         if (!this.wide) {
            this.detailOpen = false;
         }

         if (this.listBounds != null) {
            double rowPitch = this.community ? 74.0 : 62.0;
            double cardHeight = this.community ? 72.0 : 60.0;
            double scroll = this.listScrollTarget;
            double rowTop = rowPitch * target;
            if (!(scroll <= rowTop)) {
               this.listScrollTarget = rowPitch * target;
            } else {
               double currentScroll = this.listScrollTarget;
               double visibleHeight = this.listBounds.height();
               if (!(cardHeight + rowTop <= visibleHeight + currentScroll)) {
                  this.listScrollTarget = rowTop + cardHeight - this.listBounds.height();
               }
            }

            this.lastScrollTime = System.currentTimeMillis();
         }
      }
   }

   private void setCommunity(boolean community) {
      if (!this.requestPending) {
         if (community != this.community) {
            this.closeMenu();
            this.community = community;
            this.selectedId = -1;
            this.selectedRow = -1.0;
            this.listScrollTarget = 0.0;
            this.listScroll = 0.0;
            this.detailScrollTarget = 0.0;
            this.detailScroll = 0.0;
            this.detailOpen = false;
            if (this.community) {
               this.profiles = toProfiles(this.sharedConfigs);
            } else {
               this.profiles = this.ownConfigs;
            }

            this.rowsDirty = true;
            this.selectDefault();
            this.refresh();
         }
      }
   }

   private void setSort(String sort) {
      if (!this.requestPending) {
         if (!this.communitySort.equals(sort)) {
            this.communitySort = sort;
            this.listScrollTarget = 0.0;
            this.listScroll = 0.0;
            this.refresh();
         }
      }
   }

   private void toggleLike() {
      ConfigProfile profile = this.selectedProfile();
      if (profile != null) {
         if (this.community) {
            if (this.beginRequest("like")) {
               this.profileService.toggleLike(profile.id());
            }
         }
      }
   }

   private void openAddMenu(Rect anchorBounds) {
      ArrayList<ContextMenuItem> items = new ArrayList<>();
      items.add(new ContextMenuItem("new", "New Config", "plus", false, false, () -> this.openNew()));
      items.add(new ContextMenuItem("import", "Import from Code", "download", false, false, () -> this.openImport()));
      double right = anchorBounds.right();
      double bottom = anchorBounds.bottom();
      this.openMenu(items, right, bottom + 6.0, true);
   }

   private void openRowMenu(double x, double y) {
      ConfigProfile profile = this.selectedProfile();
      if (profile != null) {
         ArrayList<ContextMenuItem> items = new ArrayList<>();
         if (!this.community) {
            boolean active = profile.id() == SkiddyClient.activeConfigId;
            String loadLabel = active ? "Reload" : "Load";
            items.add(new ContextMenuItem("load", loadLabel, "play", false, false, () -> this.openLoad()));
            items.add(new ContextMenuItem("save", "Save Current Settings", "download", false, false, () -> this.openSave()));
            items.add(new ContextMenuItem("rename", "Rename", "edit", false, false, () -> this.openRename()));
            items.add(new ContextMenuItem("icon", "Change Icon", "inventory", false, false, () -> this.pickIcon()));
            items.add(new ContextMenuItem("duplicate", "Duplicate", "copy", false, false, () -> this.openDuplicate()));
            if (active) {
               items.add(new ContextMenuItem("share", "Share", "share-up", false, false, () -> this.openShare()));
            }

            items.add(new ContextMenuItem("delete", "Delete", "trash", true, true, () -> this.openDelete()));
         } else {
            SharedConfig details = this.sharedConfig(profile.id());
            items.add(new ContextMenuItem("apply", "Apply", "play", false, false, () -> this.openApply()));
            String likeLabel = details != null && details.likedByMe() ? "Unlike" : "Like";
            items.add(new ContextMenuItem("like", likeLabel, "thumbs-up", false, false, () -> this.toggleLike()));
         }

         this.openMenu(items, x, y, false);
      }
   }

   private static boolean needsSelection(ConfigAction action) {
      return action == ConfigAction.LOAD
         || action == ConfigAction.SAVE
         || action == ConfigAction.DELETE
         || action == ConfigAction.RENAME
         || action == ConfigAction.DUPLICATE
         || action == ConfigAction.APPLY;
   }

   private void openAction(ConfigAction action) {
      if (!this.requestPending) {
         this.closeMenu();
         ConfigProfile selected = this.selectedProfile();
         boolean needsSelection = needsSelection(action);
         if (selected != null || !needsSelection) {
            if ((action == ConfigAction.NEW || action == ConfigAction.DUPLICATE) && this.ownConfigs.size() >= this.configLimit) {
               action = ConfigAction.LIMIT;
            }

            this.actionProfile = selected;
            this.action = action;
            this.shareCode = new String();
            String quotedName = selected != null ? "“" + selected.name() + "”" : new String();
            boolean active = selected != null && selected.id() == SkiddyClient.activeConfigId;

            AlertDialog dialog = switch (action) {
               case NEW -> new AlertDialog("New Config")
                  .message("Save your current modules and settings under a new name.")
                  .messageBox(new String(), "Config Name", 64)
                  .buttons("Cancel", "Save");
               case IMPORT -> new AlertDialog("Import Config")
                  .message("Enter the 10-character code that was shared with you.")
                  .codeInput()
                  .buttons("Cancel", "Import");
               case SHARE -> {
                  AlertDialog share = new AlertDialog("Share Current Setup")
                     .message("Create a code others can use to import your current modules and settings. Friends and chat macros aren't included.");
                  String defaultName = this.activeConfigName();
                  yield share.messageBox(defaultName, "Name", 64).buttons("Cancel", "Create Code");
               }
               case RENAME -> {
                  AlertDialog rename = new AlertDialog("Rename Config").message("Enter a new name for " + quotedName + ".");
                  yield rename.messageBox(selected.name(), "Config Name", 64).buttons("Cancel", "Rename");
               }
               case DUPLICATE -> {
                  AlertDialog duplicate = new AlertDialog("Duplicate Config")
                     .message("The copy starts with the saved modules and settings of " + quotedName + ".");
                  String copyName = this.copyName(selected.name());
                  yield duplicate.messageBox(copyName, "Config Name", 64).buttons("Cancel", "Duplicate");
               }
               case LOAD -> {
                  AlertDialog load = new AlertDialog((active ? "Reload " : "Load ") + quotedName + "?");
                  String message = active ? "Changes you haven't saved to this config will be lost." : "This replaces your current modules and settings.";
                  yield load.message(message).buttons("Cancel", active ? "Reload" : "Load");
               }
               case SAVE -> new AlertDialog("Replace " + quotedName + "?")
                  .message("This saves your current modules and settings into this config.")
                  .buttons("Cancel", "Replace");
               case DELETE -> new AlertDialog("Delete " + quotedName + "?")
                  .message("This config will be deleted. Your current settings won't change.")
                  .buttons("Cancel", "Delete")
                  .destructive();
               case RESET -> new AlertDialog("Reset All Settings?")
                  .message("Every module and setting goes back to its default, including your friends list and chat macros. Saved configs aren't affected.")
                  .buttons("Cancel", "Reset")
                  .destructive();
               case APPLY -> new AlertDialog("Apply " + quotedName + "?")
                  .message("This replaces your current modules and settings.")
                  .buttons("Cancel", "Apply");
               case LIMIT -> new AlertDialog("Config Limit Reached")
                  .message("You can keep up to " + this.configLimit + " configs. Delete one to make room for another.")
                  .buttons(null, "OK");
               default -> null;
            };
            if (dialog != null) {
               AlertDialog withConfirm = dialog.onConfirm(this::confirmAction);
               AlertDialog withCancel = withConfirm.onCancel(this::onActionCancelled);
               this.showAlert(withCancel);
            }
         }
      }
   }

   private String activeConfigName() {
      for (ConfigProfile profile : this.ownConfigs) {
         if (profile.id() == SkiddyClient.activeConfigId) {
            return profile.name();
         }
      }

      return "My Setup";
   }

   private String copyName(String name) {
      String base = name.substring(0, Math.min(48, name.length()));
      String candidate = base + " Copy";

      for (int number = 2; this.nameTaken(candidate, -1); number++) {
         candidate = base + " Copy " + number;
      }

      return candidate;
   }

   private boolean nameTaken(String name, int excludedId) {
      for (ConfigProfile profile : this.ownConfigs) {
         if (excludedId != profile.id()) {
            String profileName = profile.name();
            if (profileName.equalsIgnoreCase(name)) {
               return true;
            }
         }
      }

      return false;
   }

   private void finishAction() {
      this.action = ConfigAction.NONE;
      this.closeAlert();
   }

   private void confirmAction() {
      if (!this.requestPending) {
         ConfigAction action = this.action;
         if (action == ConfigAction.NONE || action == ConfigAction.LIMIT) {
            this.finishAction();
         } else if (action == ConfigAction.SHARE && !this.shareCode.isEmpty()) {
            SkiddyClient.minecraftClient.keyboard.setClipboard(this.shareCode);
            this.finishAction();
            this.showToast("Code copied", false);
         } else {
            String input = this.getAlertInput().strip();
            if (action == ConfigAction.NEW || action == ConfigAction.RENAME || action == ConfigAction.DUPLICATE) {
               if (input.isEmpty()) {
                  this.setAlertError("Enter a config name.");
                  return;
               }

               int excludedId = action != ConfigAction.RENAME ? -1 : this.actionProfile.id();
               if (this.nameTaken(input, excludedId)) {
                  this.setAlertError("That name is already in use.");
                  return;
               }
            }

            if (action == ConfigAction.SHARE && input.isEmpty()) {
               this.setAlertError("Enter a name for the shared setup.");
            } else if (action == ConfigAction.IMPORT && !input.matches("[A-Za-z0-9]{10}")) {
               this.setAlertError("Enter all 10 characters of the code.");
            } else if (action == ConfigAction.RESET) {
               this.profileService.resetSettings();
               this.finishAction();
               this.showToast("Settings reset", false);
            } else if (this.beginRequest("alert-confirm")) {
               String message = "Done";

               try {
                  switch (action) {
                     case NEW:
                        this.profileService.saveConfig(0, input);
                        message = "Config saved";
                     case IMPORT:
                     default:
                        break;
                     case SHARE:
                        this.shareName = input;
                        this.profileService.shareConfig(input);
                        message = "Exported to .minecraft/skiddy/exports";
                        break;
                     case RENAME:
                        this.profileService.renameConfig(this.actionProfile.id(), input);
                        message = "Renamed";
                        break;
                     case DUPLICATE:
                        this.profileService.duplicateConfig(this.actionProfile.id(), input);
                        message = "Config duplicated";
                        break;
                     case LOAD:
                        this.profileService.loadConfig(this.actionProfile.id());
                        message = "Config loaded";
                        break;
                     case SAVE:
                        this.profileService.saveConfig(this.actionProfile.id(), this.actionProfile.name());
                        message = "Config saved";
                        break;
                     case DELETE:
                        this.profileService.deleteConfig(this.actionProfile.id());
                        this.selectedId = -1;
                        message = "Config deleted";
                  }
               } catch (RuntimeException e) {
                  this.endRequest();
                  this.setAlertError(e.getMessage() == null ? "Something went wrong." : e.getMessage());
                  return;
               }

               this.endRequest();
               this.finishAction();
               this.refresh();
               this.showToast(message, false);
            }
         }
      }
   }

   @Override
   public boolean onClick(HitWidget hit, int button, boolean doubleClick, double mouseX, double mouseY) {
      if (this.isDetailAnimating()) {
         return true;
      }

      if (hit == null) {
         return false;
      }

      if (!hit.id().startsWith("row:")) {
         return false;
      }

      if (button != 1) {
         return false;
      }

      hit.action().run();
      if (!this.wide) {
         this.detailOpen = false;
      }

      this.openRowMenu(mouseX, mouseY);
      return true;
   }

   @Override
   public boolean onScroll(double mouseX, double mouseY, double amount) {
      if (this.listBounds != null && this.listBounds.contains(mouseX, mouseY)) {
         double rowPitch = this.community ? 74.0 : 62.0;
         double scroll = this.listScrollTarget;
         double maxScroll = Math.max(0.0, this.listContentHeight - this.listBounds.height());
         this.listScrollTarget = PopupScreen.clamp(scroll - amount * rowPitch, 0.0, maxScroll);
         this.lastScrollTime = System.currentTimeMillis();
         return true;
      }

      if (this.detailBounds == null) {
         return false;
      }

      if (!this.detailBounds.contains(mouseX, mouseY)) {
         return false;
      }

      this.detailScrollTarget = PopupScreen.clamp(amount * -48.0 + this.detailScrollTarget, 0.0, this.detailMaxScroll);
      return true;
   }

   @Override
   public boolean onEscape() {
      if (this.searchField.isFocused()) {
         this.focus(null);
         return true;
      }

      if (this.wide) {
         return false;
      }

      if (!this.detailOpen) {
         return false;
      }

      this.detailOpen = false;
      return true;
   }

   @Override
   public boolean onKey(KeyInput keyInput, int keyCode, boolean control) {
      boolean enter = keyCode == 257 || keyCode == 335;
      if (this.searchField.isFocused()) {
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
            this.searchField.moveCursorToEnd();
            return true;
         }

         if (control && keyCode == 78) {
            this.openAction(ConfigAction.NEW);
            return true;
         }

         if (enter && this.keyboardFocus && this.focusedId != null) {
            return false;
         }

         if (enter && this.selectedProfile() != null) {
            this.openAction(this.community ? ConfigAction.APPLY : ConfigAction.LOAD);
            return true;
         }

         if (keyCode == 265 || keyCode == 264) {
            this.moveSelection(keyCode != 265 ? 1 : -1);
            return true;
         }

         if (keyCode != 261 && keyCode != 259) {
            return false;
         }

         if (this.community) {
            return false;
         }

         if (this.selectedProfile() == null) {
            return false;
         }

         this.openAction(ConfigAction.DELETE);
         return true;
      }
   }

   @Override
   public void onFocusMoved(HitWidget widget) {
      if (this.detailBounds != null) {
         if (widget.clip() == this.detailBounds) {
            Rect bounds = widget.bounds();
            double top = bounds.y();
            double paneTop = this.detailBounds.y();
            if (!(paneTop + 56.0 <= top)) {
               double scroll = this.detailScrollTarget;
               double paneTop2 = this.detailBounds.y();
               double top2 = widget.bounds().y();
               this.detailScrollTarget = scroll - (paneTop2 + 56.0 - top2 + 12.0);
            } else {
               bounds = widget.bounds();
               double bottom = bounds.bottom();
               double paneBottom = this.detailBounds.bottom();
               if (bottom > paneBottom) {
                  double scroll = this.detailScrollTarget;
                  double bottom2 = widget.bounds().bottom();
                  double paneBottom2 = this.detailBounds.bottom();
                  this.detailScrollTarget = scroll + (bottom2 - paneBottom2 + 12.0);
               }
            }
         }
      }
   }

   private void onActionCancelled() {
      this.action = ConfigAction.NONE;
   }

   private void openImport() {
      this.showToast("Drop .json configs into .minecraft/skiddy/configs", false);
      this.refresh();
   }

   private void setIcon(int profileId, Item item) {
      this.profileService.setConfigIcon(profileId, Registries.ITEM.getId(item).toString());
      this.refresh();
   }

   private void openNew() {
      this.openAction(ConfigAction.NEW);
   }

   private void openApply() {
      this.openAction(ConfigAction.APPLY);
   }

   private void openDelete() {
      this.openAction(ConfigAction.DELETE);
   }

   private void openDuplicate() {
      this.openAction(ConfigAction.DUPLICATE);
   }

   private void openRename() {
      this.openAction(ConfigAction.RENAME);
   }

   private void openSave() {
      this.openAction(ConfigAction.SAVE);
   }

   private void openLoad() {
      this.openAction(ConfigAction.LOAD);
   }

   private void closeDetail() {
      this.detailOpen = false;
   }

   private void openReset() {
      this.openAction(ConfigAction.RESET);
   }

   private void applyRow(int profileId) {
      this.select(profileId);
      this.openAction(ConfigAction.APPLY);
   }

   private void selectRow(int profileId) {
      this.select(profileId);
   }

   private void openShare() {
      this.openAction(ConfigAction.SHARE);
   }

   private void openAddMenuAt(Rect anchor) {
      this.openAddMenu(anchor);
   }

   private void onSearchChanged() {
      this.rowsDirty = true;
      this.listScrollTarget = 0.0;
   }

   private void sortNewest() {
      this.setSort("new");
   }

   private void sortByLikes() {
      this.setSort("likes");
   }

   private void showCommunity() {
      this.setCommunity(true);
   }

   private void showOwn() {
      this.setCommunity(false);
   }

   private static int compareProfiles(ConfigProfile first, ConfigProfile second) {
      int byTime = Long.compare(second.updatedAt(), first.updatedAt());
      return byTime != 0 ? byTime : String.CASE_INSENSITIVE_ORDER.compare(first.name(), second.name());
   }
}
