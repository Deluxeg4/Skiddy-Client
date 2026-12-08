package dev.skiddy.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.skiddy.SkiddyClient;
import dev.skiddy.render.GlobalScissorState;
import dev.skiddy.render.Renderer2D;
import dev.skiddy.render.Renderer3D;
import dev.skiddy.render.VertexBatch;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.svg.SvgIconBaker;
import dev.skiddy.render.text.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import org.joml.Matrix3x2fStack;

public class GuiRenderer {
   public static final GuiRenderer INSTANCE = new GuiRenderer();
   private final ClipRect[] scissorStack = newScissorStack();
   private final double[] alphaStack = new double[16];
   private final ItemRenderEntry[] deferredDraws = newDeferredDraws();
   private final Color[] scratchColors = newScratchColors();
   private int scissorDepth;
   private int alphaDepth;
   private int deferredCount;
   private int scratchIndex;
   private DrawContext context;
   private double alpha = 1.0;
   private boolean scissorPushed;
   private boolean active;
   private TextRenderer textRenderer;
   private int queuedTextCount;
   private double queuedTextMinX;
   private double queuedTextMinY;
   private double queuedTextMaxX;
   private double queuedTextMaxY;
   private final double[] queuedTextBounds = new double[384];
   private boolean shapesPending;

   public static void drawItem(DrawContext context, ItemStack stack, int x, int y) {
      drawItem(context, stack, x, y, 1.0F, true);
   }

   public static void drawItem(DrawContext context, ItemStack stack, int x, int y, float scale, boolean compensateGuiScale) {
      if (stack != null && !stack.isEmpty()) {
         Matrix3x2fStack matrices = context.getMatrices();
         matrices.pushMatrix();
         if (compensateGuiScale) {
            float guiScale = (float)GuiScale.pixelScale() / SkiddyClient.minecraftClient.getWindow().getScaleFactor();
            matrices.scale(guiScale);
         }

         matrices.scale(scale, scale);
         context.drawItem(stack, (int)(x / scale), (int)(y / scale));
         matrices.popMatrix();
      }
   }

   public static void drawItemCentered(DrawContext context, ItemStack stack, int x, int y, int size, float scale) {
      if (stack != null && !stack.isEmpty()) {
         int scaledSize = (int)(16.0F * scale);
         int offsetX = (size - scaledSize) / 2;
         int offsetY = (size - scaledSize) / 2;
         drawItem(context, stack, x + offsetX, y + offsetY, scale, true);
      }
   }

   public void begin(DrawContext context) {
      this.begin(context, 1.0);
   }

   public void begin(DrawContext context, double scale) {
      this.begin(context, scale, null);
   }

   public void begin(DrawContext context, double renderScale, TextRenderer textRenderer) {
      if (this.active) {
         throw new IllegalStateException("GuiRenderer.begin() called while already active");
      }

      if (Double.isFinite(renderScale) && !(renderScale <= 0.0)) {
         this.context = context;
         this.active = true;
         this.alpha = 1.0;
         this.alphaDepth = 0;
         this.scissorDepth = 0;
         this.scissorPushed = false;
         this.deferredCount = 0;
         this.queuedTextCount = 0;
         this.shapesPending = false;
         this.textRenderer = textRenderer;
         GuiScale.setRenderScale(renderScale);
         Renderer3D.useFramebufferProjection();
         this.text().setAlpha(1.0);
         Renderer2D.COLORED.setAlpha(1.0);
         this.text().begin();
         Renderer2D.COLORED.beginBatch();
      } else {
         throw new IllegalArgumentException("Invalid render scale");
      }
   }

   private TextRenderer text() {
      return this.textRenderer == null ? TextRenderer.get() : this.textRenderer;
   }

