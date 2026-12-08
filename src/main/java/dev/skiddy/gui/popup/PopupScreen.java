package dev.skiddy.gui.popup;

import dev.skiddy.SkiddyClient;
import dev.skiddy.animation.Animations;
import dev.skiddy.gui.CustomGuiRenderer;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.Rect;
import dev.skiddy.gui.widget.ContextMenuItem;
import dev.skiddy.gui.widget.HitWidget;
import dev.skiddy.gui.widget.TextField;
import dev.skiddy.module.SkiddyScreen;
import dev.skiddy.render.BlurRenderer;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.render.text.TextRenderer;
import dev.skiddy.render.text.VanillaTextRenderer;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.MacWindowUtil;
import net.minecraft.text.Text;

public abstract class PopupScreen extends Screen implements CustomGuiRenderer, SkiddyScreen {
   public static final Color LABEL = new Color(255, 255, 255);
   public static final Color SECONDARY_LABEL = new Color(235, 235, 245, 153);
   public static final Color TERTIARY_LABEL = new Color(235, 235, 245, 77);
   public static final Color SELECTED_SECONDARY_LABEL = new Color(255, 255, 255, 196);
   public static final Color SEPARATOR = new Color(255, 255, 255, 24);
   public static final Color FILL = new Color(118, 118, 128, 61);
   public static final Color FILL_HOVERED = new Color(118, 118, 128, 96);
   public static final Color CARD = new Color(255, 255, 255, 16);
   public static final Color HIGHLIGHT = new Color(255, 255, 255, 28);
   public static final Color ROW_HOVER = new Color(255, 255, 255, 14);
   public static final Color SELECTED_FILL = new Color(255, 255, 255, 46);
   public static final Color SEGMENT_THUMB = new Color(99, 99, 104);
   public static final Color ACCENT = new Color(10, 132, 255);
   public static final Color LINK_HOVERED = new Color(64, 156, 255);
   public static final Color LINK = new Color(64, 156, 255);
   public static final Color GREEN = new Color(48, 209, 88);
   public static final Color GREEN_TINT = new Color(48, 209, 88, 40);
   public static final Color RED = new Color(255, 69, 58);
   public static final Color RED_HOVERED = new Color(255, 105, 97);
   public static final Color RED_TINT = new Color(255, 69, 58, 40);
   public static final Color ORANGE = new Color(255, 159, 10);
   public static final Color ORANGE_TINT = new Color(255, 159, 10, 40);
   public static final Color INDIGO = new Color(94, 92, 230);
   public static final Color PURPLE = new Color(191, 90, 242);
   public static final Color PINK = new Color(255, 55, 95);
   public static final Color TEAL = new Color(48, 176, 199);
   public static final Color GRAY = new Color(142, 142, 147);
   public static final Color[] AVATAR_COLORS = new Color[]{ACCENT, INDIGO, PURPLE, PINK, RED, ORANGE, GREEN, TEAL};
   public static final Color SIDE_PANEL = new Color(0, 0, 0, 38);
   private static final Color WINDOW_TRANSLUCENT = new Color(26, 26, 29, 200);
   private static final Color WINDOW = new Color(26, 26, 29, 248);
   private static final Color POPOVER_TRANSLUCENT = new Color(46, 46, 50, 226);
   private static final Color POPOVER = new Color(46, 46, 50, 252);
   private static final Color MESSAGE_BOX = new Color(0, 0, 0, 64);
   private static final Color MESSAGE_BOX_OUTLINE = new Color(255, 255, 255, 28);
   private static final Color CODE_SLOT = new Color(255, 255, 255, 20);
   private static final Color CLEAR_ICON = new Color(30, 30, 32);
   private static final Color SWITCH_OFF = new Color(120, 120, 128, 82);
   private static final Color SWITCH_KNOB = new Color(255, 255, 255);
   private static final Color SWITCH_KNOB_SHADOW = new Color(0, 0, 0, 46);
   private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH);
   private static final DateTimeFormatter WEEKDAY_FORMAT = DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH);
   private static final DateTimeFormatter MONTH_DAY_FORMAT = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);
   private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);
   private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("MMMM d, yyyy 'at' HH:mm", Locale.ENGLISH);
   public final List<HitWidget> hitWidgets = new ArrayList<>();
   private final Map<String, TextField> textFields = new HashMap<>();
   private final Map<String, String> truncateCache = new HashMap<>();
   private final Map<String, List<String>> wrapCache = new HashMap<>();
   private final Map<String, double[]> switchStates = new HashMap<>();
   private final Color dimColor = new Color();
   private final Color alertDimColor = new Color();
   private final Color scratchColor = new Color();
   private final Color switchColor = new Color();
   private final TextField alertField = new TextField("", 64);
   public double scale = 1.0;
   public double screenWidth;
   public double screenHeight;
   public double mouseX;
   public double mouseY;
   public double openProgress;
   public Rect popupBounds;
   public String focusedId;
   public boolean keyboardFocus;
   public boolean requestPending;
   public String requestLabel = "";
   private long requestDeadline;
   private long fontGeneration = -1L;
   private long toastUntil;
   private double alertOffsetX;
   private double alertOffsetY;
   private double layoutScale;
   private double alertProgress;
   private double menuProgress;
   private double toastProgress;
   private double menuX;
   private double menuY;
   private AlertDialog alert;
   private AlertDialog fadingAlert;
   private Rect alertBounds;
   private String alertError = "";
   private String toastText = "";
   private String toastActionLabel;
   private Runnable toastAction;
   private boolean menuOpen;
   private boolean menuAlignRight;
   private boolean toastError;
   private List<ContextMenuItem> menuItems = List.of();

   public PopupScreen(String titleText) {
      super(Text.literal(titleText));
      this.registerTextField("alert-field", this.alertField);
      this.alertField.setListener(() -> this.clearAlertText());
      this.focus(null);
   }

   public abstract double getPopupWidth();

   public abstract double getPopupHeight();

   public abstract void renderContent(GuiRenderer var1);

   @Override
   public void tick() {
   }

   public boolean onEscape() {
      return false;
   }

   public boolean onKey(KeyInput keyInput, int keyCode, boolean control) {
      return false;
   }

   public boolean onChar(CharInput charInput) {
      return false;
   }

   public boolean onScroll(double mouseX, double mouseY, double amount) {
      return false;
   }

   public boolean onClick(HitWidget hit, int button, boolean doubleClick, double mouseX, double mouseY) {
      return false;
   }

   public TextField getTypingTarget() {
      return null;
   }

   public void onRequestTimeout() {
      if (this.alert != null) {
         this.setAlertError("The request timed out. Try again.");
      } else {
         this.showToast("The request timed out. Try again.", true);
      }
   }

   @Override
   public void setInitialFocus() {
      if (this.client != null) {
         super.setInitialFocus();
      }
   }

   @Override
   public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
   }

   @Override
   public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
   }

   @Override
   public boolean shouldPause() {
      return false;
   }

   @Override
   public void removed() {
      this.focus(null);
      super.removed();
   }

   @Override
   public final void renderGui(DrawContext context, int mouseX, int mouseY, float delta) {
      this.updateLayout();
      double scale = SkiddyClient.minecraftClient.getWindow().getScaleFactor() / this.scale;
      this.mouseX = mouseX * scale;
      this.mouseY = mouseY * scale;
      this.updateAnimations();
      this.tick();
      if (this.alert != null && this.alert.codeInput) {
         this.normalizeCode();
      }

      this.hitWidgets.clear();
      BlurRenderer.blur();
      TextRenderer textRenderer = TextRenderer.get();
      GuiRenderer renderer = GuiRenderer.INSTANCE;
      renderer.begin(context, this.scale, textRenderer);

      try {
         int dimAlpha = (int)Math.round(96.0 * this.openProgress);
         this.dimColor.set(0, 0, 0, dimAlpha);
         renderer.fillRect(0.0, 0.0, this.screenWidth, this.screenHeight, this.dimColor);
         renderer.pushAlphaStack(this.openProgress);

         try {
            double x = this.popupBounds.x();
            double y = this.popupBounds.y();
            double right = this.popupBounds.right();
            double bottom = this.popupBounds.bottom();
            Color panelColor = BlurRenderer.isEnabled() ? WINDOW_TRANSLUCENT : WINDOW;
            renderer.drawGlass(x, y, right, bottom, 24.0, panelColor, true);
            this.renderContent(renderer);
         } finally {
            renderer.popAlphaStack();
         }
      } finally {
         renderer.end();
      }
   }

   @Override
   public final boolean hasOverlay() {
      return this.alertProgress > 0.01 || this.menuProgress > 0.01 || this.toastProgress > 0.01;
   }

   @Override
   public final void renderOverlay(DrawContext context, int mouseX, int mouseY) {
      TextRenderer textRenderer = TextRenderer.get();
      GuiRenderer renderer = GuiRenderer.INSTANCE;
      if (this.alertProgress > 0.01 || this.menuProgress > 0.01) {
         renderer.begin(context, this.scale, textRenderer);

         try {
            if (this.alertProgress > 0.01) {
               int dimAlpha = (int)Math.round(90.0 * this.alertProgress);
               this.alertDimColor.set(0, 0, 0, dimAlpha);
               renderer.fillRect(0.0, 0.0, this.screenWidth, this.screenHeight, this.alertDimColor);
            }

            if (this.menuProgress > 0.01 && !this.menuItems.isEmpty()) {
               this.renderMenu(renderer);
            }
         } finally {
            renderer.end();
         }
      }

      if (this.alertProgress > 0.01 && this.fadingAlert != null) {
         double alertScale = this.alert == null ? 1.0 : 1.12 - 0.12 * this.alertProgress;
         renderer.begin(context, this.scale * alertScale, textRenderer);

         try {
            this.renderAlert(renderer, alertScale);
         } finally {
            renderer.end();
            this.alertOffsetY = 0.0;
            this.alertOffsetX = 0.0;
         }
      }

      if (this.toastProgress > 0.01) {
         renderer.begin(context, this.scale, textRenderer);

         try {
            this.renderToast(renderer);
         } finally {
            renderer.end();
         }
      }
   }

   private void updateLayout() {
      int framebufferWidth = SkiddyClient.minecraftClient.getWindow().getFramebufferWidth();
      int framebufferHeight = SkiddyClient.minecraftClient.getWindow().getFramebufferHeight();
      this.scale = Math.max(0.72, Math.min(3.0, framebufferHeight / 1080.0));
      this.scale = Math.max(0.3, Math.min(this.scale, Math.min(framebufferWidth / 440.0, framebufferHeight / 440.0)));
      this.screenWidth = framebufferWidth / this.scale;
      this.screenHeight = framebufferHeight / this.scale;
      double popupWidth = Math.min(this.getPopupWidth(), this.screenWidth - 48.0);
      double popupHeight = Math.min(this.getPopupHeight(), this.screenHeight - 48.0);
      this.popupBounds = new Rect(
         (this.screenWidth - popupWidth) / 2.0, (this.screenHeight - popupHeight) / 2.0 + (1.0 - this.openProgress) * 24.0, popupWidth, popupHeight
      );
      long fontGeneration = FontManager.getGeneration();
      if (this.scale != this.layoutScale || fontGeneration != this.fontGeneration) {
         this.truncateCache.clear();
         this.wrapCache.clear();
         this.layoutScale = this.scale;
         this.fontGeneration = fontGeneration;
      }
   }

   private void updateAnimations() {
      long now = System.currentTimeMillis();
      this.openProgress = Animations.approach(this.openProgress, 1.0, 0.24);
      this.alertProgress = Animations.approach(this.alertProgress, this.alert != null ? 1.0 : 0.0, this.alert != null ? 0.22 : 0.12);
      if (this.alert == null && this.alertProgress < 0.02) {
         this.alertProgress = 0.0;
         this.fadingAlert = null;
      }

      this.menuProgress = Animations.approach(this.menuProgress, this.menuOpen ? 1.0 : 0.0, 0.12);
      if (!this.menuOpen && this.menuProgress < 0.02) {
         this.menuProgress = 0.0;
      }

      this.toastProgress = Animations.approach(this.toastProgress, now < this.toastUntil ? 1.0 : 0.0, 0.2);
      if (this.requestPending && now > this.requestDeadline) {
         this.endRequest();
         this.onRequestTimeout();
      }
   }

   public void registerTextField(String id, TextField field) {
      this.textFields.put(id, field);
      field.setFocused(false);
   }

   public void focus(String id) {
      this.focusedId = id;

      for (Entry<String, TextField> entry : this.textFields.entrySet()) {
         entry.getValue().setFocused(entry.getKey().equals(id));
      }
   }

   public TextField getFocusedField() {
      for (TextField textField : this.textFields.values()) {
         if (textField.isFocused()) {
            return textField;
         }
      }

      return null;
   }

   private String fieldId(TextField textField) {
      for (Entry<String, TextField> entry : this.textFields.entrySet()) {
         if (entry.getValue() == textField) {
            return entry.getKey();
         }
      }

      return null;
   }

   public void addHitWidget(GuiRenderer renderer, String id, Rect bounds, double radius, Runnable action, TextField textField, Rect clip, int layer) {
      this.hitWidgets.add(new HitWidget(id, bounds, radius, action, textField, clip, layer));
      if (this.keyboardFocus) {
         if (id.equals(this.focusedId) && layer == this.activeLayer()) {
            double x = bounds.x() + this.alertOffsetX;
            double y = bounds.y() + this.alertOffsetY;
            double ringRadius = radius + 3.0;
            renderer.drawRoundedOutline(
               ACCENT, x - 3.0, y - 3.0, x + bounds.width() + 3.0, y + bounds.height() + 3.0, ringRadius, ringRadius, ringRadius, ringRadius, 2.0
            );
         }
      }
   }

   public boolean isHovered(Rect bounds, Rect clip, int layer) {
      if (layer != this.activeLayer()) {
         return false;
      } else {
         return !bounds.contains(this.mouseX, this.mouseY) ? false : clip == null || clip.contains(this.mouseX, this.mouseY);
      }
   }

   public int activeLayer() {
      return this.alert != null ? 2 : (this.menuOpen ? 1 : 0);
   }

   public HitWidget widgetAt(double mouseX, double mouseY, int layer) {
      for (int index = this.hitWidgets.size() - 1; index >= 0; index--) {
         HitWidget widget = this.hitWidgets.get(index);
         if (widget.layer() == layer && widget.bounds().contains(mouseX, mouseY) && (widget.clip() == null || widget.clip().contains(mouseX, mouseY))) {
            return widget;
         }
      }

      return null;
   }

   private void activateWidget(HitWidget widget, double mouseX) {
      if (widget.getTextField() == null) {
         this.focus(null);
         if (widget.action() != null) {
            widget.action().run();
         }
      } else {
         this.focus(widget.id());
         if (this.alert != null && this.alert.codeInput) {
            widget.getTextField().moveCursorToEnd();
         } else {
            TextRenderer textRenderer = TextRenderer.get();
            double centerY = widget.bounds().y() + widget.bounds().height() / 2.0;
            widget.getTextField().mouseClicked(mouseX, centerY, textRenderer);
            widget.getTextField().setFocused(true);
         }
      }
   }

   private void moveFocus(boolean backwards) {
      int layer = this.activeLayer();
      ArrayList<HitWidget> focusable = new ArrayList<>();

      for (HitWidget widget : this.hitWidgets) {
         if (widget.layer() == layer && !widget.id().startsWith("row:")) {
            focusable.add(widget);
         }
      }

      if (!focusable.isEmpty()) {
         int current = -1;

         for (int i = 0; i < focusable.size(); i++) {
            if (focusable.get(i).id().equals(this.focusedId)) {
               current = i;
            }
         }

         int next = current < 0 ? (backwards ? focusable.size() - 1 : 0) : Math.floorMod(current + (backwards ? -1 : 1), focusable.size());
         HitWidget target = focusable.get(next);
         this.focus(target.id());
         if (target.getTextField() != null) {
            target.getTextField().moveCursorToEnd();
         }

         this.onFocusMoved(target);
      }
   }

   public void onFocusMoved(HitWidget widget) {
   }

   public boolean activateFocused() {
      int layer = this.activeLayer();

      for (HitWidget widget : this.hitWidgets) {
         if (widget.layer() == layer && widget.id().equals(this.focusedId) && widget.getTextField() == null && widget.action() != null) {
            widget.action().run();
            return true;
         }
      }

      return false;
   }

   @Override
   public final boolean mouseClicked(Click click, boolean doubled) {
      double scale = SkiddyClient.minecraftClient.getWindow().getScaleFactor() / this.scale;
      double mouseX = click.x() * scale;
      double mouseY = click.y() * scale;
      int button = click.button();
      this.keyboardFocus = false;
      HitWidget toastWidget = this.widgetAt(mouseX, mouseY, 3);
      if (toastWidget != null && button == 0 && toastWidget.action() != null) {
         toastWidget.action().run();
         return true;
      }

      int layer = this.activeLayer();
      if (layer != 1) {
         if (layer == 2) {
            if (!this.requestPending && button == 0) {
               HitWidget alertWidget = this.widgetAt(mouseX, mouseY, 2);
               if (alertWidget != null) {
                  this.activateWidget(alertWidget, mouseX);
               }

               return true;
            } else {
               return true;
            }
         } else {
            HitWidget widget = this.widgetAt(mouseX, mouseY, 0);
            if (this.onClick(widget, button, doubled, mouseX, mouseY)) {
               return true;
            }

            if (widget == null) {
               this.focus(null);
               return super.mouseClicked(click, doubled);
            }

            if (button == 0) {
               this.activateWidget(widget, mouseX);
            }

            return true;
         }
      } else {
         HitWidget menuWidget = this.widgetAt(mouseX, mouseY, 1);
         if (menuWidget != null && button == 0) {
            menuWidget.action().run();
         } else {
            this.closeMenu();
         }

         return true;
      }
   }

   @Override
   public final boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      if (this.alert != null) {
         return true;
      } else if (this.menuOpen) {
         this.closeMenu();
         return true;
      } else {
         double scale = SkiddyClient.minecraftClient.getWindow().getScaleFactor() / this.scale;
         return this.onScroll(mouseX * scale, mouseY * scale, verticalAmount) ? true : super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
      }
   }

   @Override
   public final boolean keyPressed(KeyInput input) {
      int keyCode = input.key();
      boolean shift = (input.modifiers() & 1) != 0;
      boolean shortcutModifier = (input.modifiers() & (MacWindowUtil.IS_MAC ? 8 : 2)) != 0;
      boolean enter = keyCode == 257 || keyCode == 335;
      boolean space = keyCode == 32;
      if (keyCode == 256) {
         if (this.menuOpen) {
            this.closeMenu();
         } else if (this.alert != null) {
            this.cancelAlert();
         } else if (!this.onEscape()) {
            this.close();
         }

         return true;
      } else {
         if (this.alert != null && this.requestPending) {
            return true;
         }

         if (keyCode == 258) {
            this.keyboardFocus = true;
            this.moveFocus(shift);
            return true;
         }

         if (this.menuOpen) {
            if ((enter || space) && this.focusedId != null) {
               this.activateFocused();
            }

            return true;
         } else if (this.alert != null) {
            boolean fieldFocused = this.alertField.isFocused();
            if (!enter) {
               if (space && !fieldFocused && this.focusedId != null) {
                  this.activateFocused();
                  return true;
               }

               if (fieldFocused) {
                  this.alertField.keyPressed(input);
                  if (this.alert != null && this.alert.codeInput) {
                     this.normalizeCode();
                  }
               }

               return true;
            } else {
               if (fieldFocused || this.focusedId == null || !this.activateFocused()) {
                  this.confirmAlert();
               }

               return true;
            }
         } else {
            if (this.onKey(input, keyCode, shortcutModifier)) {
               return true;
            }

            TextField focusedField = this.getFocusedField();
            if (focusedField != null) {
               if (enter) {
                  this.focus(null);
               } else {
                  focusedField.keyPressed(input);
               }

               return true;
            } else {
               return (enter || space) && this.keyboardFocus && this.focusedId != null && this.activateFocused() ? true : super.keyPressed(input);
            }
         }
      }
   }

   @Override
   public final boolean charTyped(CharInput input) {
      if (this.alert != null) {
         if (!this.requestPending && this.alertField.isFocused()) {
            this.alertField.charTyped(input);
            if (this.alert.codeInput) {
               this.normalizeCode();
            }
         }

         return true;
      } else if (this.menuOpen) {
         return true;
      } else if (this.onChar(input)) {
         return true;
      } else {
         TextField focusedField = this.getFocusedField();
         if (focusedField != null) {
            return focusedField.charTyped(input);
         } else {
            TextField typingTarget = this.getTypingTarget();
            if (typingTarget != null && !input.asString().isBlank()) {
               this.focus(this.fieldId(typingTarget));
               typingTarget.moveCursorToEnd();
               return typingTarget.charTyped(input);
            } else {
               return super.charTyped(input);
            }
         }
      }
   }

   public void showAlert(AlertDialog alert) {
      this.closeMenu();
      this.alert = alert;
      this.fadingAlert = alert;
      this.alertError = "";
      this.alertField.setMaxLength(alert.maxLength);
      this.alertField.setText(alert.initialText);
      this.alertField.setPassword(alert.masked);
      this.alertField.moveCursorToEnd();
      this.keyboardFocus = false;
      String focus = !alert.hasMessageBox && !alert.codeInput ? null : "alert-field";
      this.focus(focus);
   }

   public AlertDialog getAlert() {
      return this.alert;
   }

   public String getAlertInput() {
      return this.alertField.getText();
   }

   public void setAlertError(String alertError) {
      this.alertError = alertError;
      if (this.alert != null && (this.alert.hasMessageBox || this.alert.codeInput)) {
         this.focus("alert-field");
      }
   }

   public void closeAlert() {
      this.alert = null;
      this.alertError = "";
      this.focus(null);
   }

   private void cancelAlert() {
      if (!this.requestPending && this.alert != null) {
         Runnable onCancel = this.alert.onCancel;
         this.closeAlert();
         if (onCancel != null) {
            onCancel.run();
         }
      }
   }

   private void confirmAlert() {
      if (!this.requestPending && this.alert != null) {
         if (this.alert.onConfirm == null) {
            this.closeAlert();
         } else {
            this.alert.onConfirm.run();
         }
      }
   }

   public void openMenu(List<ContextMenuItem> items, double menuX, double menuY, boolean menuAlignRight) {
      if (!this.requestPending && !items.isEmpty()) {
         this.menuItems = List.copyOf(items);
         this.menuX = menuX;
         this.menuY = menuY;
         this.menuAlignRight = menuAlignRight;
         this.menuOpen = true;
         this.focus(null);
      }
   }

   public void closeMenu() {
      this.menuOpen = false;
   }

   public void showToast(String toastText, boolean toastError) {
      this.toastText = toastText;
      this.toastError = toastError;
      this.toastActionLabel = null;
      this.toastAction = null;
      this.toastUntil = System.currentTimeMillis() + 2600L;
   }

   public void showToast(String text, String actionLabel, Runnable action) {
      this.toastText = text;
      this.toastError = false;
      this.toastActionLabel = actionLabel;
      this.toastAction = action;
      this.toastUntil = System.currentTimeMillis() + 6000L;
   }

   public void hideToast() {
      this.toastUntil = 0L;
   }

   public boolean beginRequest(String requestLabel) {
      if (this.requestPending) {
         return false;
      }

      this.requestPending = true;
      this.requestLabel = requestLabel;
      this.requestDeadline = System.currentTimeMillis() + 15000L;
      this.alertError = "";
      return true;
   }

   public void endRequest() {
      this.requestPending = false;
      this.requestLabel = "";
   }

   private void normalizeCode() {
      String text = this.alertField.getText();
      StringBuilder code = new StringBuilder(5);

      for (int i = 0; i < text.length() && code.length() < 5; i++) {
         char ch = text.charAt(i);
         if (ch < 128 && Character.isLetterOrDigit(ch)) {
            code.append(Character.toUpperCase(ch));
         }
      }

      if (!code.toString().equals(text)) {
         this.alertField.setText(code.toString());
         this.alertField.moveCursorToEnd();
      }
   }

   private void renderMenu(GuiRenderer renderer) {
      double menuWidth = 236.0;
      double itemHeight = 38.0;
      double padding = 6.0;
      double menuHeight = padding * 2.0;

      for (ContextMenuItem entry : this.menuItems) {
         menuHeight += itemHeight + (entry.separatorBefore() ? 9 : 0);
      }

      double menuX = clamp(this.menuAlignRight ? this.menuX - menuWidth : this.menuX, 12.0, this.screenWidth - menuWidth - 12.0);
      double menuY = clamp(this.menuY, 12.0, this.screenHeight - menuHeight - 12.0) - (1.0 - this.menuProgress) * 6.0;
      renderer.pushAlphaStack(this.menuProgress);

      try {
         Color panelColor = BlurRenderer.isEnabled() ? POPOVER_TRANSLUCENT : POPOVER;
         renderer.drawGlass(menuX, menuY, menuX + menuWidth, menuY + menuHeight, 14.0, panelColor, true);
         double itemY = menuY + padding;

         for (ContextMenuItem item : this.menuItems) {
            if (item.separatorBefore()) {
               renderer.fillBox(menuX, itemY + 4.0, menuX + menuWidth, itemY + 5.0, SEPARATOR);
               itemY += 9.0;
            }

            Rect itemBounds = new Rect(menuX + padding, itemY, menuWidth - padding * 2.0, itemHeight);
            boolean hovered = this.isHovered(itemBounds, null, 1);
            if (hovered) {
               renderer.drawGlassRect(HIGHLIGHT, itemBounds.x(), itemBounds.y(), itemBounds.right(), itemBounds.bottom(), 9.0);
            }

            Color textColor = item.destructive() ? RED : LABEL;
            this.drawText(renderer, item.label(), itemBounds.x() + 10.0, this.textY(renderer, itemBounds.y(), itemBounds.height(), 14.8), 14.8, textColor);
            if (item.icon() != null) {
               renderer.drawIcon(item.icon(), itemBounds.right() - 28.0, itemBounds.y() + (itemHeight - 16.0) / 2.0, 16.0, textColor);
            }

            Runnable action = item.action();
            this.addHitWidget(renderer, "menu:" + item.id(), itemBounds, 9.0, () -> this.runMenuAction(action), null, null, 1);
            itemY += itemHeight;
         }
      } finally {
         renderer.popAlphaStack();
      }
   }

   private void renderAlert(GuiRenderer renderer, double scale) {
      AlertDialog alert = this.fadingAlert;
      double width = alert.width;
      List<String> titleLines = this.wrap(renderer, alert.title, width - 40.0, 16.5);
      List<String> bodyLines = alert.message.isEmpty() ? List.of() : this.wrap(renderer, alert.message, width - 40.0, 12.8);
      double extraHeight = alert.alertField == null ? 0.0 : alert.alertField.getHeight();
      boolean hasField = alert.codeInput || alert.displayCode != null;
      String errorText = this.requestPending ? "" : this.alertError;
      int textHeight = 20 + titleLines.size() * 21;
      if (!bodyLines.isEmpty()) {
         textHeight += 6 + bodyLines.size() * 17;
      }

      double height = textHeight + 18 + 46.0;
      if (extraHeight > 0.0) {
         height += extraHeight + 14.0;
      }

      if (alert.hasMessageBox) {
         height += 48.0;
      }

      if (hasField) {
         height += 66.0;
      }

      if (!errorText.isEmpty()) {
         height += 22.0;
      }

      double centerX = this.screenWidth / 2.0;
      double centerY = this.screenHeight / 2.0;
      Rect bounds = new Rect(centerX - width / 2.0, centerY - height / 2.0, width, height);
      this.alertBounds = bounds;
      this.alertOffsetX = centerX * (1.0 / scale - 1.0);
      this.alertOffsetY = centerY * (1.0 / scale - 1.0);
      renderer.pushAlphaStack(Math.min(1.0, this.alertProgress * 1.3));

      try {
         Color panelColor = BlurRenderer.isEnabled() ? POPOVER_TRANSLUCENT : POPOVER;
         renderer.drawGlass(
            bounds.x() + this.alertOffsetX,
            bounds.y() + this.alertOffsetY,
            bounds.right() + this.alertOffsetX,
            bounds.bottom() + this.alertOffsetY,
            16.0,
            panelColor,
            true
         );
         double y = bounds.y() + 20.0;

         for (String entry : titleLines) {
            this.drawLabel(renderer, entry, new Rect(bounds.x() + this.alertOffsetX, y + this.alertOffsetY, width, 21.0), 16.5, LABEL, true);
            y += 21.0;
         }

         if (!bodyLines.isEmpty()) {
            y += 6.0;

            for (String entry : bodyLines) {
               this.drawLabel(renderer, entry, new Rect(bounds.x() + this.alertOffsetX, y + this.alertOffsetY, width, 17.0), 12.8, LABEL, false);
               y += 17.0;
            }
         }

         if (extraHeight > 0.0) {
            alert.alertField.setWidth(bounds.x() + 16.0 + this.alertOffsetX);
            y += extraHeight + 14.0;
         }

         if (alert.hasMessageBox) {
            this.renderMessageBox(renderer, new Rect(bounds.x() + 16.0, y + 14.0, width - 32.0, 34.0), alert.messageBoxText);
            y += 48.0;
         }

         if (hasField) {
            Rect fieldBounds = new Rect(bounds.x() + 16.0, y + 16.0, width - 32.0, 50.0);
            String fieldText = alert.codeInput ? this.alertField.getText() : alert.displayCode;
            this.renderCodeSlots(renderer, fieldBounds, fieldText, alert.codeInput);
            y += 66.0;
         }

         if (!errorText.isEmpty()) {
            this.drawLabel(renderer, errorText, new Rect(bounds.x() + this.alertOffsetX, y + 8.0 + this.alertOffsetY, width, 14.0), 11.8, RED, false);
            y += 22.0;
         }

         this.renderAlertButtons(renderer, bounds, y + 18.0, alert);
      } finally {
         renderer.popAlphaStack();
      }
   }

   private void renderMessageBox(GuiRenderer renderer, Rect bounds, String message) {
      double x = bounds.x() + this.alertOffsetX;
      double y = bounds.y() + this.alertOffsetY;
      renderer.drawGlassRect(MESSAGE_BOX, x, y, x + bounds.width(), y + bounds.height(), 8.0);
      Color outlineColor = this.alertField.isFocused() ? ACCENT : MESSAGE_BOX_OUTLINE;
      renderer.drawRoundedOutline(outlineColor, x, y, x + bounds.width(), y + bounds.height(), 8.0, 8.0, 8.0, 8.0, 1.0);
      this.alertField.setPlaceholder(message);
      double textWidth = bounds.width() - 20.0;
      double textY = renderer.centerTextY(y, bounds.height());
      this.alertField.renderText(renderer, x + 10.0, textY, textWidth);
      this.addHitWidget(renderer, "alert-field", bounds, 8.0, null, this.alertField, null, 2);
   }

   private void renderCodeSlots(GuiRenderer renderer, Rect bounds, String code, boolean focusable) {
      double gap = 8.0;
      double slotWidth = (bounds.width() - gap * 4.0) / 5.0;
      int length = Math.min(5, code.length());
      boolean caretVisible = System.currentTimeMillis() / 530L % 2L == 0L;

      for (int index = 0; index < 5; index++) {
         double x = bounds.x() + index * (slotWidth + gap) + this.alertOffsetX;
         double y = bounds.y() + this.alertOffsetY;
         renderer.drawGlassRect(CODE_SLOT, x, y, x + slotWidth, y + bounds.height(), 10.0);
         boolean active = focusable && this.alertField.isFocused() && index == length;
         if (active) {
            renderer.drawRoundedOutline(ACCENT, x, y, x + slotWidth, y + bounds.height(), 10.0, 10.0, 10.0, 10.0, 2.0);
         }

         if (index < length) {
            this.drawLabel(renderer, String.valueOf(code.charAt(index)), new Rect(x, y, slotWidth, bounds.height()), 22.0, LABEL, true);
         } else if (active && caretVisible) {
            renderer.fillBox(x + slotWidth / 2.0 - 1.0, y + 14.0, x + slotWidth / 2.0 + 1.0, y + bounds.height() - 14.0, LINK);
         }
      }

      if (focusable) {
         this.addHitWidget(renderer, "alert-field", bounds, 10.0, null, this.alertField, null, 2);
      }
   }

   private void renderAlertButtons(GuiRenderer renderer, Rect bounds, double y, AlertDialog alert) {
      Color confirmColor = alert.destructive ? RED : LINK;
      renderer.fillBox(bounds.x() + this.alertOffsetX, y + this.alertOffsetY, bounds.right() + this.alertOffsetX, y + 1.0 + this.alertOffsetY, SEPARATOR);
      if (alert.cancelLabel == null) {
         this.renderAlertButton(
            renderer,
            "alert-confirm",
            new Rect(bounds.x(), y, bounds.width(), 46.0),
            alert.confirmLabel,
            confirmColor,
            true,
            () -> this.confirmAlert(),
            16.0,
            16.0
         );
      } else {
         double halfWidth = bounds.width() / 2.0;
         renderer.fillBox(
            bounds.x() + halfWidth + this.alertOffsetX,
            y + this.alertOffsetY,
            bounds.x() + halfWidth + 1.0 + this.alertOffsetX,
            y + 46.0 + this.alertOffsetY,
            SEPARATOR
         );
         this.renderAlertButton(
            renderer, "alert-cancel", new Rect(bounds.x(), y, halfWidth, 46.0), alert.cancelLabel, LINK, false, () -> this.cancelAlert(), 16.0, 0.0
         );
         this.renderAlertButton(
            renderer,
            "alert-confirm",
            new Rect(bounds.x() + halfWidth, y, halfWidth, 46.0),
            alert.confirmLabel,
            confirmColor,
            true,
            () -> this.confirmAlert(),
            0.0,
            16.0
         );
      }
   }

   private void renderAlertButton(
      GuiRenderer renderer, String id, Rect bounds, String label, Color color, boolean primary, Runnable action, double leftRadius, double rightRadius
   ) {
      double x = bounds.x() + this.alertOffsetX;
      double y = bounds.y() + this.alertOffsetY;
      if (!this.requestPending && this.isHovered(bounds, null, 2)) {
         renderer.drawGlassRect(ROW_HOVER, x, y, x + bounds.width(), y + bounds.height(), 0.0, 0.0, leftRadius, rightRadius);
      }

      if (this.requestPending && primary && this.alert != null) {
         this.spinner(renderer, x + bounds.width() / 2.0, y + bounds.height() / 2.0, 8.0, SECONDARY_LABEL);
      } else {
         this.drawLabel(renderer, label, new Rect(x, y, bounds.width(), bounds.height()), 15.5, color, primary);
      }

      this.addHitWidget(renderer, id, bounds, 0.0, action, null, null, 2);
   }

   private void renderToast(GuiRenderer renderer) {
      double height = 40.0;
      double actionWidth = this.toastActionLabel == null ? 0.0 : this.boldTextWidth(renderer, this.toastActionLabel, 13.8) + 26.0;
      double width = Math.min(this.popupBounds.width() - 40.0, 62.0 + this.textWidth(renderer, this.toastText, 13.8) + actionWidth);
      double x = this.popupBounds.x() + (this.popupBounds.width() - width) / 2.0;
      double y = this.popupBounds.y() + 14.0 - (1.0 - this.toastProgress) * 16.0;
      renderer.pushAlphaStack(this.toastProgress);

      try {
         Color panelColor = BlurRenderer.isEnabled() ? POPOVER_TRANSLUCENT : POPOVER;
         renderer.drawGlass(x, y, x + width, y + height, height / 2.0, panelColor, true);
         double iconX = x + 14.0;
         Color iconColor = this.toastError ? RED : (this.toastAction != null ? GRAY : GREEN);
         renderer.drawGlassCircle(iconColor, iconX + 10.0, y + height / 2.0, 10.0);
         if (this.toastError) {
            this.drawLabel(renderer, "!", new Rect(iconX, y, 20.0, height), 13.0, LABEL, true);
         } else if (this.toastAction != null) {
            renderer.drawIcon("rotate-ccw", iconX + 4.0, y + height / 2.0 - 6.0, 12.0, LABEL);
         } else {
            renderer.drawIcon("check", iconX + 4.0, y + height / 2.0 - 6.0, 12.0, LABEL);
         }

         this.drawText(
            renderer,
            this.truncate(renderer, this.toastText, width - 62.0 - actionWidth, 13.8),
            iconX + 30.0,
            this.textY(renderer, y, height, 13.8),
            13.8,
            LABEL
         );
         if (this.toastAction != null && this.toastProgress > 0.5) {
            Rect actionBounds = new Rect(x + width - actionWidth - 6.0, y + 6.0, actionWidth, height - 12.0);
            if (actionBounds.contains(this.mouseX, this.mouseY)) {
               renderer.drawGlassRect(HIGHLIGHT, actionBounds.x(), actionBounds.y(), actionBounds.right(), actionBounds.bottom(), actionBounds.height() / 2.0);
            }

            this.drawLabel(renderer, this.toastActionLabel, actionBounds, 13.8, LINK, true);
            Runnable action = this.toastAction;
            this.addHitWidget(renderer, "toast-action", actionBounds, actionBounds.height() / 2.0, () -> this.runToastAction(action), null, null, 3);
         }
      } finally {
         renderer.popAlphaStack();
      }
   }

   public void renderSidePanel(GuiRenderer renderer, Rect bounds, boolean left) {
      if (left) {
         renderer.drawGlassRect(SIDE_PANEL, bounds.x(), bounds.y(), bounds.right(), bounds.bottom(), 0.0, 24.0, 0.0, 24.0);
      } else {
         renderer.drawGlassRect(SIDE_PANEL, bounds.x(), bounds.y(), bounds.right(), bounds.bottom(), 24.0, 0.0, 24.0, 0.0);
      }

      double dividerX = left ? bounds.x() : bounds.right() - 1.0;
      renderer.fillBox(dividerX, bounds.y(), dividerX + 1.0, bounds.bottom(), SEPARATOR);
   }

   public void drawHeading(GuiRenderer renderer, String text, double x, double y) {
      this.drawBoldText(renderer, text, x, this.textY(renderer, y, 40.0, 29.0), 29.0, LABEL);
   }

   public void iconButton(GuiRenderer renderer, String id, String icon, Rect bounds, double iconSize, Runnable action) {
      Color circleColor = this.isHovered(bounds, null, 0) ? FILL_HOVERED : FILL;
      renderer.drawGlassCircle(circleColor, bounds.x() + bounds.width() / 2.0, bounds.y() + bounds.height() / 2.0, bounds.width() / 2.0);
      renderer.drawIcon(icon, bounds.x() + (bounds.width() - iconSize) / 2.0, bounds.y() + (bounds.height() - iconSize) / 2.0, iconSize, LINK);
      this.addHitWidget(renderer, id, bounds, bounds.width() / 2.0, action, null, null, 0);
   }

   public void closeButton(GuiRenderer renderer, Rect bounds) {
      double centerX = bounds.x() + bounds.width() / 2.0;
      double centerY = bounds.y() + bounds.height() / 2.0;
      Color circleColor = this.isHovered(bounds, null, 0) ? FILL_HOVERED : FILL;
      renderer.drawGlassCircle(circleColor, centerX, centerY, bounds.width() / 2.0);
      renderer.drawIcon("x", centerX - 6.5, centerY - 6.5, 13.0, SECONDARY_LABEL);
      this.addHitWidget(renderer, "close", bounds, bounds.width() / 2.0, this::close, null, null, 0);
   }

   public void backButton(GuiRenderer renderer, Rect bounds, String label, Runnable action) {
      Color color = this.isHovered(bounds, null, 0) ? LINK_HOVERED : LINK;
      renderer.drawIcon("chevron-left", bounds.x(), bounds.y() + (bounds.height() - 20.0) / 2.0, 20.0, color);
      this.drawText(renderer, label, bounds.x() + 20.0, this.textY(renderer, bounds.y(), bounds.height(), 14.8), 14.8, color);
      this.addHitWidget(renderer, "back", bounds, 8.0, action, null, null, 0);
   }

   public double textButton(
      GuiRenderer renderer,
      String id,
      String label,
      double x,
      double y,
      double height,
      double fontSize,
      boolean bold,
      boolean alignRight,
      Color color,
      Runnable action
   ) {
      double width = (bold ? this.boldTextWidth(renderer, label, fontSize) : this.textWidth(renderer, label, fontSize)) + 12.0;
      Rect bounds = new Rect(alignRight ? x - width : x, y, width, height);
      Color textColor;
      if (!this.isHovered(bounds, null, 0)) {
         textColor = color;
      } else if (color == LINK) {
         textColor = LINK_HOVERED;
      } else {
         textColor = color == RED ? RED_HOVERED : color;
      }

      if (bold) {
         this.drawBoldText(renderer, label, bounds.x() + 6.0, this.textY(renderer, bounds.y(), bounds.height(), fontSize), fontSize, textColor);
      } else {
         this.drawText(renderer, label, bounds.x() + 6.0, this.textY(renderer, bounds.y(), bounds.height(), fontSize), fontSize, textColor);
      }

      this.addHitWidget(renderer, id, bounds, 8.0, action, null, null, 0);
      return width;
   }

   public void searchField(GuiRenderer renderer, String id, TextField field, Rect bounds, String placeholder) {
      boolean focused = field.isFocused();
      Color background = !focused && this.isHovered(bounds, null, 0) ? FILL_HOVERED : FILL;
      renderer.drawGlassRect(background, bounds.x(), bounds.y(), bounds.right(), bounds.bottom(), 10.0);
      renderer.drawIcon("magnifying-glass", bounds.x() + 11.0, bounds.y() + (bounds.height() - 14.0) / 2.0, 14.0, SECONDARY_LABEL);
      boolean hasText = !field.getText().isEmpty();
      field.setPlaceholder(placeholder);
      double textWidth = bounds.width() - 33.0 - (hasText ? 34 : 10);
      double textY = renderer.centerTextY(bounds.y(), bounds.height());
      field.renderText(renderer, bounds.x() + 33.0, textY, textWidth);
      this.addHitWidget(renderer, id, bounds, 10.0, null, field, null, 0);
      if (hasText) {
         this.clearButton(renderer, id, field, new Rect(bounds.right() - 28.0, bounds.y() + (bounds.height() - 20.0) / 2.0, 20.0, 20.0), null);
      }
   }

   public void clearButton(GuiRenderer renderer, String id, TextField field, Rect bounds, Rect clip) {
      renderer.drawGlassCircle(TERTIARY_LABEL, bounds.x() + 10.0, bounds.y() + 10.0, 8.0);
      renderer.drawIcon("x", bounds.x() + 6.0, bounds.y() + 6.0, 8.0, CLEAR_ICON);
      this.addHitWidget(renderer, id + "-clear", bounds, 10.0, () -> this.clearField(field, id), null, clip, 0);
   }

   public void textFieldRow(GuiRenderer renderer, String id, TextField field, Rect bounds, double radius, String placeholder, Rect clip) {
      boolean showClear = field.isFocused() && !field.getText().isEmpty();
      field.setPlaceholder(placeholder);
      double textWidth = bounds.width() - 32.0 - (showClear ? 26 : 0);
      double textY = renderer.centerTextY(bounds.y(), bounds.height());
      field.renderText(renderer, bounds.x() + 16.0, textY, textWidth);
      this.addHitWidget(renderer, id, bounds, radius, null, field, clip, 0);
      if (showClear) {
         this.clearButton(renderer, id, field, new Rect(bounds.right() - 36.0, bounds.y() + (bounds.height() - 20.0) / 2.0, 20.0, 20.0), clip);
      }
   }

   public void segmentedControl(
      GuiRenderer renderer, String id, Rect bounds, String[] labels, int selected, double thumbPosition, Runnable[] actions, double fontSize
   ) {
      renderer.drawGlassRect(FILL, bounds.x(), bounds.y(), bounds.right(), bounds.bottom(), Math.min(9.0, bounds.height() / 3.5));
      double segmentWidth = bounds.width() / labels.length;
      double thumbX = bounds.x() + 2.0 + thumbPosition * segmentWidth;
      renderer.drawGlassRect(SEGMENT_THUMB, thumbX, bounds.y() + 2.0, thumbX + segmentWidth - 4.0, bounds.bottom() - 2.0, Math.min(7.0, bounds.height() / 4.5));

      for (int i = 0; i < labels.length; i++) {
         Rect segment = new Rect(bounds.x() + i * segmentWidth, bounds.y(), segmentWidth, bounds.height());
         this.drawLabel(renderer, labels[i], segment, fontSize, LABEL, i == selected);
         this.addHitWidget(renderer, id + ":" + i, segment, 7.0, actions[i], null, null, 0);
      }
   }

   public void accentButton(GuiRenderer renderer, String id, Rect bounds, String label, Runnable action, Rect clip) {
      Color background = this.isHovered(bounds, clip, 0) ? LINK_HOVERED : ACCENT;
      renderer.drawGlassRect(background, bounds.x(), bounds.y(), bounds.right(), bounds.bottom(), bounds.height() / 2.0);
      this.drawLabel(renderer, label, bounds, 14.8, LABEL, true);
      this.addHitWidget(renderer, id, bounds, bounds.height() / 2.0, action, null, clip, 0);
   }

   public void pillButton(GuiRenderer renderer, String id, Rect bounds, String label, boolean selected, Runnable action, Rect clip) {
      boolean hovered = this.isHovered(bounds, clip, 0);
      renderer.drawGlassRect(
         selected ? SELECTED_FILL : (hovered ? FILL_HOVERED : FILL), bounds.x(), bounds.y(), bounds.right(), bounds.bottom(), bounds.height() / 2.0
      );
      this.drawLabel(renderer, label, bounds, 12.8, selected ? LABEL : (hovered ? LINK_HOVERED : LINK), true);
      this.addHitWidget(renderer, id, bounds, bounds.height() / 2.0, action, null, clip, 0);
   }

   public void card(GuiRenderer renderer, Rect bounds) {
      renderer.drawGlassRect(CARD, bounds.x(), bounds.y(), bounds.right(), bounds.bottom(), 12.0);
   }

   public void rowHover(GuiRenderer renderer, Rect bounds, boolean first, boolean last) {
      double topRadius = first ? 12.0 : 0.0;
      double bottomRadius = last ? 12.0 : 0.0;
      renderer.drawGlassRect(ROW_HOVER, bounds.x(), bounds.y(), bounds.right(), bounds.bottom(), topRadius, topRadius, bottomRadius, bottomRadius);
   }

   public Rect listRow(Rect list, int row) {
      return new Rect(list.x(), list.y() + row * 46.0, list.width(), 46.0);
   }

   public void rowSeparator(GuiRenderer renderer, Rect row, double inset) {
      renderer.fillBox(row.x() + inset, row.bottom() - 1.0, row.right(), row.bottom(), SEPARATOR);
   }

   public void listItem(
      GuiRenderer renderer,
      Rect list,
      int index,
      int count,
      String id,
      Color iconColor,
      String icon,
      String label,
      String trailing,
      boolean checked,
      Runnable action,
      Rect clip
   ) {
      Rect row = this.listRow(list, index);
      if (action != null && this.isHovered(row, clip, 0)) {
         this.rowHover(renderer, row, index == 0, index == count - 1);
      }

      double textX = row.x() + 16.0;
      if (iconColor != null) {
         double badgeY = row.y() + 9.0;
         renderer.drawGlassRect(iconColor, row.x() + 12.0, badgeY, row.x() + 40.0, badgeY + 28.0, 7.0);
         renderer.drawIcon(icon, row.x() + 18.0, badgeY + 6.0, 16.0, LABEL);
         textX = row.x() + 54.0;
      }

      double trailingWidth = trailing == null ? 0.0 : this.textWidth(renderer, trailing, 14.8) + 16.0;
      this.drawText(
         renderer,
         this.truncate(renderer, label, row.right() - textX - trailingWidth - (checked ? 40 : 12), 14.8),
         textX,
         this.textY(renderer, row.y(), row.height(), 14.8),
         14.8,
         LABEL
      );
      if (trailing != null) {
         this.drawText(
            renderer, trailing, row.right() - 16.0 - (trailingWidth - 16.0), this.textY(renderer, row.y(), row.height(), 14.8), 14.8, SECONDARY_LABEL
         );
      }

      if (checked) {
         renderer.drawIcon("check", row.right() - 30.0, row.y() + 15.0, 16.0, LINK);
      }

      if (index < count - 1) {
         this.rowSeparator(renderer, row, textX - row.x());
      }

      if (action != null) {
         this.addHitWidget(renderer, id, row, index != 0 && index != count - 1 ? 0.0 : 12.0, action, null, clip, 0);
      }
   }

   public void switchRow(
      GuiRenderer renderer, Rect list, int index, int count, String id, String label, String subtitle, boolean enabled, Runnable action, Rect clip
   ) {
      Rect row = this.listRow(list, index);
      double switchX = row.right() - 16.0 - 46.0;
      if (subtitle != null) {
         this.drawText(
            renderer,
            this.truncate(renderer, label, switchX - row.x() - 28.0, 14.8),
            row.x() + 16.0,
            this.textY(renderer, row.y() + 5.0, 20.0, 14.8),
            14.8,
            LABEL
         );
         this.drawText(
            renderer,
            this.truncate(renderer, subtitle, switchX - row.x() - 28.0, 11.8),
            row.x() + 16.0,
            this.textY(renderer, row.y() + 25.0, 16.0, 11.8),
            11.8,
            SECONDARY_LABEL
         );
      } else {
         this.drawText(
            renderer,
            this.truncate(renderer, label, switchX - row.x() - 28.0, 14.8),
            row.x() + 16.0,
            this.textY(renderer, row.y(), row.height(), 14.8),
            14.8,
            LABEL
         );
      }

      this.toggleSwitch(renderer, id, switchX, row.y() + row.height() / 2.0, enabled, action, clip);
      if (index < count - 1) {
         this.rowSeparator(renderer, row, 16.0);
      }
   }

   public void toggleSwitch(GuiRenderer renderer, String id, double x, double centerY, boolean enabled, Runnable action, Rect clip) {
      double[] state = this.switchStates.get(id);
      if (state == null) {
         state = new double[]{enabled ? 1.0 : 0.0};
         this.switchStates.put(id, state);
      }

      state[0] = enabled ? 1.0 : 0.0;
      double progress = state[0];
      double width = 46.0;
      double height = 28.0;
      this.switchColor.setPacked(blend(SWITCH_OFF, GREEN, progress));
      renderer.drawGlassRect(this.switchColor, x, centerY - height / 2.0, x + width, centerY + height / 2.0, height / 2.0);
      double knobX = x + height / 2.0 + progress * (width - height);
      renderer.drawGlassCircle(SWITCH_KNOB_SHADOW, knobX, centerY + 1.0, height / 2.0 - 1.5);
      renderer.drawGlassCircle(SWITCH_KNOB, knobX, centerY, height / 2.0 - 2.5);
      Rect hitBounds = new Rect(x - 4.0, centerY - height / 2.0 - 4.0, width + 8.0, height + 8.0);
      this.addHitWidget(renderer, id, hitBounds, height / 2.0 + 4.0, action, null, clip, 0);
   }

   public void destructiveButton(GuiRenderer renderer, String id, Rect bounds, String label, Runnable action, Rect clip) {
      Color background = this.isHovered(bounds, clip, 0) ? HIGHLIGHT : CARD;
      renderer.drawGlassRect(background, bounds.x(), bounds.y(), bounds.right(), bounds.bottom(), 12.0);
      this.drawLabel(renderer, label, bounds, 14.8, RED, false);
      this.addHitWidget(renderer, id, bounds, 12.0, action, null, clip, 0);
   }

   public double sectionHeader(GuiRenderer renderer, String text, double x, double y) {
      this.drawText(renderer, text, x + 16.0, this.textY(renderer, y, 16.0, 11.5), 11.5, SECONDARY_LABEL);
      return y + 22.0;
   }

   public double paragraph(GuiRenderer renderer, String text, double x, double y, double width) {
      List<String> lines = this.wrap(renderer, text, width, 12.0);

      for (int i = 0; i < lines.size(); i++) {
         this.drawText(renderer, lines.get(i), x, y + i * 17, 12.0, SECONDARY_LABEL);
      }

      return y + lines.size() * 17;
   }

   public void badge(GuiRenderer renderer, Rect bounds, double radius, Color color, String label, double fontSize) {
      renderer.drawGlassRect(color, bounds.x(), bounds.y(), bounds.right(), bounds.bottom(), radius);
      this.drawLabel(renderer, label, bounds, fontSize, LABEL, true);
   }

   public void avatar(GuiRenderer renderer, double centerX, double centerY, double radius, Color color, String text, double fontSize) {
      renderer.drawGlassCircle(color, centerX, centerY, radius);
      this.drawLabel(renderer, text, new Rect(centerX - radius, centerY - radius, radius * 2.0, radius * 2.0), fontSize, LABEL, true);
   }

   public void spinner(GuiRenderer renderer, double centerX, double centerY, double radius, Color color) {
      int head = (int)(System.currentTimeMillis() / 80L % 8L);

      for (int i = 0; i < 8; i++) {
         double angle = (Math.PI * 2) * i / 8.0 - (Math.PI / 2);
         int distance = Math.floorMod(head - i, 8);
         Color dotColor = this.scratchColor.set(color);
         dotColor.setA((int)(color.a * (1.0 - distance * 0.11)));
         renderer.drawGlassCircle(this.scratchColor, centerX + Math.cos(angle) * radius, centerY + Math.sin(angle) * radius, Math.max(1.2, radius * 0.22));
      }
   }

   public void scrollbar(GuiRenderer renderer, Rect track, double scroll, double maxScroll, double contentHeight, long lastScrollTime) {
      if (!(maxScroll <= 0.0)) {
         double opacity = 1.0 - clamp((System.currentTimeMillis() - lastScrollTime - 700L) / 400.0, 0.0, 1.0);
         if (!(opacity <= 0.0)) {
            double thumbHeight = Math.max(28.0, track.height() * track.height() / contentHeight);
            double thumbY = track.y() + scroll / maxScroll * (track.height() - thumbHeight);
            this.scratchColor.set(255, 255, 255, (int)(110.0 * opacity));
            renderer.drawGlassRect(this.scratchColor, track.right() - 3.0, thumbY + 2.0, track.right(), thumbY + thumbHeight - 2.0, 1.5);
         }
      }
   }

   public double emptyState(GuiRenderer renderer, Rect bounds, String icon, String title, String message) {
      double centerX = bounds.x() + bounds.width() / 2.0;
      double centerY = bounds.y() + bounds.height() / 2.0 - 24.0;
      if (icon != null && bounds.height() > 220.0) {
         renderer.drawIcon(icon, centerX - 24.0, centerY - 84.0, 48.0, TERTIARY_LABEL);
      }

      this.drawLabel(renderer, title, new Rect(bounds.x(), centerY - 28.0, bounds.width(), 28.0), 19.5, LABEL, true);
      double y = centerY + 6.0;

      for (String entry : this.wrap(renderer, message, Math.min(320.0, bounds.width() - 64.0), 13.5)) {
         this.drawLabel(renderer, entry, new Rect(bounds.x(), y, bounds.width(), 20.0), 13.5, SECONDARY_LABEL, false);
         y += 20.0;
      }

      return y;
   }

   private double textScale(GuiRenderer renderer, double fontSize) {
      double scale = fontSize * 1.21 / Math.max(1.0, renderer.fontHeight());
      if (TextRenderer.get() instanceof VanillaTextRenderer) {
         scale = Math.max(1L, Math.round(2.0 * scale * this.scale)) / (2.0 * this.scale);
      }

      return scale;
   }

   public void drawText(GuiRenderer renderer, String text, double x, double y, double fontSize, Color color) {
      renderer.drawText(text, x, y, color, this.textScale(renderer, fontSize));
   }

   public void drawBoldText(GuiRenderer renderer, String text, double x, double y, double fontSize, Color color) {
      double scale = this.textScale(renderer, fontSize);
      double boldOffset = this.boldOffset(fontSize);
      renderer.drawText(text, x, y, color, scale);
      if (boldOffset > 0.0) {
         renderer.drawText(text, x + boldOffset, y, color, scale);
      }
   }

   private double boldOffset(double fontSize) {
      TextRenderer textRenderer = TextRenderer.get();
      return FontManager.isDefault(textRenderer) ? 0.0 : Math.max(0.45, fontSize * 0.026) / this.scale;
   }

   public double textWidth(GuiRenderer renderer, String text, double fontSize) {
      return renderer.textWidth(text, this.textScale(renderer, fontSize));
   }

   public double boldTextWidth(GuiRenderer renderer, String text, double fontSize) {
      return this.textWidth(renderer, text, fontSize) + this.boldOffset(fontSize);
   }

   public double textY(GuiRenderer renderer, double y, double height, double fontSize) {
      return renderer.centerTextY(y, height, this.textScale(renderer, fontSize));
   }

   public void drawLabel(GuiRenderer renderer, String text, Rect bounds, double fontSize, Color color, boolean bold) {
      String shown = this.truncate(renderer, text, bounds.width() - 8.0, fontSize);
      double width = bold ? this.boldTextWidth(renderer, shown, fontSize) : this.textWidth(renderer, shown, fontSize);
      double x = bounds.x() + (bounds.width() - width) / 2.0;
      double y = this.textY(renderer, bounds.y(), bounds.height(), fontSize);
      if (bold) {
         this.drawBoldText(renderer, shown, x, y, fontSize, color);
      } else {
         this.drawText(renderer, shown, x, y, fontSize, color);
      }
   }

   public String truncate(GuiRenderer renderer, String text, double maxWidth, double fontSize) {
      if (text != null && !text.isEmpty()) {
         if (maxWidth <= 0.0) {
            return "";
         }

         if (this.textWidth(renderer, text, fontSize) <= maxWidth) {
            return text;
         }

         String cacheKey = fontSize + "|" + (int)maxWidth + "|" + text;
         String cached = this.truncateCache.get(cacheKey);
         if (cached != null) {
            return cached;
         }

         int low = 0;
         int high = text.codePointCount(0, text.length());

         while (low < high) {
            int mid = (low + high + 1) / 2;
            if (this.textWidth(renderer, text.substring(0, text.offsetByCodePoints(0, mid)) + "…", fontSize) <= maxWidth) {
               low = mid;
            } else {
               high = mid - 1;
            }
         }

         String result = low != 0 ? text.substring(0, text.offsetByCodePoints(0, low)).stripTrailing() + "…" : "";
         if (this.truncateCache.size() > 256) {
            this.truncateCache.clear();
         }

         this.truncateCache.put(cacheKey, result);
         return result;
      } else {
         return "";
      }
   }

   public List<String> wrap(GuiRenderer renderer, String text, double maxWidth, double fontSize) {
      String cacheKey = fontSize + "|" + (int)maxWidth + "|" + text;
      List<String> cached = this.wrapCache.get(cacheKey);
      if (cached != null) {
         return cached;
      }

      ArrayList<String> lines = new ArrayList<>();
      String[] paragraphs = text.replace("\r", "").split("\n", -1);

      for (int p = 0; p < paragraphs.length; p++) {
         StringBuilder line = new StringBuilder();
         String[] words = paragraphs[p].split(" ");

         for (int w = 0; w < words.length; w++) {
            String word = words[w];
            if (!word.isEmpty()) {
               String candidate = line.length() != 0 ? line + " " + word : word;
               if (this.textWidth(renderer, candidate, fontSize) <= maxWidth) {
                  line.setLength(0);
                  line.append(candidate);
               } else {
                  if (line.length() > 0) {
                     lines.add(line.toString());
                     line.setLength(0);
                  }

                  String piece = word;

                  while (this.textWidth(renderer, piece, fontSize) > maxWidth) {
                     int codePoints = piece.codePointCount(0, piece.length());
                     if (codePoints <= 1) {
                        break;
                     }

                     int fitting = 1;

                     while (
                        fitting < codePoints && this.textWidth(renderer, piece.substring(0, piece.offsetByCodePoints(0, fitting + 1)), fontSize) <= maxWidth
                     ) {
                        fitting++;
                     }

                     int cut = piece.offsetByCodePoints(0, fitting);
                     lines.add(piece.substring(0, cut));
                     piece = piece.substring(cut);
                  }

                  line.append(piece);
               }
            }
         }

         lines.add(line.toString());
      }

      while (lines.size() > 1 && lines.getLast().isEmpty()) {
         lines.removeLast();
      }

      if (this.wrapCache.size() > 128) {
         this.wrapCache.clear();
      }

      List<String> result = List.copyOf(lines);
      this.wrapCache.put(cacheKey, result);
      return result;
   }

   public static Color avatarColor(int index) {
      return AVATAR_COLORS[Math.floorMod(index * 3, AVATAR_COLORS.length)];
   }

   public static String initial(String name) {
      int i = 0;

      while (i < name.length()) {
         int codePoint = name.codePointAt(i);
         if (Character.isLetterOrDigit(codePoint)) {
            return new String(Character.toChars(Character.toUpperCase(codePoint)));
         }

         i += Character.charCount(codePoint);
      }

      return "#";
   }

   public static String formatRelativeTime(long time) {
      if (time <= 0L) {
         return "Date unavailable";
      } else {
         ZoneId zone = ZoneId.systemDefault();
         ZonedDateTime dateTime = Instant.ofEpochMilli(time).atZone(zone);
         long age = System.currentTimeMillis() - time;
         if (age >= 0L && age < 60000L) {
            return "Just now";
         } else if (age >= 0L && age < 3600000L) {
            return age / 60000L + " min ago";
         } else {
            LocalDate today = LocalDate.now(zone);
            LocalDate date = dateTime.toLocalDate();
            if (date.equals(today)) {
               return "Today at " + TIME_FORMAT.format(dateTime);
            } else if (date.equals(today.minusDays(1L))) {
               return "Yesterday at " + TIME_FORMAT.format(dateTime);
            } else {
               return date.isAfter(today.minusDays(7L)) && date.isBefore(today)
                  ? WEEKDAY_FORMAT.format(dateTime) + " at " + TIME_FORMAT.format(dateTime)
                  : (date.getYear() == today.getYear() ? MONTH_DAY_FORMAT : DATE_FORMAT).format(dateTime);
            }
         }
      }
   }

   public static String formatShortDate(long time) {
      if (time <= 0L) {
         return "";
      } else {
         ZoneId zone = ZoneId.systemDefault();
         ZonedDateTime dateTime = Instant.ofEpochMilli(time).atZone(zone);
         LocalDate today = LocalDate.now(zone);
         LocalDate date = dateTime.toLocalDate();
         if (date.equals(today)) {
            return TIME_FORMAT.format(dateTime);
         } else if (date.equals(today.minusDays(1L))) {
            return "Yesterday";
         } else {
            return date.isAfter(today.minusDays(7L)) && date.isBefore(today)
               ? WEEKDAY_FORMAT.format(dateTime)
               : (date.getYear() == today.getYear() ? MONTH_DAY_FORMAT : DATE_FORMAT).format(dateTime);
         }
      }
   }

   public static String formatDateTime(long time) {
      return time <= 0L ? "" : DATE_TIME_FORMAT.format(Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()));
   }

   public static double clamp(double value, double min, double max) {
      return Math.max(min, Math.min(max, value));
   }

   private static int blend(Color from, Color to, double progress) {
      int alpha = (int)Math.round(from.a + (to.a - from.a) * progress);
      int red = (int)Math.round(from.r + (to.r - from.r) * progress);
      int green = (int)Math.round(from.g + (to.g - from.g) * progress);
      int blue = (int)Math.round(from.b + (to.b - from.b) * progress);
      return alpha << 24 | red << 16 | green << 8 | blue;
   }

   private void clearField(TextField field, String id) {
      field.clear();
      this.focus(id);
   }

   private void runToastAction(Runnable action) {
      this.hideToast();
      action.run();
   }

   private void runMenuAction(Runnable action) {
      this.closeMenu();
      action.run();
   }

   private void clearAlertText() {
      this.alertError = "";
   }
}
