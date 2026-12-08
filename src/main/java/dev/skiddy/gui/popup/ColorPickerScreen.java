package dev.skiddy.gui.popup;

import dev.skiddy.SkiddyClient;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.Rect;
import dev.skiddy.gui.widget.HexColorInput;
import dev.skiddy.gui.widget.HitWidget;
import dev.skiddy.render.color.Color;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;

public abstract class ColorPickerScreen extends PopupScreen {
   private static final String[] TAB_LABELS = new String[]{"Grid", "Spectrum", "Sliders"};
   private static final double[][] SWATCH_SATURATION_VALUE = new double[][]{
      {1.0, 0.3}, {1.0, 0.45}, {1.0, 0.6}, {1.0, 0.78}, {1.0, 0.95}, {0.75, 1.0}, {0.55, 1.0}, {0.35, 1.0}, {0.18, 1.0}
   };
   private static final Color CHECKER_LIGHT = new Color(200, 200, 204);
   private static final Color CHECKER_DARK = new Color(150, 150, 156);
   private static final Color FIELD_BORDER = new Color(255, 255, 255, 30);
   private static final Color KNOB_RING = new Color(255, 255, 255);
   private static final Color KNOB_SHADOW = new Color(0, 0, 0, 70);
   private static final Color HEX_BOX = new Color(0, 0, 0, 64);
   private static final Color HEX_BOX_BORDER = new Color(255, 255, 255, 28);
   private static final Color DARK_LABEL = new Color(0, 0, 0, 170);
   private static final Color LIGHT_LABEL = new Color(255, 255, 255, 220);
   private final String title;
   private final Color originalColor;
   private final Color defaultColor;
   private final HexColorInput hexColorInput;
   private final Runnable[] tabActions = new Runnable[]{() -> this.showGrid(), () -> this.showSpectrum(), () -> this.showSliders()};
   private final int[] swatches = new int[120];
   private final Color color = new Color();
   private final Color knobColor = new Color();
   private final Color gradientStart = new Color();
   private final Color gradientEnd = new Color();
   private final Color swatchColor = new Color();
   private final Color previewColor = new Color();
   private final Color hueStart = new Color();
   private final Color hueEnd = new Color();
   public double hue;
   public double saturation;
   public double brightness;
   public int alpha;
   private int tab = 1;
   private double tabThumb = 1.0;
   private String dragTarget;
   private Rect saturationBrightnessBounds;
   private Rect hueBounds;
   private Rect alphaBounds;
   private Rect hexRowBounds;
   private final Rect[] channelBounds = new Rect[3];

   public ColorPickerScreen(String title, Color color, double defaultHue, Color defaultColorValue) {
      super(title);
      this.title = title;
      this.originalColor = color.copy();
      this.defaultColor = defaultColorValue == null ? null : defaultColorValue.copy();
      float[] hsv = Color.rgbToHsv(color.r, color.g, color.b, (float[])null);
      this.hue = hsv[1] > 1.0E-4F ? hsv[0] * 360.0 : defaultHue;
      this.saturation = hsv[1];
      this.brightness = hsv[2];
      this.alpha = color.a;
      this.hexColorInput = new HexColorInput(color, newColor -> this.onHexColor(newColor));

      for (int column = 0; column < 12; column++) {
         this.swatches[column] = Color.hsbToRgb(0.0F, 0.0F, 1.0F - column / 11.0F);
         float swatchHue = (195 + column * 30) % 360 / 360.0F;

         for (int row = 1; row < 10; row++) {
            double[] saturationValue = SWATCH_SATURATION_VALUE[row - 1];
            this.swatches[row * 12 + column] = Color.hsbToRgb(swatchHue, (float)saturationValue[0], (float)saturationValue[1]);
         }
      }
   }

   public abstract void onColorChanged(Color var1, double var2);

   public abstract void onDone(Color var1, double var2);

   public abstract void onCancel();