   public void end() {
      if (!this.active) {
         throw new IllegalStateException("GuiRenderer is not active");
      }

      try {
         while (this.scissorDepth > 0) {
            this.popScissorRectangle();
         }

         Renderer2D.COLORED.endBatch();
         Renderer2D.COLORED.flush();

         for (int i = 0; i < this.deferredCount; i++) {
            this.deferredDraws[i].flush();
         }
      } finally {
         TextRenderer text = this.text();

         try {
            if (text.isBuilding()) {
               text.end();
            }
         } finally {
            this.releaseScissor();
            this.scissorDepth = 0;
            this.alphaDepth = 0;
            this.deferredCount = 0;
            Renderer2D.COLORED.setAlpha(1.0);
            text.setAlpha(1.0);
            GuiScale.resetRenderScale();
            Renderer3D.useScaledProjection();
            this.context = null;
            this.active = false;
            this.textRenderer = null;
            this.alpha = 1.0;
         }
      }
   }

   public void drawGlassPanel(double x1, double y1, double x2, double y2, double radius, Color color, double opacity) {
      TextRenderer text = this.textRenderer != null ? this.textRenderer : TextRenderer.get();
      Renderer2D.COLORED.flush();
      this.flushBatches(text);

      try {
         GlassRenderer.drawPanel(x1, y1, x2, y2, radius, color, opacity * this.alpha);
      } finally {
         text.begin();
      }
   }

   public void drawShadowRect(double x1, double y1, double x2, double y2, double radius, Color color) {
      if (this.queuedTextCount > 0 && this.overlapsQueuedText(x1 - 2.0, y1 - 2.0, x2 + 2.0, y2 + 2.0)) {
         TextRenderer text = this.text();
         this.flushBatches(text);
         text.begin();
      }

      PanelRenderer.drawGlass(x1, y1, x2, y2, radius, color, this.alpha);
   }

   public void drawGlass(double x1, double y1, double x2, double y2, double radius, Color color, boolean blur) {
      TextRenderer text = this.textRenderer != null ? this.textRenderer : TextRenderer.get();
      Renderer2D.COLORED.flush();
      this.flushBatches(text);

      try {
         GlassRenderer.drawGlass(x1, y1, x2, y2, radius, color, blur, 0.8, this.alpha);
      } finally {
         text.begin();
      }
   }

   public void drawGlassRect(Color color, double x1, double y1, double x2, double y2, double radius) {
      this.beforeShape(x1, y1, x2, y2);
      GlassRenderer.drawGlass(x1, y1, x2, y2, radius, color, false, 0.0, this.alpha);
   }

   public void drawGlassRect(
      Color color, double x1, double y1, double x2, double y2, double radiusTopLeft, double radiusTopRight, double radiusBottomLeft, double radiusBottomRight
   ) {
      this.beforeShape(x1, y1, x2, y2);
      GlassRenderer.drawGlass(x1, y1, x2, y2, radiusTopLeft, radiusTopRight, radiusBottomLeft, radiusBottomRight, color, false, 0.0, this.alpha);
   }

   public void drawGradientRoundedRect(
      Color colorStart,
      Color colorEnd,
      double x1,
      double y1,
      double x2,
      double y2,
      double radiusTopLeft,
      double radiusTopRight,
      double radiusBottomLeft,
      double radiusBottomRight
   ) {
      if (!Renderer2D.COLORED.isBatching()) {
         this.drawGlassRect(colorStart, x1, y1, x2, y2, radiusTopLeft, radiusTopRight, radiusBottomLeft, radiusBottomRight);
      } else if (!(x2 <= x1) && !(y2 <= y1) && !(this.alpha <= 0.0)) {
         double maxRadius = Math.min(x2 - x1, y2 - y1) / 2.0;
         this.beforeShape(x1, y1, x2, y2);
         float alphaValue = (float)this.alpha;
         double pixel = 1.0 / GuiScale.pixelScale();
         VertexBatch.fillGradientRoundedRect(
            x1,
            y1,
            x2,
            y2,
            Math.min(radiusTopLeft, maxRadius),
            Math.min(radiusTopRight, maxRadius),
            Math.min(radiusBottomLeft, maxRadius),
            Math.min(radiusBottomRight, maxRadius),
            pixel,
            colorStart,
            colorEnd,
            alphaValue
         );
      }
   }

