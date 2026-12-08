package dev.skiddy.gui.popup;

import dev.skiddy.SkiddyClient;
import dev.skiddy.animation.Animations;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.Rect;
import dev.skiddy.gui.widget.HitWidget;
import dev.skiddy.gui.widget.TextField;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.icon.IconSource;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.setting.ItemColorMapSetting;
import dev.skiddy.setting.ItemSetSetting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;

public class ItemPickerScreen<T> extends PopupScreen {
   private static final Color TILE_SELECTED = new Color(10, 132, 255, 51);
   private static final Color TILE_HOVERED = new Color(255, 255, 255);
   private final ColorMode mode;
   public final IconSource<T> items;
   private final String title;
   private final List<ItemTile<T>> tiles = new ArrayList<>();
   private final TextField textField = new TextField("", 64);
   private final Set<T> selection = new HashSet<>();
   private final Map<T, Color> colors = new HashMap<>();
   private final Map<T, Color> removedColors = new HashMap<>();
   private final Consumer<Set<T>> onMulti;
   private final Consumer<Map<T, Color>> onColor;
   private final Consumer<T> onSingle;
   private final T defaultValue;
   private final ItemColorMapSetting<T> colorSetting;
   private final Runnable[] tabActions = new Runnable[]{() -> this.showAll(), () -> this.showSelected()};
   private final List<ItemTile<T>> selectedTiles = new ArrayList<>();
   private final Color tileColor = new Color();
   private final Color swatchColor = new Color();
   private List<ItemTile<T>> filteredTiles;
   private T selected;
   private boolean selectedTilesDirty = true;
   private boolean canSelectAllDirty = true;
   private boolean canSelectAll;
   private boolean scrollToSelection;
   private int tab;
   private int selectionCount = -1;
   private int columns = 1;
   private int layoutVersion;
   private String[] tabLabels = new String[]{"All", "Selected"};
   private double tabThumb;
   private double scroll;
   private double scrollTarget;
   private double contentHeight;
   private double maxScroll;
   private double scrollbarHover;
   private double thumbGrabOffset = -1.0;
   private double cellWidth;
   private double layoutScale;
   private long lastScrollTime;
   private long fontGeneration = -1L;
   private Rect listBounds;
   private Screen parent;

   public static <T> ItemPickerScreen<T> forItemSet(ItemSetSetting<T> setting) {
      IconSource<T> items = setting.getIconSource();
      String title = setting.getLabel();
      ItemPickerScreen<T> screen = new ItemPickerScreen<>(ColorMode.MULTI, items, title, setting::setValues, null, null, null, null);
      screen.selection.addAll(setting.getValues());
      return screen;
   }

   public static <T> ItemPickerScreen<T> forColorMap(ItemColorMapSetting<T> setting) {
      IconSource<T> items = setting.getIconSource();
      String title = setting.getLabel();
      ItemPickerScreen<T> screen = new ItemPickerScreen<>(ColorMode.COLOR, items, title, null, setting::setColors, null, null, setting);
      screen.colors.putAll(setting.getColors());
      return screen;
   }

   public static <T> ItemPickerScreen<T> forSingle(String title, IconSource<T> items, T selected, T defaultValue, Consumer<T> onSelect) {
      return forSingle(title, items, selected, defaultValue, onSelect, null);
   }

   public static <T> ItemPickerScreen<T> forSingle(String title, IconSource<T> items, T selected, T defaultValue, Consumer<T> onSingle, Screen parent) {
      ItemPickerScreen<T> screen = new ItemPickerScreen<>(ColorMode.SINGLE, items, title, null, null, onSingle, defaultValue, null);
      screen.selected = selected;
      screen.scrollToSelection = selected != null;
      screen.parent = parent;
      return screen;
   }

