package dev.skiddy.hud;

import dev.skiddy.SkiddyClient;
import dev.skiddy.animation.Animations;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.TextWrapper;
import dev.skiddy.gui.Theme;
import dev.skiddy.module.Module;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.gui.DrawContext;

public class HudSettingsPanel {
   private static final Map<String, ModuleSearchResult> registry = new LinkedHashMap<>();
   private static final List<Setting> rows = new ArrayList<>();
   private static final Map<Setting, Double> toggleAnimations = new IdentityHashMap<>();
   private static final Map<Setting, String> labelCache = new IdentityHashMap<>();
   private static final Map<Setting, String> descriptionCache = new IdentityHashMap<>();
   private static final Color headerBackground = new Color();
   private static final Color background = new Color();
   private static final Color toggleColor = new Color();
   private static String name;
   private static ModuleSearchResult moduleSearchResult;
   private static int x;
   private static int y;
   private static int width;
   private static int height;
   private static int contentHeight;
   private static int scroll;
   private static double openProgress;
   private static double dragOffsetX;
   private static double dragOffsetY;
   private static boolean dragging;
   private static NumberSetting draggedSlider;
   private static String text;
   private static long tooltipSince;
   private static long tooltipFontGeneration = -1L;
   private static int tooltipWrapWidth;
   private static List<String> tooltipLines = List.of();

   private HudSettingsPanel() {
   }

   public static void register(String name, Setting[] settings) {
      registry.put(name, new ModuleSearchResult(null, List.of(settings)));
   }

   public static void register(String name, Module module) {
      registry.put(name, new ModuleSearchResult(module, module.getSettings()));
   }

   public static boolean isOver(double x, double y) {
      return !isOpen() ? false : inside(x, y, HudSettingsPanel.x, HudSettingsPanel.y, width, height);
   }

   public static boolean isOpen() {
      return name != null;
   }

   private static String label(Setting setting) {
      String name = labelCache.get(setting);
      if (name != null && !name.isEmpty()) {
         return name;
      }

      name = setting.getLabel();
      labelCache.put(setting, name);
      return name;
   }

   private static String description(Setting setting) {
      String description = descriptionCache.get(setting);
      if (description != null && !description.isEmpty()) {
         return description;
      }

      description = setting.getDescription();
      descriptionCache.put(setting, description);
      return description;
   }

   public static void close() {
      name = null;
      moduleSearchResult = null;
      draggedSlider = null;
      dragging = false;
      rows.clear();
      toggleAnimations.clear();
      labelCache.clear();
      descriptionCache.clear();
      openProgress = 0.0;
      text = null;
      tooltipLines = List.of();
   }

   public static void open(String name, double x, double y) {
      close();
      moduleSearchResult = registry.get(name);
      if (moduleSearchResult != null) {
         HudSettingsPanel.name = name;
         HudSettingsPanel.x = (int)x;
         HudSettingsPanel.y = (int)y;
         scroll = 0;
         rebuildRows();
      }
   }

   private static boolean isSupported(Setting setting) {
      return setting instanceof BooleanSetting || setting instanceof NumberSetting || setting instanceof EnumSetting;
   }

   private static int rowHeight(Setting setting) {
      return setting instanceof NumberSetting ? 42 : (setting instanceof EnumSetting ? 30 : 28);
   }

   private static int headerHeight() {
      return moduleSearchResult.getModule() == null ? 0 : 28;
   }

   private static double sliderWidth() {
      return Math.max(1.0, Math.min(112.0, (width - 20) * 0.48));
   }

   private static double sliderX() {
      return x + width - 10 - sliderWidth();
   }

   private static int visibleHeight() {
      return Math.max(0, height - 32 - 20);
   }

   private static void rebuildRows() {
      rows.clear();

      for (Setting setting : moduleSearchResult.matches()) {
         if (isSupported(setting) && setting.meetsVisibilityCondition()) {
            rows.add(setting);
         }
      }

      if (draggedSlider != null && !rows.contains(draggedSlider)) {
         draggedSlider = null;
      }

      contentHeight = headerHeight();

      for (Setting row : rows) {
         contentHeight = contentHeight + rowHeight(row);
      }

      width = Math.max(1, Math.min(260, SkiddyClient.minecraftClient.getWindow().getFramebufferWidth() - 8));
      height = Math.min(52 + contentHeight, Math.max(1, SkiddyClient.minecraftClient.getWindow().getFramebufferHeight() - 8));
      x = Math.max(4, Math.min(x, SkiddyClient.minecraftClient.getWindow().getFramebufferWidth() - width - 4));
      y = Math.max(4, Math.min(y, SkiddyClient.minecraftClient.getWindow().getFramebufferHeight() - height - 4));
      scroll = Math.max(0, Math.min(scroll, contentHeight - visibleHeight()));
   }