   public void drawRoundedOutline(Color color, double x1, double y1, double x2, double y2, double radius, double lineWidth) {
      if (!Renderer2D.COLORED.isBatching()) {
         this.drawRoundedOutline(color, x1, y1, x2, y2, radius, radius, radius, radius, lineWidth);
      } else if (!(x2 <= x1) && !(y2 <= y1) && !(lineWidth <= 0.0) && !(this.alpha <= 0.0)) {
         double clampedRadius = Math.min(radius, Math.min(x2 - x1, y2 - y1) / 2.0);
         this.beforeShape(x1, y1, x2, y2);
         VertexBatch.drawRoundedOutline(
            x1, y1, x2, y2, clampedRadius, clampedRadius, clampedRadius, clampedRadius, 1.0 / GuiScale.pixelScale(), color, (float)this.alpha, lineWidth
         );
      }
   }

   private void beforeShape(double x1, double y1, double x2, double y2) {
      if (this.queuedTextCount > 0) {
         double pixel = 1.0 / GuiScale.pixelScale();
         if (this.overlapsQueuedText(x1 - pixel, y1 - pixel, x2 + pixel, y2 + pixel)) {
            TextRenderer text = this.textRenderer == null ? TextRenderer.get() : this.textRenderer;
            this.flushBatches(text);
            text.begin();
         } else {
            this.shapesPending = true;
         }
      }
   }

   private void flushBatches(TextRenderer text) {
      Renderer2D.COLORED.flush();
      text.end();
      this.queuedTextCount = 0;
      this.shapesPending = false;
   }

   private void recordText(double x1, double y1, double x2, double y2) {
      if (this.queuedTextCount < 96) {
         int index = this.queuedTextCount * 4;
         this.queuedTextBounds[index] = x1;
         this.queuedTextBounds[index + 1] = y1;
         this.queuedTextBounds[index + 2] = x2;
         this.queuedTextBounds[index + 3] = y2;
      }

      int previous = this.queuedTextCount++;
      if (previous == 0) {
         this.queuedTextMinX = x1;
         this.queuedTextMinY = y1;
         this.queuedTextMaxX = x2;
         this.queuedTextMaxY = y2;
      } else {
         if (x1 < this.queuedTextMinX) {
            this.queuedTextMinX = x1;
         }

         if (y1 < this.queuedTextMinY) {
            this.queuedTextMinY = y1;
         }

         if (x2 > this.queuedTextMaxX) {
            this.queuedTextMaxX = x2;
         }

         if (y2 > this.queuedTextMaxY) {
            this.queuedTextMaxY = y2;
         }
      }
   }