   private ItemPickerScreen(
      ColorMode mode,
      IconSource<T> items,
      String title,
      Consumer<Set<T>> onMulti,
      Consumer<Map<T, Color>> onColor,
      Consumer<T> onSingle,
      T defaultValue,
      ItemColorMapSetting<T> colorSetting
   ) {
      super(title);
      this.mode = mode;
      this.items = items;
      this.title = title;
      this.onMulti = onMulti;
      this.onColor = onColor;
      this.onSingle = onSingle;
      this.defaultValue = defaultValue;
      this.colorSetting = colorSetting;

      for (T item : items.getEntries()) {
         this.tiles.add(new ItemTile<>(this, item, this.tiles.size()));
      }

      this.filteredTiles = this.tiles;
      this.registerTextField("search", this.textField);
      this.textField.setListener(() -> this.filter());
   }

   @Override
   public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
      if (SkiddyClient.minecraftClient.currentScreen == this
         && SkiddyClient.skiddyClient.previousScreen != null
         && !(SkiddyClient.skiddyClient.previousScreen instanceof ChatScreen)) {
         SkiddyClient.skiddyClient.previousScreen.render(context, 0, 0, deltaTicks);
      }
   }

   @Override
   public void close() {
      SkiddyClient.minecraftClient.setScreen(this.parent != null ? this.parent : SkiddyClient.skiddyClient.clickGuiScreen);
   }

   @Override
   public double getPopupWidth() {
      return 900.0;
   }

   @Override
   public double getPopupHeight() {
      return 680.0;
   }

   @Override
   public TextField getTypingTarget() {
      return this.textField;
   }

   @Override
   public void tick() {
      this.tabThumb = this.tab;
      this.scroll = Animations.approach(this.scroll, this.scrollTarget, 0.12);
      int count = this.mode == ColorMode.MULTI ? this.selection.size() : this.colors.size();
      if (count != this.selectionCount) {
         this.selectionCount = count;
         this.tabLabels = new String[]{"All", count > 0 ? "Selected (" + count + ")" : "Selected"};
      }
   }

   @Override
   public void renderContent(GuiRenderer renderer) {
      this.textButton(
         renderer, "cancel", "Cancel", this.popupBounds.x() + 14.0, this.popupBounds.y() + 12.0, 34.0, 14.8, false, false, PopupScreen.LINK, this::close
      );
      this.drawLabel(
         renderer,
         this.title,
         new Rect(this.popupBounds.x() + 120.0, this.popupBounds.y() + 12.0, this.popupBounds.width() - 240.0, 34.0),
         16.5,
         PopupScreen.LABEL,
         true
      );
      this.textButton(
         renderer, "done", "Done", this.popupBounds.right() - 14.0, this.popupBounds.y() + 12.0, 34.0, 14.8, true, true, PopupScreen.LINK, () -> this.done()
      );
      double left = this.popupBounds.x() + 24.0;
      double width = this.popupBounds.width() - 48.0;
      double top = this.popupBounds.y() + 60.0;
      boolean hasTabs = this.mode != ColorMode.SINGLE;
      this.searchField(renderer, "search", this.textField, new Rect(left, top, hasTabs ? width - 256.0 : width, 36.0), "Search");
      if (hasTabs) {
         this.segmentedControl(
            renderer, "tabs", new Rect(left + width - 244.0, top + 2.0, 244.0, 32.0), this.tabLabels, this.tab, this.tabThumb, this.tabActions, 12.5
         );
      }

      double listTop = top + 48.0;
      double listBottom = this.popupBounds.bottom() - 54.0;
      this.listBounds = new Rect(left - 6.0, listTop, width + 12.0, Math.max(0.0, listBottom - listTop));
      this.renderTiles(renderer);
      this.renderFooter(renderer, listBottom);
   }

   private void renderTiles(GuiRenderer renderer) {
      List<ItemTile<T>> visible = this.visibleTiles();
      double innerWidth = this.listBounds.width() - 12.0;
      double rowHeight = 102.0;
      this.columns = Math.max(1, (int)((innerWidth + 6.0) / 84.0));
      double cellWidth = (innerWidth - (this.columns - 1) * 6.0) / this.columns;
      this.contentHeight = (visible.size() + this.columns - 1) / this.columns * rowHeight - 6.0 + 12.0;
      this.maxScroll = Math.max(0.0, this.contentHeight - this.listBounds.height());
      if (this.scrollToSelection) {
         this.scrollToSelection = false;
         int visibleRows = (int)(this.listBounds.height() / rowHeight);

         for (int i = 0; i < visible.size(); i++) {
            if (visible.get(i).value == this.selected) {
               this.scroll = this.scrollTarget = Math.max(0, i / this.columns - (visibleRows - 1) / 2) * rowHeight;
            }
         }
      }

      this.scrollTarget = PopupScreen.clamp(this.scrollTarget, 0.0, this.maxScroll);
      this.scroll = PopupScreen.clamp(this.scroll, 0.0, this.maxScroll);
      if (visible.isEmpty()) {
         this.renderEmpty(renderer);
      } else {
         this.updateLayout(cellWidth - 10.0);
         renderer.pushScissorRectangle(this.listBounds.x(), this.listBounds.y(), this.listBounds.width(), this.listBounds.height());

         try {
            int first = (int)(this.scroll / rowHeight) * this.columns;
            int end = Math.min(visible.size(), ((int)((this.scroll + this.listBounds.height()) / rowHeight) + 1) * this.columns);

            for (int i = first; i < end; i++) {
               double cellX = this.listBounds.x() + 6.0 + i % this.columns * (cellWidth + 6.0);
               double cellY = this.listBounds.y() + 6.0 + i / this.columns * rowHeight - this.scroll;
               this.renderTile(renderer, visible.get(i), new Rect(cellX, cellY, cellWidth, 96.0));
            }
         } finally {
            renderer.popScissorRectangle();
         }

         this.renderScrollbar(renderer);
      }
   }

   private void renderTile(GuiRenderer renderer, ItemTile<T> tile, Rect bounds) {
      boolean selected = this.isSelected(tile.value);
      boolean hovered = this.isHovered(bounds, this.listBounds, 0) && !this.isOverScrollbar(this.mouseX, this.mouseY);
      Rect swatch = new Rect(bounds.x() + (bounds.width() - 56.0) / 2.0, bounds.y() + 6.0, 56.0, 56.0);
      Color fill = hovered ? PopupScreen.HIGHLIGHT : PopupScreen.CARD;
      if (selected && this.mode == ColorMode.COLOR) {
         Color color = this.colors.get(tile.value);
         fill = this.tileColor.set(color.r, color.g, color.b, hovered ? 84 : 64);
      } else if (selected) {
         fill = TILE_SELECTED;
      }

      renderer.drawGlassRect(fill, swatch.x(), swatch.y(), swatch.right(), swatch.bottom(), 14.0);
      this.addHitWidget(renderer, tile.tileId, bounds, 14.0, () -> this.onTileClick(tile), null, this.listBounds, 0);
      renderer.drawItemCentered(this.items.getIcon(tile.value), (int)Math.round(swatch.x() + 10.0), (int)Math.round(swatch.y() + 10.0), 36, 2.0F);
      if (tile.layoutVersion != this.layoutVersion) {
         this.layoutLabel(renderer, tile);
      }

      Color textColor = selected ? PopupScreen.LABEL : PopupScreen.SECONDARY_LABEL;
      double textY = swatch.bottom() + 5.0;
      this.drawLabel(renderer, tile.firstLine, new Rect(bounds.x(), textY, bounds.width(), 14.0), 11.0, textColor, false);
      if (tile.secondLine != null) {
         this.drawLabel(renderer, tile.secondLine, new Rect(bounds.x(), textY + 13.5, bounds.width(), 14.0), 11.0, textColor, false);
      }

      if (selected) {
         double badgeX = swatch.right() - 4.0;
         double badgeY = swatch.y() + 4.0;
         renderer.drawGlassCircle(TILE_HOVERED, badgeX, badgeY, 10.0);
         if (this.mode == ColorMode.COLOR) {
            Color color = this.colors.get(tile.value);
            renderer.drawGlassCircle(this.tileColor.set(color.r, color.g, color.b, 255), badgeX, badgeY, 8.0);
            this.addHitWidget(
               renderer, tile.swatchId, new Rect(badgeX - 12.0, badgeY - 12.0, 24.0, 24.0), 12.0, () -> this.onTileColor(tile), null, this.listBounds, 0
            );
         } else {
            renderer.drawGlassCircle(PopupScreen.ACCENT, badgeX, badgeY, 8.5);
            renderer.drawIcon("check", badgeX - 5.5, badgeY - 5.5, 11.0, PopupScreen.LABEL);
         }
      }
   }

   private void renderEmpty(GuiRenderer renderer) {
      String query = this.textField.getText().strip();
      if (!query.isEmpty()) {
         this.emptyState(renderer, this.listBounds, "magnifying-glass", "No Results for “" + query + "”", "Check the spelling or try a new search.");
      } else if (this.tab == 1) {
         this.emptyState(renderer, this.listBounds, "check", "Nothing Selected", "Pick something from All and it shows up here.");
      } else {
         this.emptyState(renderer, this.listBounds, null, "Nothing to Show", "This list is empty.");
      }
   }

   private void renderScrollbar(GuiRenderer renderer) {
      if (!(this.maxScroll <= 0.0)) {
         boolean active = this.thumbGrabOffset >= 0.0 || this.activeLayer() == 0 && this.isOverScrollbar(this.mouseX, this.mouseY);
         this.scrollbarHover = Animations.approach(this.scrollbarHover, active ? 1.0 : 0.0, 0.12);
         double visibility = Math.max(this.scrollbarHover, 1.0 - PopupScreen.clamp((System.currentTimeMillis() - this.lastScrollTime - 700L) / 400.0, 0.0, 1.0));
         if (!(visibility <= 0.01)) {
            double thumbHeight = this.thumbHeight();
            double thumbY = this.listBounds.y() + this.scroll / this.maxScroll * (this.listBounds.height() - thumbHeight);
            double thickness = 3.0 + 3.0 * this.scrollbarHover;
            double right = this.listBounds.right() - 2.0;
            this.swatchColor.set(255, 255, 255, (int)((110.0 + 60.0 * this.scrollbarHover) * visibility));
            renderer.drawGlassRect(this.swatchColor, right - thickness, thumbY + 2.0, right, thumbY + thumbHeight - 2.0, thickness / 2.0);
         }
      }
   }

   private void renderFooter(GuiRenderer renderer, double y) {
      renderer.fillBox(this.popupBounds.x(), y, this.popupBounds.right(), y + 1.0, PopupScreen.SEPARATOR);
      double buttonY = y + 1.0 + 9.5;
      boolean single = this.mode == ColorMode.SINGLE;
      boolean canClear = single ? this.selected != this.defaultValue : this.selectionCount > 0;
      String clearLabel = single ? "Reset" : "Clear All";
      Color clearColor;
      if (!canClear) {
         clearColor = PopupScreen.TERTIARY_LABEL;
      } else {
         clearColor = single ? PopupScreen.LINK : PopupScreen.RED;
      }

      double buttonWidth = this.textButton(
         renderer,
         "clear",
         clearLabel,
         this.popupBounds.x() + 14.0,
         buttonY,
         34.0,
         14.8,
         false,
         false,
         clearColor,
         canClear ? () -> this.clearSelection() : null
      );
      if (!single) {
         boolean selectable = this.canSelectAll();
         buttonWidth = Math.max(
            buttonWidth,
            this.textButton(
               renderer,
               "select-all",
               "Select All",
               this.popupBounds.right() - 14.0,
               buttonY,
               34.0,
               14.8,
               true,
               false,
               selectable ? PopupScreen.LINK : PopupScreen.TERTIARY_LABEL,
               selectable ? () -> this.selectAll() : null
            )
         );
      }

      String subtitle = null;
      String title;
      if (single) {
         if (this.selected == null) {
            title = "None Selected";
         } else {
            title = this.displayName(this.selected);
         }
      } else {
         title = this.selectionCount != 0 ? this.selectionCount + " Selected" : "None Selected";
         if (this.mode == ColorMode.COLOR) {
            subtitle = "Click a swatch or right-click to change a color";
         }
      }

      if (subtitle == null && !this.textField.getText().isBlank()) {
         int results = this.visibleTiles().size();
         subtitle = results == 1 ? "1 Result" : results + " Results";
      }

      Rect box = new Rect(this.popupBounds.x() + 28.0 + buttonWidth, y + 1.0, this.popupBounds.width() - 56.0 - buttonWidth * 2.0, 53.0);
      if (subtitle == null) {
         this.drawLabel(renderer, title, box, 13.0, PopupScreen.LABEL, false);
      } else {
         double centerY = box.y() + box.height() / 2.0;
         this.drawLabel(renderer, title, new Rect(box.x(), centerY - 16.0, box.width(), 16.0), 12.5, PopupScreen.LABEL, false);
         this.drawLabel(renderer, subtitle, new Rect(box.x(), centerY + 1.0, box.width(), 15.0), 11.0, PopupScreen.SECONDARY_LABEL, false);
      }
   }

   private double thumbHeight() {
      return Math.max(36.0, this.listBounds.height() * this.listBounds.height() / this.contentHeight);
   }

   private boolean isOverScrollbar(double x, double y) {
      if (this.maxScroll > 0.0 && this.listBounds != null) {
         double right = this.listBounds.right();
         return x >= right - 12.0 && x < this.listBounds.right() && y >= this.listBounds.y() && y < this.listBounds.bottom();
      } else {
         return false;
      }
   }

   private void updateLayout(double cellWidth) {
      long fontVersion = FontManager.getGeneration();
      if (cellWidth != this.cellWidth || this.scale != this.layoutScale || fontVersion != this.fontGeneration) {
         this.cellWidth = cellWidth;
         this.layoutScale = this.scale;
         this.fontGeneration = fontVersion;
         this.layoutVersion++;
      }
   }

   private void layoutLabel(GuiRenderer renderer, ItemTile<T> tile) {
      String name = tile.getDisplayName();
      List<String> lines = this.wrap(renderer, name, this.cellWidth, 11.0);
      tile.firstLine = lines.isEmpty() ? "" : lines.get(0);
      if (lines.size() < 2) {
         tile.secondLine = null;
      } else if (lines.size() == 2) {
         tile.secondLine = lines.get(1);
      } else {
         StringBuilder rest = new StringBuilder(lines.get(1));

         for (int i = 2; i < lines.size(); i++) {
            rest.append(' ').append(lines.get(i));
         }

         tile.secondLine = this.truncate(renderer, rest.toString(), this.cellWidth, 11.0);
      }

      tile.layoutVersion = this.layoutVersion;
   }

   private List<ItemTile<T>> visibleTiles() {
      if (this.tab == 0) {
         return this.filteredTiles;
      }

      if (this.selectedTilesDirty) {
         this.selectedTiles.clear();

         for (ItemTile<T> tile : this.filteredTiles) {
            if (this.isSelected(tile.value)) {
               this.selectedTiles.add(tile);
            }
         }

         this.selectedTilesDirty = false;
      }

      return this.selectedTiles;
   }

   private boolean isSelected(T value) {
      return switch (this.mode) {
         case MULTI -> this.selection.contains(value);
         case COLOR -> this.colors.containsKey(value);
         case SINGLE -> value == this.selected;
      };
   }

   private boolean canSelectAll() {
      if (this.canSelectAllDirty) {
         this.canSelectAll = false;

         for (ItemTile<T> tile : this.filteredTiles) {
            if (!this.isSelected(tile.value)) {
               this.canSelectAll = true;
               break;
            }
         }

         this.canSelectAllDirty = false;
      }

      return this.canSelectAll;
   }

   private String displayName(T value) {
      for (ItemTile<T> tile : this.tiles) {
         if (tile.value == value) {
            return tile.getDisplayName();
         }
      }

      return this.items.getName(value);
   }

   private void setTab(int tab) {
      if (this.tab != tab) {
         this.tab = tab;
         this.scrollTarget = 0.0;
         this.scroll = 0.0;
         this.selectedTilesDirty = true;
      }
   }

   private void toggle(ItemTile<T> tile) {
      T value = tile.value;
      switch (this.mode) {
         case MULTI:
            if (!this.selection.remove(value)) {
               this.selection.add(value);
            }
            break;
         case COLOR:
            Color removed = this.colors.remove(value);
            if (removed != null) {
               this.removedColors.put(value, removed);
            } else {
               Color previous = this.removedColors.remove(value);
               this.colors.put(value, previous != null ? previous : this.colorSetting.randomColor(value));
            }
            break;
         case SINGLE:
            this.selected = value;
      }

      this.canSelectAllDirty = true;
   }

   private void pickColor(ItemTile<T> tile) {
      T value = tile.value;
      Color color = this.colors.get(value);
      if (color == null) {
         color = this.removedColors.getOrDefault(value, this.colorSetting.randomColor(value));
      }

      SkiddyClient.minecraftClient.setScreen(new CallbackColorPickerScreen(tile.getDisplayName(), color, newColor -> this.setColor(value, newColor), this));
   }

   private void clearSelection() {
      switch (this.mode) {
         case MULTI:
            this.selection.clear();
            break;
         case COLOR:
            this.removedColors.putAll(this.colors);
            this.colors.clear();
            break;
         case SINGLE:
            this.selected = this.defaultValue;
      }

      this.canSelectAllDirty = true;
      this.selectedTilesDirty = true;
   }

   private void selectAll() {
      for (ItemTile<T> tile : this.filteredTiles) {
         if (this.mode == ColorMode.MULTI) {
            this.selection.add(tile.value);
         } else if (!this.colors.containsKey(tile.value)) {
            Color previous = this.removedColors.remove(tile.value);
            this.colors.put(tile.value, previous != null ? previous : this.colorSetting.randomColor(tile.value));
         }
      }

      this.canSelectAllDirty = true;
      this.selectedTilesDirty = true;
   }

   private void done() {
      switch (this.mode) {
         case MULTI:
            this.onMulti.accept(new HashSet<>(this.selection));
            break;
         case COLOR:
            this.onColor.accept(new HashMap<>(this.colors));
            break;
         case SINGLE:
            if (this.selected != null) {
               this.onSingle.accept(this.selected);
            }
      }

      this.close();
   }

   private void filter() {
      String query = this.textField.getText().strip().toLowerCase(Locale.ROOT);
      if (query.isEmpty()) {
         this.filteredTiles = this.tiles;
      } else {
         ArrayList<ItemTile<T>> matches = new ArrayList<>();

         for (ItemTile<T> tile : this.tiles) {
            if (tile.getDisplayName().toLowerCase(Locale.ROOT).contains(query)) {
               matches.add(tile);
            }
         }

         this.filteredTiles = matches;
      }

      this.scrollTarget = 0.0;
      this.scroll = 0.0;
      this.canSelectAllDirty = true;
      this.selectedTilesDirty = true;
   }

   private void scrollBy(double delta) {
      this.scrollTarget = PopupScreen.clamp(this.scrollTarget + delta, 0.0, this.maxScroll);
      this.lastScrollTime = System.currentTimeMillis();
   }

   private void dragThumb(double mouseY) {
      double track = Math.max(1.0, this.listBounds.height() - this.thumbHeight());
      this.scroll = this.scrollTarget = PopupScreen.clamp((mouseY - this.thumbGrabOffset - this.listBounds.y()) / track * this.maxScroll, 0.0, this.maxScroll);
      this.lastScrollTime = System.currentTimeMillis();
   }

   private ItemTile<T> tileFor(HitWidget widget) {
      String id = widget.id();
      return !id.startsWith("tile:") && !id.startsWith("swatch:") ? null : this.tiles.get(Integer.parseInt(id.substring(id.indexOf(58) + 1)));
   }

   @Override
   public boolean onClick(HitWidget widget, int button, boolean doubleClick, double mouseX, double mouseY) {
      if (button == 0 && this.isOverScrollbar(mouseX, mouseY)) {
         double thumbHeight = this.thumbHeight();
         double thumbY = this.listBounds.y() + this.scroll / this.maxScroll * (this.listBounds.height() - thumbHeight);
         this.thumbGrabOffset = mouseY >= thumbY && mouseY < thumbY + thumbHeight ? mouseY - thumbY : thumbHeight / 2.0;
         this.dragThumb(mouseY);
         return true;
      } else {
         ItemTile<T> tile = widget == null ? null : this.tileFor(widget);
         if (tile == null) {
            return false;
         } else if (button == 1 && this.mode == ColorMode.COLOR) {
            this.pickColor(tile);
            return true;
         } else {
            return false;
         }
      }
   }

   @Override
   public boolean mouseDragged(Click click, double offsetX, double offsetY) {
      if (this.thumbGrabOffset < 0.0) {
         return super.mouseDragged(click, offsetX, offsetY);
      }

      this.dragThumb(click.y() * SkiddyClient.minecraftClient.getWindow().getScaleFactor() / this.scale);
      return true;
   }

   @Override
   public boolean mouseReleased(Click click) {
      if (this.thumbGrabOffset < 0.0) {
         return super.mouseReleased(click);
      }

      this.thumbGrabOffset = -1.0;
      double rowHeight = 102.0;
      this.scrollTarget = PopupScreen.clamp(Math.round(this.scroll / rowHeight) * rowHeight, 0.0, this.maxScroll);
      return true;
   }

   @Override
   public boolean onScroll(double mouseX, double mouseY, double amount) {
      if (this.listBounds == null) {
         return false;
      }

      if (!this.listBounds.contains(mouseX, mouseY)) {
         return false;
      }

      this.scrollBy(-amount * 102.0);
      return true;
   }

   @Override
   public void onFocusMoved(HitWidget widget) {
      if (this.listBounds != null) {
         if (widget.id().startsWith("tile:")) {
            Rect rect = widget.bounds();
            if (rect.y() < this.listBounds.y()) {
               this.scrollBy(rect.y() - this.listBounds.y() - 6.0);
            } else {
               if (rect.bottom() > this.listBounds.bottom()) {
                  this.scrollBy(rect.bottom() - this.listBounds.bottom() + 6.0);
               }
            }
         }
      }
   }

   @Override
   public boolean onEscape() {
      if (!this.textField.isFocused()) {
         return false;
      }

      this.focus(null);
      return true;
   }

   @Override
   public boolean onKey(KeyInput keyInput, int keyCode, boolean ctrl) {
      if (ctrl && keyCode == 70) {
         this.focus("search");
         this.textField.moveCursorToEnd();
         return true;
      }

      if (this.textField.isFocused()) {
         return false;
      }

      if (ctrl && keyCode == 65 && this.mode != ColorMode.SINGLE) {
         this.selectAll();
         return true;
      }

      if (keyCode != 257 && keyCode != 335 || this.keyboardFocus && this.focusedId != null) {
         double rowHeight = 102.0;
         double page = this.listBounds == null ? 0.0 : Math.max(1, (int)(this.listBounds.height() / rowHeight) - 1) * rowHeight;
         switch (keyCode) {
            case 266:
               this.scrollBy(-page);
               break;
            case 267:
               this.scrollBy(page);
               break;
            case 268:
               this.scrollBy(-this.contentHeight);
               break;
            case 269:
               this.scrollBy(this.contentHeight);
               break;
            default:
               return false;
         }

         return true;
      } else {
         this.done();
         return true;
      }
   }

   private void setColor(T value, Color color) {
      this.colors.put(value, color);
      this.removedColors.remove(value);
      this.canSelectAllDirty = true;
   }

   private void onTileColor(ItemTile<T> tile) {
      this.pickColor(tile);
   }

   private void onTileClick(ItemTile<T> tile) {
      this.toggle(tile);
   }

   private void showSelected() {
      this.setTab(1);
   }

   private void showAll() {
      this.setTab(0);
   }
}
