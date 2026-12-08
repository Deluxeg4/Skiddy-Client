package dev.skiddy.gui.popup;

import dev.skiddy.gui.widget.AlertField;

public class AlertDialog {
   public final String title;
   public String message = "";
   public String cancelLabel = "Cancel";
   public String confirmLabel = "OK";
   public String messageBoxText = "";
   public String displayCode;
   public boolean destructive;
   public boolean hasMessageBox;
   public boolean codeInput;
   public boolean masked;
   public int maxLength = 64;
   public String initialText = "";
   public double width = 300.0;
   public Runnable onConfirm;
   public Runnable onCancel;
   public AlertField alertField;

   public AlertDialog(String title) {
      this.title = title;
   }

   public AlertDialog message(String message) {
      this.message = message;
      return this;
   }

   public AlertDialog buttons(String cancelLabel, String confirmLabel) {
      this.cancelLabel = cancelLabel;
      this.confirmLabel = confirmLabel;
      return this;
   }

   public AlertDialog destructive() {
      this.destructive = true;
      return this;
   }

   public AlertDialog messageBox(String text, String messageBoxText, int maxLength) {
      this.hasMessageBox = true;
      this.initialText = text == null ? "" : text;
      this.messageBoxText = messageBoxText;
      this.maxLength = maxLength;
      return this;
   }

   public AlertDialog masked() {
      this.masked = true;
      return this;
   }

   public AlertDialog codeInput() {
      this.codeInput = true;
      this.maxLength = 5;
      this.width = 320.0;
      return this;
   }

   public AlertDialog field(AlertField widget, double width) {
      this.alertField = widget;
      this.width = width;
      return this;
   }

   public AlertDialog onConfirm(Runnable onConfirm) {
      this.onConfirm = onConfirm;
      return this;
   }

   public AlertDialog onCancel(Runnable onCancel) {
      this.onCancel = onCancel;
      return this;
   }

   public String getTitle() {
      return this.title;
   }
}