   private static boolean inside(double x, double y, double left, double top, double width, double height) {
      return x >= left && x < left + width && y >= top && y < top + height;
   }

   public static boolean mouseButton(double x, double y, int button, int action) {
      if (!isOpen()) {
         return false;
      }

      if (action == 0) {
         draggedSlider = null;
         dragging = false;
         return true;
      }

      if (button != 0 && button != 1) {
         return true;
      }

      if (action != 1) {
         return true;
      }

      rebuildRows();
      if (button == 1) {
         if (!isOverRows(x, y)) {
            return true;
         }

         int rowY = HudSettingsPanel.y + 32 + 10 - scroll + headerHeight();

         for (Setting setting : rows) {
            if (setting instanceof EnumSetting<?> enumSetting && inside(x, y, sliderX(), rowY + 3, sliderWidth(), 24.0)) {
               enumSetting.previous();
               break;
            }

            rowY += rowHeight(setting);
         }

         return true;
      } else {
         if (!inside(x, y, HudSettingsPanel.x, HudSettingsPanel.y, width, height)) {
            close();
            return true;
         }

         if (inside(x, y, HudSettingsPanel.x + width - 30, HudSettingsPanel.y + 6, 24.0, 24.0)) {
            close();
            return true;
         }

         if (y < HudSettingsPanel.y + 32) {
            dragging = true;
            dragOffsetX = x - HudSettingsPanel.x;
            dragOffsetY = y - HudSettingsPanel.y;
            return true;
         }

         if (!inside(x, y, HudSettingsPanel.x + 10, HudSettingsPanel.y + 32 + 10, width - 20, visibleHeight())) {
            return true;
         }

         int rowY = HudSettingsPanel.y + 32 + 10 - scroll;
         if (moduleSearchResult.getModule() != null) {
            if (inside(x, y, HudSettingsPanel.x + 10, rowY, width - 20, 28.0)) {
               moduleSearchResult.getModule().toggle();
               return true;
            }

            rowY += 28;
         }

         for (Setting setting : rows) {
            int rowHeight = rowHeight(setting);
            if (y >= rowY && y < rowY + rowHeight) {
               if (setting instanceof BooleanSetting) {
                  ((BooleanSetting)setting).toggle();
               } else if (setting instanceof NumberSetting && y >= rowY + 24) {
                  draggedSlider = (NumberSetting)setting;
                  dragSlider(x);
               } else if (setting instanceof EnumSetting<?> enumSetting && inside(x, y, sliderX(), rowY + 3, sliderWidth(), 24.0)) {
                  enumSetting.next();
               }
               break;
            }

            rowY += rowHeight;
         }

         return true;
      }
   }

   private static void dragSlider(double mouseX) {
      double progress = Math.max(0.0, Math.min(1.0, (mouseX - x - 10.0 - 3.0) / Math.max(1, width - 20 - 6)));
      double value = draggedSlider.getMinimum() + progress * (draggedSlider.getMaximum() - draggedSlider.getMinimum());
      if (Math.abs(value - draggedSlider.getValue()) > 1.0E-6) {
         draggedSlider.setValue(value);
      }
   }

   public static boolean mouseScrolled(double amount) {
      if (!isOpen()) {
         return false;
      }

      draggedSlider = null;
      text = null;
      scroll = scroll - (int)Math.round(amount * 28.0);
      rebuildRows();
      return true;
   }

   public static void mouseMoved(double mouseX, double mouseY, boolean buttonDown) {
      if (isOpen()) {
         if (HudEditor.isActive() && HudEditorRegistry.isVisible(name)) {
            if (!buttonDown) {
               draggedSlider = null;
               dragging = false;
            }

            if (dragging) {
               x = (int)(mouseX - dragOffsetX);
               y = (int)(mouseY - dragOffsetY);
            }

            rebuildRows();
            if (draggedSlider != null && buttonDown) {
               dragSlider(mouseX);
            }
         } else {
            close();
         }
      }
   }