   @Override
   public void close() {
      this.onCancel();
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
   public double getPopupWidth() {
      return 420.0;
   }

   @Override
   public double getPopupHeight() {
      return this.defaultColor == null ? 528.0 : 564.0;
   }

   @Override
   public void tick() {
      this.tabThumb = this.tab;
      int rgb = Color.hsbToRgb((float)(this.hue / 360.0), (float)this.saturation, (float)this.brightness);
      this.color.set(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, this.alpha);
   }

   @Override
   public void renderContent(GuiRenderer renderer) {
      double cancelX = this.popupBounds.x() + 14.0;
      double cancelY = this.popupBounds.y() + 12.0;
      this.textButton(renderer, "cancel", "Cancel", cancelX, cancelY, 34.0, 14.8, false, false, PopupScreen.LINK, () -> this.onCancel());
      Rect titleBox = new Rect(this.popupBounds.x() + 90.0, this.popupBounds.y() + 12.0, this.popupBounds.width() - 180.0, 34.0);
      this.drawLabel(renderer, this.title, titleBox, 16.5, PopupScreen.LABEL, true);
      double doneX = this.popupBounds.right() - 14.0;
      double doneY = this.popupBounds.y() + 12.0;
      this.textButton(renderer, "done", "Done", doneX, doneY, 34.0, 14.8, true, true, PopupScreen.LINK, () -> this.done());
      double left = this.popupBounds.x() + 24.0;
      double width = this.popupBounds.width() - 48.0;
      double tabsY = this.popupBounds.y() + 66.0;
      this.segmentedControl(renderer, "tabs", new Rect(left, tabsY, width, 30.0), TAB_LABELS, this.tab, this.tabThumb, this.tabActions, 12.5);
      double y = tabsY + 44.0;
      this.hexRowBounds = null;
      this.hueBounds = null;
      this.saturationBrightnessBounds = null;
      this.channelBounds[2] = null;
      this.channelBounds[1] = null;
      this.channelBounds[0] = null;
      Rect area = new Rect(left, y, width, 250.0);
      if (this.tab == 0) {
         this.renderGrid(renderer, area);
      } else if (this.tab == 1) {
         this.renderSpectrum(renderer, area);
      } else {
         this.renderSliders(renderer, area);
      }

      y = area.bottom() + 14.0;
      double opacityY = this.sectionHeader(renderer, "OPACITY", left, y);
      this.alphaBounds = new Rect(left, opacityY, width - 52.0 - 10.0, 28.0);
      this.renderAlphaSlider(renderer, this.alphaBounds);
      String percent = Math.round(this.alpha / 2.55) + "%";
      double percentX = left + width - this.textWidth(renderer, percent, 14.8);
      double percentY = this.textY(renderer, opacityY, 28.0, 14.8);
      this.drawText(renderer, percent, percentX, percentY, 14.8, PopupScreen.LABEL);
      double previewY = opacityY + 50.0;
      this.renderPreview(renderer, new Rect(left, previewY, width, 56.0));
      if (this.defaultColor != null) {
         this.textButton(
            renderer, "reset", "Reset to Default", left - 6.0, previewY + 68.0, 26.0, 13.8, false, false, PopupScreen.LINK, () -> this.resetToDefault()
         );
      }
   }

   private void renderGrid(GuiRenderer renderer, Rect area) {
      double cellWidth = area.width() / 12.0;
      double cellHeight = area.height() / 10.0;
      double radius = 10.0;
      int selected = -1;

      for (int index = 0; index < this.swatches.length; index++) {
         int swatch = this.swatches[index];
         if ((swatch >> 16 & 0xFF) == this.color.r && (swatch >> 8 & 0xFF) == this.color.g && (swatch & 0xFF) == this.color.b) {
            selected = index;
            break;
         }
      }

      for (int row = 0; row < 10; row++) {
         for (int column = 0; column < 12; column++) {
            int index = row * 12 + column;
            double x = area.x() + column * cellWidth;
            double y = area.y() + row * cellHeight;
            double x2 = column == 11 ? area.right() : area.x() + (column + 1) * cellWidth + 1.0;
            double y2 = row == 9 ? area.bottom() : area.y() + (row + 1) * cellHeight + 1.0;
            double topLeft = row == 0 && column == 0 ? radius : 0.0;
            double topRight = row == 0 && column == 11 ? radius : 0.0;
            double bottomLeft = row == 9 && column == 0 ? radius : 0.0;
            double bottomRight = row == 9 && column == 11 ? radius : 0.0;
            this.swatchColor.setPacked(this.swatches[index]).setA(255);
            renderer.drawGlassRect(this.swatchColor, x, y, x2, y2, topLeft, topRight, bottomLeft, bottomRight);
         }
      }

      if (selected >= 0) {
         int selectedRow = selected / 12;
         int selectedColumn = selected % 12;
         double x = area.x() + selectedColumn * cellWidth;
         double y = area.y() + selectedRow * cellHeight;
         renderer.drawGlassRect(DARK_LABEL, x - 2.0, y - 2.0, x + cellWidth + 2.0, y + cellHeight + 2.0, 6.0);
         renderer.drawGlassRect(KNOB_RING, x - 1.0, y - 1.0, x + cellWidth + 1.0, y + cellHeight + 1.0, 5.0);
         this.swatchColor.setPacked(this.swatches[selected]).setA(255);
         renderer.drawGlassRect(this.swatchColor, x + 2.0, y + 2.0, x + cellWidth - 2.0, y + cellHeight - 2.0, 3.0);
      }

      this.addHitWidget(renderer, "grid", area, 10.0, null, null, null, 0);
   }

   private void renderSpectrum(GuiRenderer renderer, Rect area) {
      this.saturationBrightnessBounds = new Rect(area.x(), area.y(), area.width(), area.height() - 44.0);
      renderer.drawSaturationBrightness(
         this.saturationBrightnessBounds.x(),
         this.saturationBrightnessBounds.y(),
         this.saturationBrightnessBounds.width(),
         this.saturationBrightnessBounds.height(),
         this.hue
      );
      renderer.fillBox(
         this.saturationBrightnessBounds.x(),
         this.saturationBrightnessBounds.y(),
         this.saturationBrightnessBounds.right(),
         this.saturationBrightnessBounds.y() + 1.0,
         FIELD_BORDER
      );
      renderer.fillBox(
         this.saturationBrightnessBounds.x(),
         this.saturationBrightnessBounds.bottom() - 1.0,
         this.saturationBrightnessBounds.right(),
         this.saturationBrightnessBounds.bottom(),
         FIELD_BORDER
      );
      renderer.fillBox(
         this.saturationBrightnessBounds.x(),
         this.saturationBrightnessBounds.y(),
         this.saturationBrightnessBounds.x() + 1.0,
         this.saturationBrightnessBounds.bottom(),
         FIELD_BORDER
      );
      renderer.fillBox(
         this.saturationBrightnessBounds.right() - 1.0,
         this.saturationBrightnessBounds.y(),
         this.saturationBrightnessBounds.right(),
         this.saturationBrightnessBounds.bottom(),
         FIELD_BORDER
      );
      double knobX = this.saturationBrightnessBounds.x() + this.saturation * this.saturationBrightnessBounds.width();
      double knobY = this.saturationBrightnessBounds.y() + (1.0 - this.brightness) * this.saturationBrightnessBounds.height();
      Color knobColor = this.knobColor.set(this.color).setA(255);
      this.knob(renderer, knobX, knobY, 11.0, knobColor);
      this.addHitWidget(renderer, "sv", this.saturationBrightnessBounds, 0.0, null, null, null, 0);
      this.hueBounds = new Rect(area.x(), area.bottom() - 28.0, area.width(), 28.0);
      double barHeight = this.hueBounds.height();
      double barTravel = this.hueBounds.width() - barHeight;

      for (int segment = 0; segment < 6; segment++) {
         this.hueStart.setPacked(Color.hsbToRgb(segment / 6.0F, 1.0F, 1.0F)).setA(255);
         this.hueEnd.setPacked(Color.hsbToRgb((segment + 1) / 6.0F, 1.0F, 1.0F)).setA(255);
         double x1 = segment == 0 ? this.hueBounds.x() : this.hueBounds.x() + barHeight / 2.0 + barTravel * segment / 6.0;
         double x2 = segment == 5 ? this.hueBounds.right() : this.hueBounds.x() + barHeight / 2.0 + barTravel * (segment + 1) / 6.0 + 1.0;
         double leftRadius = segment == 0 ? barHeight / 2.0 : 0.0;
         double rightRadius = segment == 5 ? barHeight / 2.0 : 0.0;
         renderer.drawGradientRoundedRect(
            this.hueStart, this.hueEnd, x1, this.hueBounds.y(), x2, this.hueBounds.bottom(), leftRadius, rightRadius, leftRadius, rightRadius
         );
      }

      double hueX = this.hueBounds.x() + barHeight / 2.0 + barTravel * this.hue / 360.0;
      Color hueColor = this.knobColor.setPacked(Color.hsbToRgb((float)(this.hue / 360.0), 1.0F, 1.0F)).setA(255);
      this.knob(renderer, hueX, this.hueBounds.y() + barHeight / 2.0, barHeight / 2.0 + 2.0, hueColor);
      this.addHitWidget(renderer, "hue", this.hueBounds, barHeight / 2.0, null, null, null, 0);
   }

   private void renderSliders(GuiRenderer renderer, Rect area) {
      String[] names = new String[]{"RED", "GREEN", "BLUE"};
      int[] values = new int[]{this.color.r, this.color.g, this.color.b};
      double y = area.y();

      for (int channel = 0; channel < 3; channel++) {
         String name = names[channel];
         double labelX = area.x() + 2.0;
         double labelY = this.textY(renderer, y, 16.0, 11.5);
         this.drawText(renderer, name, labelX, labelY, 11.5, PopupScreen.SECONDARY_LABEL);
         String valueText = Integer.toString(values[channel]);
         double valueX = area.right() - this.textWidth(renderer, valueText, 12.5);
         double valueY = this.textY(renderer, y, 16.0, 12.5);
         this.drawText(renderer, valueText, valueX, valueY, 12.5, PopupScreen.LABEL);
         Rect slider = new Rect(area.x(), y + 20.0, area.width(), 26.0);
         this.channelBounds[channel] = slider;
         this.gradientStart.set(channel == 0 ? 0 : this.color.r, channel == 1 ? 0 : this.color.g, channel == 2 ? 0 : this.color.b, 255);
         this.gradientEnd.set(channel == 0 ? 255 : this.color.r, channel == 1 ? 255 : this.color.g, channel == 2 ? 255 : this.color.b, 255);
         this.gradientBar(renderer, slider, this.gradientStart, this.gradientEnd);
         double travel = slider.width() - slider.height();
         double knobX = slider.x() + slider.height() / 2.0 + travel * values[channel] / 255.0;
         double knobY = slider.y() + slider.height() / 2.0;
         double knobRadius = slider.height() / 2.0 + 2.0;
         this.knob(renderer, knobX, knobY, knobRadius, this.knobColor.set(this.color).setA(255));
         this.addHitWidget(renderer, "channel" + channel, slider, slider.height() / 2.0, null, null, null, 0);
         y += 62.0;
      }

      this.hexRowBounds = new Rect(area.x(), area.bottom() - 40.0, area.width(), 40.0);
      double hexLabelX = this.hexRowBounds.x() + 2.0;
      double hexLabelY = this.textY(renderer, this.hexRowBounds.y(), this.hexRowBounds.height(), 14.8);
      this.drawText(renderer, "Hex Color", hexLabelX, hexLabelY, 14.8, PopupScreen.LABEL);
      Rect box = new Rect(this.hexRowBounds.right() - 150.0, this.hexRowBounds.y() + 3.0, 150.0, 34.0);
      renderer.drawGlassRect(HEX_BOX, box.x(), box.y(), box.right(), box.bottom(), 8.0);
      Color border = !this.hexColorInput.isValid() ? PopupScreen.RED : (this.hexColorInput.isFocused() ? PopupScreen.ACCENT : HEX_BOX_BORDER);
      renderer.drawRoundedOutline(border, box.x(), box.y(), box.right(), box.bottom(), 8.0, 8.0, 8.0, 8.0, 1.0);
      String text = this.hexColorInput.getText();
      double textX = box.x() + 12.0;
      double textY = renderer.centerTextY(box.y(), box.height());
      renderer.drawText(text, textX, textY, PopupScreen.LABEL);
      boolean focused = this.hexColorInput.isFocused();
      if (focused && System.currentTimeMillis() / 530L % 2L == 0L) {
         int cursor = this.hexColorInput.getCursor();
         double cursorOffset = renderer.textWidth(text.substring(0, cursor));
         renderer.fillBox(textX + cursorOffset, box.y() + 8.0, textX + cursorOffset + 1.0, box.bottom() - 8.0, PopupScreen.LABEL);
      }

      this.addHitWidget(renderer, "hex", box, 8.0, null, null, null, 0);
   }

   private void renderAlphaSlider(GuiRenderer renderer, Rect area) {
      double height = area.height();
      double cell = height / 4.0;
      double radius = height / 2.0;
      renderer.drawGlassRect(CHECKER_LIGHT, area.x(), area.y(), area.right(), area.bottom(), radius);
      int columns = (int)Math.ceil((area.width() - height) / cell);

      for (int column = 0; column < columns; column++) {
         double x = area.x() + radius + column * cell;
         double cellWidth = Math.min(cell, area.right() - radius - x);

         for (int row = 0; row < 4; row++) {
            if ((column + row & 1) != 0) {
               renderer.drawGlassRect(CHECKER_DARK, x, area.y() + row * cell, x + cellWidth, area.y() + (row + 1) * cell, 0.0);
            }
         }
      }

      this.gradientStart.set(this.color).setA(0);
      this.gradientEnd.set(this.color).setA(255);
      renderer.drawGradientRoundedRect(this.gradientStart, this.gradientEnd, area.x(), area.y(), area.right(), area.bottom(), radius, radius, radius, radius);
      double travel = area.width() - height;
      this.knob(renderer, area.x() + radius + travel * this.alpha / 255.0, area.y() + radius, radius + 2.0, this.knobColor.set(this.color).setA(255));
      this.addHitWidget(renderer, "alpha", area, radius, null, null, null, 0);
   }

   private void gradientBar(GuiRenderer renderer, Rect area, Color from, Color to) {
      double radius = area.height() / 2.0;
      renderer.drawGradientRoundedRect(from, to, area.x(), area.y(), area.right(), area.bottom(), radius, radius, radius, radius);
   }

   private void knob(GuiRenderer renderer, double centerX, double centerY, double radius, Color color) {
      renderer.drawGlassCircle(KNOB_SHADOW, centerX, centerY + 1.0, radius + 1.0);
      renderer.drawGlassCircle(KNOB_RING, centerX, centerY, radius);
      renderer.drawGlassCircle(color, centerX, centerY, radius - 3.5);
   }

   private void renderPreview(GuiRenderer renderer, Rect area) {
      this.swatchColor.set(this.originalColor);
      this.previewColor.set(this.color);
      double split = Math.round((area.x() + area.width() / 2.0) * this.scale) / this.scale;
      if (this.swatchColor.a < 255 || this.previewColor.a < 255) {
         this.checkerboard(renderer, area, 14.0);
      }

      Rect original = new Rect(area.x(), area.y(), split - area.x(), area.height());
      Rect current = new Rect(split, area.y(), area.right() - split, area.height());
      renderer.drawGlassRect(this.swatchColor, original.x(), original.y(), original.right(), original.bottom(), 14.0, 0.0, 14.0, 0.0);
      renderer.drawGlassRect(this.previewColor, current.x(), current.y(), current.right(), current.bottom(), 0.0, 14.0, 0.0, 14.0);
      double originalX = original.x() + 14.0;
      double originalY = this.textY(renderer, original.bottom() - 26.0, 20.0, 12.5);
      this.drawText(renderer, "Original", originalX, originalY, 12.5, contrastLabel(this.swatchColor));
      double currentX = current.x() + 14.0;
      double currentY = this.textY(renderer, current.bottom() - 26.0, 20.0, 12.5);
      this.drawText(renderer, "New", currentX, currentY, 12.5, contrastLabel(this.previewColor));
      this.addHitWidget(renderer, "original", original, 14.0, () -> this.restoreOriginal(), null, null, 0);
   }

   private void checkerboard(GuiRenderer renderer, Rect area, double radius) {
      renderer.drawGlassRect(CHECKER_LIGHT, area.x(), area.y(), area.right(), area.bottom(), radius);
      double cell = area.height() / 4.0;
      int columns = (int)Math.ceil(area.width() / cell);

      for (int column = 0; column < columns; column++) {
         double x = area.x() + column * cell;
         double x2 = Math.min(x + cell, area.right());

         for (int row = 0; row < 4; row++) {
            if ((column + row & 1) != 0 && (row != 0 && row != 3 || !(x < area.x() + radius) && !(x2 > area.right() - radius))) {
               renderer.drawGlassRect(CHECKER_DARK, x, area.y() + row * cell, x2, area.y() + (row + 1) * cell, 0.0);
            }
         }
      }
   }

   private static Color contrastLabel(Color color) {
      return 0.2126 * color.r + 0.7152 * color.g + 0.0722 * color.b > 150.0 ? DARK_LABEL : LIGHT_LABEL;
   }

   private Color currentColor() {
      return new Color(this.color.r, this.color.g, this.color.b, this.alpha);
   }

   private void applyHsv() {
      int rgb = Color.hsbToRgb((float)(this.hue / 360.0), (float)this.saturation, (float)this.brightness);
      this.color.set(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, this.alpha);
      Color color = this.currentColor();
      this.hexColorInput.update(color);
      this.onColorChanged(color, this.hue);
   }

   private void setRgb(int red, int green, int blue) {
      float[] hsv = Color.rgbToHsv(red, green, blue, (float[])null);
      if (hsv[1] > 1.0E-4F) {
         this.hue = hsv[0] * 360.0;
      }

      this.saturation = hsv[1];
      this.brightness = hsv[2];
   }

   private void onHexColor(Color color) {
      this.setRgb(color.r, color.g, color.b);
      this.alpha = color.a;
      int rgb = Color.hsbToRgb((float)(this.hue / 360.0), (float)this.saturation, (float)this.brightness);
      this.color.set(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, this.alpha);
      Color current = this.currentColor();
      this.onColorChanged(current, this.hue);
   }

   private void restoreOriginal() {
      this.setRgb(this.originalColor.r, this.originalColor.g, this.originalColor.b);
      this.alpha = this.originalColor.a;
      this.applyHsv();
   }

   private void resetToDefault() {
      if (this.defaultColor != null) {
         this.setRgb(this.defaultColor.r, this.defaultColor.g, this.defaultColor.b);
         this.alpha = this.defaultColor.a;
         this.applyHsv();
      }
   }

   private void done() {
      if (this.hexColorInput.isFocused()) {
         this.hexColorInput.unfocus(this.currentColor());
      }

      Color color = this.currentColor();
      this.onDone(color, this.hue);
   }

   private void drag(String target, double mouseX, double mouseY) {
      switch (target) {
         case "sv":
            if (this.saturationBrightnessBounds == null) {
               return;
            }

            this.saturation = PopupScreen.clamp((mouseX - this.saturationBrightnessBounds.x()) / this.saturationBrightnessBounds.width(), 0.0, 1.0);
            this.brightness = PopupScreen.clamp(1.0 - (mouseY - this.saturationBrightnessBounds.y()) / this.saturationBrightnessBounds.height(), 0.0, 1.0);
            break;
         case "hue":
            if (this.hueBounds == null) {
               return;
            }

            double huePosition = (mouseX - this.hueBounds.x() - this.hueBounds.height() / 2.0) / (this.hueBounds.width() - this.hueBounds.height());
            this.hue = PopupScreen.clamp(huePosition, 0.0, 0.99997) * 360.0;
            break;
         case "alpha":
            if (this.alphaBounds == null) {
               return;
            }

            double alphaPosition = (mouseX - this.alphaBounds.x() - this.alphaBounds.height() / 2.0) / (this.alphaBounds.width() - this.alphaBounds.height());
            this.alpha = (int)Math.round(PopupScreen.clamp(alphaPosition, 0.0, 1.0) * 255.0);
            break;
         default:
            if (!target.startsWith("channel")) {
               return;
            }

            int channel = target.charAt(7) - '0';
            Rect slider = this.channelBounds[channel];
            if (slider == null) {
               return;
            }

            double channelPosition = (mouseX - slider.x() - slider.height() / 2.0) / (slider.width() - slider.height());
            int channelValue = (int)Math.round(PopupScreen.clamp(channelPosition, 0.0, 1.0) * 255.0);
            this.setRgb(channel == 0 ? channelValue : this.color.r, channel == 1 ? channelValue : this.color.g, channel == 2 ? channelValue : this.color.b);
      }

      this.applyHsv();
   }

   private void pickSwatch(Rect area, double mouseX, double mouseY) {
      int column = (int)Math.max(0.0, Math.min(11.0, (mouseX - area.x()) / (area.width() / 12.0)));
      int row = (int)Math.max(0.0, Math.min(9.0, (mouseY - area.y()) / (area.height() / 10.0)));
      int swatch = this.swatches[row * 12 + column];
      this.setRgb(swatch >> 16 & 0xFF, swatch >> 8 & 0xFF, swatch & 0xFF);
      this.applyHsv();
   }

   @Override
   public boolean onClick(HitWidget widget, int button, boolean doubleClick, double x, double y) {
      if (button != 0) {
         return widget != null;
      }

      boolean hexClicked = widget != null && widget.id().equals("hex");
      if (this.hexColorInput.isFocused() && !hexClicked) {
         this.hexColorInput.unfocus(this.currentColor());
      }

      if (widget == null) {
         return false;
      }

      String id = widget.id();
      if (hexClicked) {
         this.hexColorInput.focus();
         return true;
      }

      if (id.equals("grid")) {
         this.pickSwatch(widget.bounds(), x, y);
         return true;
      }

      if (!id.equals("sv") && !id.equals("hue") && !id.equals("alpha") && !id.startsWith("channel")) {
         return false;
      }

      this.dragTarget = id;
      this.drag(id, x, y);
      return true;
   }

   @Override
   public boolean mouseDragged(Click click, double offsetX, double offsetY) {
      if (this.dragTarget == null) {
         return super.mouseDragged(click, offsetX, offsetY);
      }

      double scale = SkiddyClient.minecraftClient.getWindow().getScaleFactor() / this.scale;
      double y = click.y() * scale;
      double x = click.x() * scale;
      this.drag(this.dragTarget, x, y);
      return true;
   }

   @Override
   public boolean mouseReleased(Click click) {
      this.dragTarget = null;
      return super.mouseReleased(click);
   }

   @Override
   public boolean onEscape() {
      if (this.hexColorInput.isFocused()) {
         this.hexColorInput.unfocus(this.currentColor());
         return true;
      } else {
         return false;
      }
   }

   @Override
   public boolean onKey(KeyInput keyInput, int keyCode, boolean control) {
      boolean enter = keyCode == 257 || keyCode == 335;
      if (this.hexColorInput.isFocused()) {
         if (enter) {
            this.hexColorInput.unfocus(this.currentColor());
         } else {
            this.hexColorInput.keyPressed(keyInput);
         }

         return true;
      } else {
         if (!enter || this.keyboardFocus && this.focusedId != null) {
            return false;
         }

         this.done();
         return true;
      }
   }

   @Override
   public boolean onChar(CharInput charInput) {
      return this.hexColorInput.charTyped(charInput);
   }

   private void showSliders() {
      this.tab = 2;
   }

   private void showSpectrum() {
      this.tab = 1;
   }

   private void showGrid() {
      this.tab = 0;
   }
}