   private boolean overlapsQueuedText(double x1, double y1, double x2, double y2) {
      if (x2 < x1) {
         double swap = x1;
         x1 = x2;
         x2 = swap;
      }

      if (y2 < y1) {
         double swap = y1;
         y1 = y2;
         y2 = swap;
      }

      if (this.queuedTextCount != 0 && !(x2 < this.queuedTextMinX) && !(x1 > this.queuedTextMaxX) && !(y2 < this.queuedTextMinY)) {
         if (y1 > this.queuedTextMaxY) {
            return false;
         }

         if (this.queuedTextCount > 96) {
            return true;
         }

         for (int i = 0; i < this.queuedTextCount * 4; i += 4) {
            if (!(x2 < this.queuedTextBounds[i])
               && !(x1 > this.queuedTextBounds[i + 2])
               && !(y2 < this.queuedTextBounds[i + 1])
               && !(y1 > this.queuedTextBounds[i + 3])) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private void flushTextOverlapping(double x1, double y1, double x2, double y2) {
      if (this.shapesPending) {
         if (this.overlapsQueuedText(x1, y1, x2, y2)) {
            TextRenderer text = this.textRenderer == null ? TextRenderer.get() : this.textRenderer;
            this.flushBatches(text);
            text.begin();
         }
      }
   }

   public void drawGlassCircle(Color color, double centerX, double centerY, double radius) {
      this.drawGlassRect(color, centerX - radius, centerY - radius, centerX + radius, centerY + radius, radius);
   }

   public double centerTextY(double y, double height, double scale) {
      TextRenderer text = this.textRenderer == null ? TextRenderer.get() : this.textRenderer;
      return y + height / 2.0 - text.centerOffset(scale);
   }

   public double centerTextY(double y, double height) {
      return this.centerTextY(y, height, 1.0);
   }

   public double drawText(String text, double x, double y, Color color, double scale) {
      return this.drawText(text, x, y, color, false, scale);
   }

   public double drawText(String label, double x, double y, Color color, boolean shadow, double scale) {
      TextRenderer text = this.textRenderer == null ? TextRenderer.get() : this.textRenderer;
      Color drawColor = this.withAlpha(color);
      double endX = text.draw(label, x, y, drawColor, shadow, scale);
      this.recordText(x, y, endX, y + text.getHeight(shadow, scale));
      return endX;
   }

   public double textWidth(String label, double scale) {
      TextRenderer text = this.textRenderer == null ? TextRenderer.get() : this.textRenderer;
      return text.getWidth(label, false, scale);
   }

   public void drawSaturationBrightness(double x, double y, double width, double height, double hue) {
      this.flushTextOverlapping(x, y, x + width, y + height);
      Color hueColor = hsbColor(hue, 1.0, 1.0, this.nextScratchColor());
      this.fillGradient(x, y, width, height, Color.WHITE, hueColor, hueColor, Color.WHITE);
      Color transparent = this.nextScratchColor().set(0, 0, 0, 0);
      Color black = this.nextScratchColor().set(0, 0, 0, 255);
      this.fillGradient(x, y, width, height, transparent, transparent, black, black);
   }

   public void drawHueBar(double x, double y, double width, double height) {
      this.flushTextOverlapping(x, y, x + width, y + height);

      for (int i = 0; i < 6; i++) {
         Color top = hsbColor(i * 60, 1.0, 1.0, this.nextScratchColor());
         Color bottom = hsbColor((i + 1) * 60, 1.0, 1.0, this.nextScratchColor());
         this.fillGradient(x, y + height * i / 6.0, width, height / 6.0, top, top, bottom, bottom);
      }
   }

   public DrawContext getContext() {
      return this.context;
   }

   public void pushAlphaStack(double factor) {
      if (this.alphaDepth >= this.alphaStack.length) {
         throw new IllegalStateException("GuiRenderer alpha stack overflow");
      }

      int index = this.alphaDepth++;
      this.alphaStack[index] = this.alpha;
      this.setAlpha(this.alpha * factor);
   }

   public void popAlphaStack() {
      if (this.alphaDepth == 0) {
         this.setAlpha(1.0);
      } else {
         this.alphaDepth--;
         this.setAlpha(this.alphaStack[this.alphaDepth]);
      }
   }

   public double getAlpha() {
      return this.alpha;
   }

   public void setAlpha(double alpha) {
      this.alpha = Math.max(0.0, Math.min(1.0, alpha));
      Renderer2D.COLORED.setAlpha(1.0);
      this.text().setAlpha(1.0);
   }

   public void pushScissorRectangle(double x, double y, double width, double height) {
      if (this.scissorDepth > 0) {
         ClipRect parent = this.scissorStack[this.scissorDepth - 1];
         double parentRight = parent.x + parent.width;
         double parentBottom = parent.y + parent.height;
         double right = x + width;
         double bottom = y + height;
         x = Math.max(x, parent.x);
         y = Math.max(y, parent.y);
         double clippedRight = Math.min(right, parentRight);
         double clippedBottom = Math.min(bottom, parentBottom);
         width = Math.max(0.0, clippedRight - x);
         height = Math.max(0.0, clippedBottom - y);
      }

      TextRenderer text = this.textRenderer == null ? TextRenderer.get() : this.textRenderer;
      Renderer2D.COLORED.flush();
      this.flushBatches(text);
      if (this.scissorDepth >= this.scissorStack.length) {
         throw new IllegalStateException("GuiRenderer scissor stack overflow");
      }

      int index = this.scissorDepth++;
      ClipRect clip = this.scissorStack[index].set(x, y, width, height);
      this.applyScissorRectangle(clip);
      text.begin();
   }

   public void popScissorRectangle() {
      if (this.scissorDepth != 0) {
         TextRenderer text = this.textRenderer == null ? TextRenderer.get() : this.textRenderer;
         Renderer2D.COLORED.flush();
         this.flushBatches(text);
         this.scissorDepth--;
         if (this.scissorDepth == 0) {
            this.releaseScissor();
         } else {
            this.applyScissorRectangle(this.scissorStack[this.scissorDepth - 1]);
         }

         text.begin();
      }
   }

   private void applyScissorRectangle(ClipRect clip) {
      int framebufferHeight = SkiddyClient.minecraftClient.getWindow().getFramebufferHeight();
      double scale = GuiScale.pixelScale();
      int left = (int)Math.floor(clip.x * scale);
      int bottom = framebufferHeight - (int)Math.ceil((clip.y + clip.height) * scale);
      int width = Math.max(0, (int)Math.ceil((clip.x + clip.width) * scale) - left);
      int height = Math.max(0, (int)Math.ceil((clip.y + clip.height) * scale) - (int)Math.floor(clip.y * scale));
      GlobalScissorState scissorState = (GlobalScissorState)RenderSystem.getDevice();
      if (this.scissorPushed) {
         scissorState.popGlobalScissor();
      }

      scissorState.pushGlobalScissor(left, bottom, width, height);
      this.scissorPushed = true;
   }

   private void releaseScissor() {
      if (this.scissorPushed) {
         ((GlobalScissorState)RenderSystem.getDevice()).popGlobalScissor();
         this.scissorPushed = false;
      }
   }

   public void fillRect(double x, double y, double width, double height, Color color) {
      Color drawColor = this.withAlpha(color);
      if (drawColor.a != 0) {
         this.flushTextOverlapping(x, y, x + width, y + height);
         Renderer2D.COLORED.rect(x, y, width, height, drawColor);
      }
   }

   public void fillGradient(double x, double y, double width, double height, Color topLeft, Color topRight, Color bottomRight, Color bottomLeft) {
      this.flushTextOverlapping(x, y, x + width, y + height);
      Color color4 = this.withAlpha(bottomLeft);
      Color color3 = this.withAlpha(bottomRight);
      Color color2 = this.withAlpha(topRight);
      Color color1 = this.withAlpha(topLeft);
      Renderer2D.COLORED.gradientRect(x, y, width, height, color1, color2, color3, color4);
   }

   public void fillRoundedRect(Color color, double x1, double y1, double x2, double y2, double radius) {
      this.flushTextOverlapping(x1, y1, x2, y2);
      Renderer2D.fillRoundedRect(this.withAlpha(color), x1, y1, x2, y2, radius);
   }

   public void fillRoundedRect(
      Color color, double x1, double y1, double x2, double y2, double radiusTopLeft, double radiusTopRight, double radiusBottomRight, double radiusBottomLeft
   ) {
      this.flushTextOverlapping(x1, y1, x2, y2);
      Renderer2D.fillRoundedRect(this.withAlpha(color), x1, y1, x2, y2, radiusTopLeft, radiusTopRight, radiusBottomRight, radiusBottomLeft);
   }

   public void fillRoundedRect(int argb, double x1, double y1, double x2, double y2, double radius) {
      this.flushTextOverlapping(x1, y1, x2, y2);
      Renderer2D.fillRoundedRect(this.withAlpha(argb), x1, y1, x2, y2, radius, radius, radius, radius);
   }

   public void fillRoundedRect(
      int argb, double x1, double y1, double x2, double y2, double radiusTopLeft, double radiusTopRight, double radiusBottomRight, double radiusBottomLeft
   ) {
      this.flushTextOverlapping(x1, y1, x2, y2);
      Renderer2D.fillRoundedRect(this.withAlpha(argb), x1, y1, x2, y2, radiusTopLeft, radiusTopRight, radiusBottomRight, radiusBottomLeft);
   }

   public void drawRoundedOutline(
      Color color,
      double x1,
      double y1,
      double x2,
      double y2,
      double radiusTopLeft,
      double radiusTopRight,
      double radiusBottomRight,
      double radiusBottomLeft,
      double lineWidth
   ) {
      this.flushTextOverlapping(x1, y1, x2, y2);
      Renderer2D.drawRoundedOutline(this.withAlpha(color), x1, y1, x2, y2, radiusTopLeft, radiusTopRight, radiusBottomRight, radiusBottomLeft, lineWidth);
   }

   public void fillCircle(Color color, double centerX, double centerY, double radius) {
      this.flushTextOverlapping(centerX - radius, centerY - radius, centerX + radius, centerY + radius);
      Renderer2D.fillCircle(this.withAlpha(color), centerX, centerY, radius);
   }

   public void fillCircle(int argb, double centerX, double centerY, double radius) {
      this.flushTextOverlapping(centerX - radius, centerY - radius, centerX + radius, centerY + radius);
      Renderer2D.fillCircle(this.withAlpha(argb), centerX, centerY, radius);
   }

   public void fillBox(double x1, double y1, double x2, double y2, Color color) {
      this.flushTextOverlapping(x1, y1, x2, y2);
      Renderer2D.fillBox(x1, y1, x2, y2, this.withAlpha(color));
   }

   public void fillBox(double x1, double y1, double x2, double y2, int argb) {
      this.flushTextOverlapping(x1, y1, x2, y2);
      Renderer2D.fillBox(x1, y1, x2, y2, this.withAlpha(argb));
   }

   public void drawLine(double x1, double y1, double x2, double y2, Color color) {
      this.flushTextOverlapping(x1, y1, x2, y2);
      Renderer2D.COLORED.line(x1, y1, x2, y2, this.withAlpha(color));
   }

   public void drawRectOutline(double x, double y, double width, double height, Color color) {
      this.flushTextOverlapping(x, y, x + width, y + height);
      Color drawColor = this.withAlpha(color);
      Renderer2D.COLORED.rectOutline(x, y, width, height, drawColor);
   }

   public void fillTriangle(double x1, double y1, double x2, double y2, double x3, double y3, Color color) {
      this.flushTextOverlapping(Math.min(x1, Math.min(x2, x3)), Math.min(y1, Math.min(y2, y3)), Math.max(x1, Math.max(x2, x3)), Math.max(y1, Math.max(y2, y3)));
      Renderer2D.COLORED.triangle(x1, y1, x2, y2, x3, y3, this.withAlpha(color));
   }

   public double drawText(String label, double x, double y, Color color, boolean shadow) {
      TextRenderer text = this.textRenderer != null ? this.textRenderer : TextRenderer.get();
      Color drawColor = this.withAlpha(color);
      double endX = text.draw(label, x, y, drawColor, shadow);
      this.recordText(x, y, endX, y + text.getHeight(shadow));
      return endX;
   }

   public double drawText(String label, double x, double y, Color color) {
      return this.drawText(label, x, y, color, false);
   }

   public double textWidth(String label) {
      TextRenderer text = this.textRenderer != null ? this.textRenderer : TextRenderer.get();
      return text.getWidth(label);
   }

   public double fontHeight() {
      TextRenderer text = this.textRenderer != null ? this.textRenderer : TextRenderer.get();
      return text.getHeight();
   }

   public double textHeight(double scale) {
      TextRenderer text = this.textRenderer != null ? this.textRenderer : TextRenderer.get();
      return text.getHeight(false, scale);
   }

   public String trimText(String text, double maxWidth) {
      if (text == null) {
         return "";
      }

      if (maxWidth <= 0.0) {
         return "";
      }

      if (this.textWidth(text) <= maxWidth) {
         return text;
      }

      double dotsWidth = this.textWidth("..");
      if (dotsWidth > maxWidth) {
         return "";
      }

      int end = text.length();

      while (end > 0 && this.textWidth(text.substring(0, end)) + dotsWidth > maxWidth) {
         end = text.offsetByCodePoints(end, -1);
      }

      return text.substring(0, end) + "..";
   }

   public void drawIcon(String icon, double x, double y, double size, Color color) {
      double roundedX = Math.round(x);
      double roundedY = Math.round(y);
      if (SvgIconBaker.isReady(icon)) {
         ItemRenderEntry draw = this.nextDeferredDraw();
         if (this.clipDeferred(draw, roundedX, roundedY, size, size)) {
            draw.setIcon(icon, roundedX, roundedY, size, this.withAlpha(color));
         }
      }
   }

   public void drawItem(ItemStack stack, int x, int y) {
      this.drawItem(stack, x, y, 1.0F, true);
   }

   public void drawItem(ItemStack stack, int x, int y, float scale, boolean flag) {
      this.queueItem(stack, x, y, 16.0F * scale, scale, flag, false);
   }

   public void drawItemCentered(ItemStack stack, int x, int y, int size, float scale) {
      this.queueItem(stack, x, y, size, scale, true, true);
   }

   private void queueItem(ItemStack stack, int x, int y, double size, float scale, boolean flag, boolean centered) {
      ItemRenderEntry draw = this.nextDeferredDraw();
      if (this.clipDeferred(draw, x, y, size, size)) {
         draw.setItem(this.context, stack, x, y, (int)size, scale, flag, centered);
      }
   }

   private boolean clipDeferred(ItemRenderEntry draw, double x, double y, double width, double height) {
      if (this.scissorDepth == 0) {
         draw.setClip(false, 0.0, 0.0, 0.0, 0.0);
         return true;
      } else {
         ClipRect clip = this.scissorStack[this.scissorDepth - 1];
         if (x + width <= clip.x || x >= clip.x + clip.width || y + height <= clip.y || y >= clip.y + clip.height) {
            this.deferredCount--;
            return false;
         } else if (x >= clip.x && y >= clip.y && x + width <= clip.x + clip.width && y + height <= clip.y + clip.height) {
            draw.setClip(false, 0.0, 0.0, 0.0, 0.0);
            return true;
         } else {
            draw.setClip(true, clip.x, clip.y, clip.width, clip.height);
            return true;
         }
      }
   }

   private Color withAlpha(Color color) {
      return this.alpha >= 1.0 ? color : this.nextScratchColor().set(color.r, color.g, color.b, (int)(color.a * this.alpha));
   }

   private int withAlpha(int argb) {
      return this.alpha >= 1.0 ? argb : argb & 16777215 | (int)((argb >>> 24 & 0xFF) * this.alpha) << 24;
   }

   private Color nextScratchColor() {
      Color color = this.scratchColors[this.scratchIndex];
      this.scratchIndex = this.scratchIndex + 1 & 15;
      return color;
   }

   private ItemRenderEntry nextDeferredDraw() {
      if (this.deferredCount >= this.deferredDraws.length) {
         throw new IllegalStateException("GuiRenderer deferred draw overflow");
      }

      int index = this.deferredCount++;
      return this.deferredDraws[index];
   }

   private static Color hsbColor(double hue, double saturation, double brightness, Color target) {
      int rgb = Color.hsbToRgb((float)(hue / 360.0), (float)saturation, (float)brightness);
      return target.set(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, 255);
   }

   private static ClipRect[] newScissorStack() {
      ClipRect[] clips = new ClipRect[16];

      for (int i = 0; i < clips.length; i++) {
         clips[i] = new ClipRect();
      }

      return clips;
   }

   private static ItemRenderEntry[] newDeferredDraws() {
      ItemRenderEntry[] draws = new ItemRenderEntry[1024];

      for (int i = 0; i < draws.length; i++) {
         draws[i] = new ItemRenderEntry();
      }

      return draws;
   }

   private static Color[] newScratchColors() {
      Color[] colors = new Color[16];

      for (int i = 0; i < colors.length; i++) {
         colors[i] = new Color();
      }

      return colors;
   }
}
