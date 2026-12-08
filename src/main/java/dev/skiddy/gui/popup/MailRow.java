package dev.skiddy.gui.popup;

import dev.skiddy.mail.MailMessage;

public record MailRow(MailMessage mailMessage, String time, String preview) {
   public MailMessage getMailMessage() {
      return this.mailMessage;
   }
}
