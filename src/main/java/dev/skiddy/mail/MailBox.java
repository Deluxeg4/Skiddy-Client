package dev.skiddy.mail;

import java.util.List;

public class MailBox implements MailService {
   @Override
   public void requestMessages() {
   }

   @Override
   public void refreshIfChanged() {
   }

   @Override
   public long getVersion() {
      return 0L;
   }

   @Override
   public List<MailMessage> getMessages() {
      return List.of();
   }

   @Override
   public int getUnreadCount() {
      return 0;
   }

   @Override
   public void markRead(MailMessage message) {
   }

   @Override
   public void markAllRead() {
   }
}
