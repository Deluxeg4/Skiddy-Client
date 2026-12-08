package dev.skiddy.gui.popup;

public class ChatMacroDraft {
   public String message;
   public int keyCode;

   public ChatMacroDraft(String message, int keyCode) {
      this.message = message == null ? "" : message;
      this.keyCode = keyCode;
   }
}
