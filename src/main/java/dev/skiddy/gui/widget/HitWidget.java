package dev.skiddy.gui.widget;

import dev.skiddy.gui.Rect;

public record HitWidget(String id, Rect bounds, double radius, Runnable action, TextField textField, Rect clip, int layer) {
   public TextField getTextField() {
      return this.textField;
   }
}
