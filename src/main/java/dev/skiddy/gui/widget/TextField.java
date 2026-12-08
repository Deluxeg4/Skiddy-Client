package dev.skiddy.gui.widget;

import dev.skiddy.SkiddyClient;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.Theme;
import dev.skiddy.render.text.TextRenderer;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.MacWindowUtil;

public class TextField {
   private String text;
   private int cursor;
   private int selectionAnchor = -1;
   private int maxLength;
   private boolean focused = true;
   private boolean password;
   private String placeholder = "";
   private Runnable listener;
   private long blinkStart = System.nanoTime();
   private double scrollX;
   private double x;
   private double y;
   private double width;
   private double height;

   public TextField(String text, int maxLength) {
      this.maxLength = Math.max(0, maxLength);
      this.text = limit(filter(text), this.maxLength);
      this.cursor = this.text.length();
   }

   public TextField() {
      this("", 200);
   }

   public void render(GuiRenderer renderer, double x, double y, double width, double height) {
      this.x = x;
      this.y = y;
      this.width = Math.max(0.0, width);
      this.height = height;
      renderer.fillRoundedRect(this.focused ? Theme.fieldHovered() : Theme.field(), x, y, x + width, y + height, 7.0);
      if (this.focused) {
         renderer.drawRoundedOutline(Theme.accent(120), x, y, x + width, y + height, 7.0, 7.0, 7.0, 7.0, 1.0);
      }

      double textY = y + (height - renderer.fontHeight()) / 2.0;
      this.drawContent(renderer, x + 9.0, textY, Math.max(0.0, width - 18.0));
   }

   public void renderText(GuiRenderer renderer, double x, double y) {
      double width = this.width > 0.0 ? this.width : 180.0;
      this.renderText(renderer, x, y, width);
   }

   public void renderText(GuiRenderer renderer, double x, double y, double width) {
      this.x = x - 9.0;
      this.y = y;
      this.width = width + 18.0;
      this.height = renderer.fontHeight();
      this.drawContent(renderer, x, y, width);
   }

   private void drawContent(GuiRenderer renderer, double x, double y, double width) {
      if (!(width <= 0.0)) {
         double cursorX = renderer.textWidth(this.displayText(this.text.substring(0, this.cursor)));
         if (cursorX - this.scrollX > width - 2.0) {
            this.scrollX = cursorX - width + 2.0;
         }

         if (cursorX - this.scrollX < 0.0) {
            this.scrollX = cursorX;
         }

         double textWidth = renderer.textWidth(this.displayText(this.text));
         this.scrollX = Math.max(0.0, Math.min(this.scrollX, Math.max(0.0, textWidth - width + 2.0)));
         boolean clip = this.scrollX > 0.0 || textWidth > width - 2.0 || this.text.isEmpty() && renderer.textWidth(this.placeholder) > width;
         if (clip) {
            renderer.pushScissorRectangle(x, y - 2.0, width, renderer.fontHeight() + 4.0);
         }

         try {
            if (this.hasSelection()) {
               int selectionStart = Math.min(this.selectionAnchor, this.cursor);
               int selectionEnd = Math.max(this.selectionAnchor, this.cursor);
               double startX = renderer.textWidth(this.displayText(this.text.substring(0, selectionStart)));
               double endX = renderer.textWidth(this.displayText(this.text.substring(0, selectionEnd)));
               renderer.fillBox(x + startX - this.scrollX, y - 1.0, x + endX - this.scrollX, y + renderer.fontHeight() + 1.0, Theme.accent(65));
            }

            if (this.text.isEmpty()) {
               renderer.drawText(this.placeholder, x, y, Theme.TEXT_MUTED);
            } else {
               renderer.drawText(this.displayText(this.text), x - this.scrollX, y, Theme.TEXT);
            }

            if (this.focused && (System.nanoTime() - this.blinkStart) / 530000000L % 2L == 0L) {
               renderer.fillBox(x + cursorX - this.scrollX, y, x + cursorX - this.scrollX + 1.0, y + renderer.fontHeight(), Theme.TEXT);
            }
         } finally {
            if (clip) {
               renderer.popScissorRectangle();
            }
         }
      }
   }