   public static void render(DrawContext context) {
      if (isOpen()) {
         openProgress = Animations.approach(openProgress, 1.0, 0.1);
         GuiRenderer renderer = GuiRenderer.INSTANCE;
         renderer.begin(context);

         try {
            double scale = SkiddyClient.minecraftClient.getWindow().getScaleFactor();
            double mouseX = SkiddyClient.minecraftClient.mouse.getScaledX(SkiddyClient.minecraftClient.getWindow()) * scale;
            double mouseY = SkiddyClient.minecraftClient.mouse.getScaledY(SkiddyClient.minecraftClient.getWindow()) * scale;
            String hint = null;
            renderer.pushAlphaStack(openProgress);
            Color background = headerBackground.set(Theme.panel()).setA(255);
            renderer.fillRoundedRect(background, x, y, x + width, y + height, 10.0);
            drawTrimmed(renderer, name, x + 10, y, 32.0, width - 20 - 26, Theme.TEXT);
            if (inside(mouseX, mouseY, x + width - 30, y + 6, 24.0, 24.0)) {
               renderer.fillRoundedRect(Theme.fieldHovered(), x + width - 30, y + 6, x + width - 6, y + 30, 6.0);
               hint = "Close";
            }

            renderer.drawIcon("x", x + width - 24, y + 12, 12.0, Theme.TEXT_SECONDARY);
            renderer.fillRoundedRect(Theme.DIVIDER, x + 10, y + 32, x + width - 10, y + 32 + 1, 0.0);
            renderer.pushScissorRectangle(x + 10, y + 32 + 10, width - 20, visibleHeight());
            int rowY = y + 32 + 10 - scroll;
            if (moduleSearchResult.getModule() != null) {
               if (isRowHovered(renderer, mouseX, mouseY, rowY, 28)) {
                  hint = "Enable or disable this HUD.";
               }

               double enabled = moduleSearchResult.getModule().isEnabled() ? 1.0 : 0.0;
               renderToggleLabel(renderer, "Enabled", rowY, enabled);
               rowY += 28;
            }

            for (Setting setting : rows) {
               int rowHeight = rowHeight(setting);
               if (rowY + rowHeight > y + 32 + 10 && rowY < y + height - 10) {
                  if (isRowHovered(renderer, mouseX, mouseY, rowY, rowHeight)) {
                     hint = description(setting);
                  }

                  if (setting instanceof BooleanSetting booleanSetting) {
                     double animation = toggleAnimations.getOrDefault(setting, booleanSetting.isValue() ? 1.0 : 0.0);
                     double target = booleanSetting.isValue() ? 1.0 : 0.0;
                     double animated = Animations.approach(animation, target, 0.1);
                     toggleAnimations.put(setting, animated);
                     renderToggleLabel(renderer, label(setting), rowY, animated);
                  } else if (setting instanceof NumberSetting numberSetting) {
                     String valueText = BigDecimal.valueOf(numberSetting.getValue()).stripTrailingZeros().toPlainString();
                     double valueWidth = renderer.textWidth(valueText);
                     drawTrimmed(renderer, label(setting), x + 10, rowY, 24.0, width - 20 - valueWidth - 12.0, Theme.TEXT);
                     drawTrimmed(renderer, valueText, x + width - 10 - valueWidth, rowY, 24.0, valueWidth + 1.0, Theme.accent());
                     double sliderX = x + 10 + 3;
                     double sliderWidth = width - 20 - 6;
                     double range = numberSetting.getMaximum() - numberSetting.getMinimum();
                     double progress = range == 0.0 ? 0.0 : (numberSetting.getValue() - numberSetting.getMinimum()) / range;
                     renderer.fillRoundedRect(Theme.field(), sliderX, rowY + 30, sliderX + sliderWidth, rowY + 34, 2.0);
                     renderer.fillRoundedRect(Theme.accent(), sliderX, rowY + 30, sliderX + sliderWidth * progress, rowY + 34, 2.0);
                     renderer.fillCircle(Theme.TEXT, sliderX + sliderWidth * progress, rowY + 32, 4.0);
                  } else if (setting instanceof EnumSetting<?> enumSetting) {
                     double boxX = sliderX();
                     double boxWidth = sliderWidth();
                     drawTrimmed(renderer, label(setting), x + 10, rowY, 30.0, boxX - x - 10.0 - 8.0, Theme.TEXT);
                     boolean hovered = isOverRows(mouseX, mouseY) && inside(mouseX, mouseY, boxX, rowY + 3, boxWidth, 24.0);
                     renderer.fillRoundedRect(hovered ? Theme.fieldHovered() : Theme.accentFaint(), boxX, rowY + 3, boxX + boxWidth, rowY + 27, 5.0);
                     String valueName = String.valueOf(enumSetting.getValue()).replace('_', ' ');
                     String shownValue = renderer.trimText(valueName, boxWidth - 12.0);
                     drawTrimmed(renderer, shownValue, boxX + (boxWidth - renderer.textWidth(shownValue)) / 2.0, rowY + 3, 24.0, boxWidth - 8.0, Theme.accent());
                     if (hovered) {
                        hint = label(setting) + ": " + valueName + ". Left-click: next. Right-click: previous.";
                        if (description(setting) != null) {
                           hint = hint + " " + description(setting);
                        }
                     }
                  }
               }

               rowY += rowHeight;
            }

            renderer.popScissorRectangle();
            if (contentHeight > visibleHeight()) {
               double viewHeight = sliderWidth();
               double thumbHeight = Math.max(16.0, viewHeight * viewHeight / contentHeight);
               double thumbY = y + 32 + 10 + (viewHeight - thumbHeight) * scroll / Math.max(1.0, contentHeight - sliderWidth());
               renderer.fillRoundedRect(Theme.TEXT_MUTED, x + width - 6, thumbY, x + width - 3, thumbY + thumbHeight, 1.5);
            }

            renderTooltip(renderer, !dragging && draggedSlider == null ? hint : null, mouseX, mouseY);
            renderer.popAlphaStack();
         } finally {
            renderer.end();
         }
      }
   }

