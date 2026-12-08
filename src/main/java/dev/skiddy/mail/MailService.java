package dev.skiddy.mail;

import java.util.List;

public interface MailService {
   void requestMessages();

   void refreshIfChanged();

   List<MailMessage> getMessages();

   int getUnreadCount();

   long getVersion();

   void markRead(MailMessage var1);

   void markAllRead();
}