   public boolean mouseClicked(double mouseX, double mouseY) {
      TextRenderer textRenderer = TextRenderer.get();
      return this.mouseClicked(mouseX, mouseY, textRenderer);
   }

   public boolean mouseClicked(double mouseX, double mouseY, TextRenderer textRenderer) {
      boolean inside = mouseX >= this.x && mouseX < this.x + this.width && mouseY >= this.y && mouseY < this.y + this.height;
      this.focused = inside;
      if (!inside) {
         return false;
      }

      double clickX = mouseX - this.x - 9.0 + this.scrollX;
      this.cursor = 0;
      int index = 0;

      while (index < this.text.length()) {
         int next = this.text.offsetByCodePoints(index, 1);
         double before = textRenderer.getWidth(this.displayText(this.text.substring(0, index)));
         double after = textRenderer.getWidth(this.displayText(this.text.substring(0, next)));
         if (clickX < (before + after) / 2.0) {
            break;
         }

         this.cursor = next;
         index = next;
      }

      this.selectionAnchor = -1;
      this.resetBlink();
      return true;
   }

   public boolean keyPressed(KeyInput input) {
      if (!this.focused) {
         return false;
      }

      int keyCode = input.getKeycode();
      boolean shift = (input.modifiers() & 1) != 0;
      boolean control = (input.modifiers() & (MacWindowUtil.IS_MAC ? 8 : 2)) != 0;
      this.resetBlink();
      if (control && keyCode == 65) {
         this.selectionAnchor = 0;
         this.cursor = this.text.length();
         return true;
      }

      if (!control || keyCode != 67 && keyCode != 88) {
         if (control && keyCode == 86) {
            this.insert(SkiddyClient.minecraftClient.keyboard.getClipboard());
            return true;
         }

         if (keyCode != 259 && keyCode != 261) {
            if (keyCode != 263 && keyCode != 262 && keyCode != 268 && keyCode != 269) {
               return false;
            }

            int cursor = this.cursor;
            if (keyCode == 268) {
               cursor = 0;
            } else if (keyCode == 269) {
               cursor = this.text.length();
            } else if (!shift && this.hasSelection()) {
               cursor = keyCode == 263 ? Math.min(this.selectionAnchor, this.cursor) : Math.max(this.selectionAnchor, this.cursor);
            } else if (keyCode == 263) {
               if (cursor > 0) {
                  cursor = control ? this.previousWordStart(cursor) : this.text.offsetByCodePoints(cursor, -1);
               }
            } else if (cursor < this.text.length()) {
               cursor = control ? this.nextWordEnd(cursor) : this.text.offsetByCodePoints(cursor, 1);
            }

            if (shift) {
               if (this.selectionAnchor < 0) {
                  this.selectionAnchor = this.cursor;
               }
            } else {
               this.selectionAnchor = -1;
            }

            this.cursor = cursor;
            return true;
         } else {
            if (this.hasSelection()) {
               this.insert("");
               return true;
            }

            if (keyCode == 259 && this.cursor > 0) {
               this.selectionAnchor = control ? this.previousWordStart(this.cursor) : this.text.offsetByCodePoints(this.cursor, -1);
               this.insert("");
            } else if (keyCode == 261 && this.cursor < this.text.length()) {
               this.selectionAnchor = control ? this.nextWordEnd(this.cursor) : this.text.offsetByCodePoints(this.cursor, 1);
               this.insert("");
            }

            return true;
         }
      } else {
         if (this.hasSelection()) {
            int end = Math.max(this.selectionAnchor, this.cursor);
            int start = Math.min(this.selectionAnchor, this.cursor);
            SkiddyClient.minecraftClient.keyboard.setClipboard(this.text.substring(start, end));
            if (keyCode == 88) {
               this.insert("");
            }
         }

         return true;
      }
   }