   private static boolean isOverRows(double x, double y) {
      return inside(x, y, HudSettingsPanel.x + 10, HudSettingsPanel.y + 32 + 10, width - 20, visibleHeight());
   }

   private static boolean isRowHovered(GuiRenderer renderer, double mouseX, double mouseY, int rowY, int rowHeight) {
      if (!isOverRows(mouseX, mouseY)) {
         return false;
      }

      if (!inside(mouseX, mouseY, x + 10, rowY, width - 20, rowHeight)) {
         return false;
      }

      renderer.fillRoundedRect(Theme.fieldHovered(), x + 10, rowY + 1, x + width - 10, rowY + rowHeight - 1, 5.0);
      return true;
   }

   private static void renderTooltip(GuiRenderer renderer, String text, double mouseX, double mouseY) {
      long now = System.nanoTime();
      if (!Objects.equals(text, HudSettingsPanel.text)) {
         HudSettingsPanel.text = text;
         tooltipSince = now;
         tooltipLines = List.of();
      }

      if (text != null && !text.isBlank() && now - tooltipSince - 350000000L >= 0L) {
         int screenWidth = SkiddyClient.minecraftClient.getWindow().getFramebufferWidth();
         int screenHeight = SkiddyClient.minecraftClient.getWindow().getFramebufferHeight();
         int wrapWidth = Math.max(1, Math.min(280, screenWidth - 24));
         long fontId = FontManager.getGeneration();
         List<String> lines = tooltipLines;
         if (lines.isEmpty() || tooltipWrapWidth != wrapWidth || tooltipFontGeneration != fontId) {
            tooltipLines = TextWrapper.wrap(text, wrapWidth);
            tooltipWrapWidth = wrapWidth;
            tooltipFontGeneration = fontId;
         }

         double lineHeight = renderer.fontHeight() + 4.0;
         int lineCount = Math.min(tooltipLines.size(), Math.max(1, (int)((screenHeight - 24) / lineHeight)));
         double maxLineWidth = 0.0;

         for (int i = 0; i < lineCount; i++) {
            maxLineWidth = Math.max(maxLineWidth, renderer.textWidth(tooltipLines.get(i)));
         }

         double width = maxLineWidth + 16.0;
         double height = lineCount * lineHeight + 12.0;
         double left = Math.max(4.0, Math.min(mouseX + 16.0, screenWidth - width - 4.0));
         double top = Math.max(4.0, Math.min(mouseY + 20.0, screenHeight - height - 4.0));
         Color background = HudSettingsPanel.background.set(Theme.panel()).setA(255);
         renderer.fillRoundedRect(background, left, top, left + width, top + height, 6.0);
         renderer.drawRoundedOutline(Theme.DIVIDER, left, top, left + width, top + height, 6.0, 6.0, 6.0, 6.0, 1.0);

         for (int i = 0; i < lineCount; i++) {
            renderer.drawText(tooltipLines.get(i), left + 8.0, top + 6.0 + i * lineHeight, Theme.TEXT);
         }
      }
   }

   private static void renderToggleLabel(GuiRenderer renderer, String label, int rowY, double progress) {
      drawTrimmed(renderer, label, x + 10, rowY, 28.0, width - 20 - 44, Theme.TEXT);
      int switchX = x + width - 10 - 32;
      Color offColor = Theme.field();
      Color onColor = Theme.accent();
      toggleColor.r = (int)Math.round(offColor.r + (onColor.r - offColor.r) * progress);
      toggleColor.g = (int)Math.round(offColor.g + (onColor.g - offColor.g) * progress);
      toggleColor.b = (int)Math.round(offColor.b + (onColor.b - offColor.b) * progress);
      toggleColor.a = (int)Math.round(offColor.a + (onColor.a - offColor.a) * progress);
      renderer.fillRoundedRect(toggleColor, switchX, rowY + 6, switchX + 32, rowY + 22, 8.0);
      renderer.fillCircle(Theme.TEXT, switchX + 8 + progress * 16.0, rowY + 14, 6.0);
   }

   private static void drawTrimmed(GuiRenderer renderer, String text, double x, double y, double height, double availableWidth, Color color) {
      double maxWidth = Math.max(0.0, availableWidth);
      renderer.drawText(renderer.trimText(text, maxWidth), x, y + (height - renderer.fontHeight()) / 2.0, color);
   }
}
