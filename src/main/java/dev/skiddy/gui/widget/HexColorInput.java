package dev.skiddy.gui.widget;

import dev.skiddy.render.color.Color;
import java.util.function.Consumer;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;

public class HexColorInput {
   private final TextField textField = new TextField("", 9);
   private final Consumer<Color> onChange;
   private boolean focused;
   private boolean valid = true;
   private int alpha = 255;

   public HexColorInput(Color color, Consumer<Color> onChange) {
      this.onChange = onChange;
      this.textField.setFocused(false);
      this.show(color);
   }

   public static String format(Color color) {
      return color.a >= 255
         ? String.format("#%02X%02X%02X", color.r, color.g, color.b)
         : String.format("#%02X%02X%02X%02X", color.r, color.g, color.b, color.a);
   }

   public String getText() {
      return this.textField.getText();
   }

   public int getCursor() {
      return Math.min(this.textField.getCursor(), this.textField.getText().length());
   }

   public boolean isFocused() {
      return this.focused;
   }

   public boolean isValid() {
      return this.valid;
   }

   public void focus() {
      this.focused = true;
      this.textField.setFocused(true);
      this.textField.moveCursorToEnd();
      this.textField.resetBlink();
   }

   public void unfocus(Color color) {
      this.focused = false;
      this.textField.setFocused(false);
      this.show(color);
   }

   public void update(Color color) {
      if (!this.focused) {
         this.show(color);
      }
   }

   private void show(Color color) {
      this.valid = true;
      this.alpha = color.a;
      this.textField.setText(format(color));
      this.textField.moveCursorToEnd();
   }

   public boolean keyPressed(KeyInput input) {
      if (!this.focused) {
         return false;
      } else {
         int keyCode = input.key();
         if (keyCode != 257 && keyCode != 335 && keyCode != 256) {
            this.textField.keyPressed(input);
            this.parse();
            return true;
         } else {
            return false;
         }
      }
   }

   public boolean charTyped(CharInput input) {
      if (!this.focused) {
         return false;
      }

      String typed = input.asString();
      if (typed.isEmpty()) {
         return true;
      }

      char c = typed.charAt(0);
      if (c != '#' && Character.digit(c, 16) < 0) {
         return true;
      }

      this.textField.charTyped(input);
      this.parse();
      return true;
   }

   private void parse() {
      Color color = this.parseColor();
      this.valid = color != null;
      if (color != null) {
         this.alpha = color.a;
         this.onChange.accept(color);
      }
   }

   public Color parseColor() {
      String text = this.textField.getText().trim();
      if (text.startsWith("#")) {
         text = text.substring(1);
      } else if (text.startsWith("0x") || text.startsWith("0X")) {
         text = text.substring(2);
      }

      if (text.isEmpty()) {
         return null;
      }

      for (int i = 0; i < text.length(); i++) {
         if (Character.digit(text.charAt(i), 16) < 0) {
            return null;
         }
      }

      switch (text.length()) {
         case 3:
            return new Color(hexDigit(text, 0) * 17, hexDigit(text, 1) * 17, hexDigit(text, 2) * 17, this.alpha);
         case 6:
            return new Color(hexByte(text, 0), hexByte(text, 2), hexByte(text, 4), this.alpha);
         case 8:
            return new Color(hexByte(text, 0), hexByte(text, 2), hexByte(text, 4), hexByte(text, 6));
         default:
            return null;
      }
   }

   private static int hexDigit(String text, int index) {
      return Character.digit(text.charAt(index), 16);
   }

   private static int hexByte(String text, int index) {
      return hexDigit(text, index) * 16 + hexDigit(text, index + 1);
   }
}