   public boolean charTyped(CharInput charInput) {
      if (!this.focused) {
         return false;
      }

      this.insert(charInput.asString());
      return true;
   }

   private void insert(String text) {
      int start = this.hasSelection() ? Math.min(this.selectionAnchor, this.cursor) : this.cursor;
      int end = this.hasSelection() ? Math.max(this.selectionAnchor, this.cursor) : this.cursor;
      int room = Math.max(0, this.maxLength - (this.text.length() - (end - start)));
      String inserted = limit(filter(text), room);
      String newText = this.text.substring(0, start) + inserted + this.text.substring(end);
      this.cursor = start + inserted.length();
      this.selectionAnchor = -1;
      this.resetBlink();
      if (!newText.equals(this.text)) {
         this.text = newText;
         this.fireChanged();
      }
   }

   private boolean hasSelection() {
      return this.selectionAnchor >= 0 && this.selectionAnchor != this.cursor;
   }

   private int previousWordStart(int index) {
      while (index > 0 && !Character.isLetterOrDigit(this.text.codePointBefore(index))) {
         index = this.text.offsetByCodePoints(index, -1);
      }

      while (index > 0 && Character.isLetterOrDigit(this.text.codePointBefore(index))) {
         index = this.text.offsetByCodePoints(index, -1);
      }

      return index;
   }

   private int nextWordEnd(int index) {
      while (index < this.text.length() && !Character.isLetterOrDigit(this.text.codePointAt(index))) {
         index = this.text.offsetByCodePoints(index, 1);
      }

      while (index < this.text.length() && Character.isLetterOrDigit(this.text.codePointAt(index))) {
         index = this.text.offsetByCodePoints(index, 1);
      }

      return index;
   }

   private static String filter(String text) {
      if (text == null) {
         return "";
      }

      StringBuilder filtered = new StringBuilder();
      text.codePoints().filter(codePoint -> isAllowed(codePoint)).forEach(filtered::appendCodePoint);
      return filtered.toString();
   }

   private static String limit(String text, int maxLength) {
      int length = Math.min(text.length(), Math.max(0, maxLength));
      if (length > 0 && length < text.length() && Character.isHighSurrogate(text.charAt(length - 1))) {
         length--;
      }

      return text.substring(0, length);
   }

   public void resetBlink() {
      this.blinkStart = System.nanoTime();
   }

   private void fireChanged() {
      if (this.listener != null) {
         this.listener.run();
      }
   }

   public String getText() {
      return this.text;
   }

   public void setText(String text) {
      this.text = limit(filter(text), this.maxLength);
      this.cursor = Math.min(this.cursor, this.text.length());
      if (this.cursor > 0 && this.cursor < this.text.length() && Character.isLowSurrogate(this.text.charAt(this.cursor))) {
         this.cursor--;
      }

      this.selectionAnchor = -1;
   }

   public int getCursor() {
      return this.cursor;
   }

   public void moveCursorToEnd() {
      this.cursor = this.text.length();
      this.selectionAnchor = -1;
   }

   public boolean isFocused() {
      return this.focused;
   }

   public void setFocused(boolean focused) {
      this.focused = focused;
      this.resetBlink();
   }

   public void setPassword(boolean password) {
      this.password = password;
   }

   private String displayText(String text) {
      return this.password ? "•".repeat(text.codePointCount(0, text.length())) : text;
   }

   public void setPlaceholder(String placeholder) {
      this.placeholder = placeholder == null ? "" : placeholder;
   }

   public void setMaxLength(int maxLength) {
      this.maxLength = Math.max(0, maxLength);
      this.setText(this.text);
   }

   public void setListener(Runnable listener) {
      this.listener = listener;
   }

   public void clear() {
      this.text = "";
      this.cursor = 0;
      this.selectionAnchor = -1;
      this.scrollX = 0.0;
      this.fireChanged();
   }

   private static boolean isAllowed(int codePoint) {
      if (Character.isISOControl(codePoint)) {
         return false;
      } else {
         return codePoint < 55296 ? true : codePoint > 57343;
      }
   }
}
