package dev.skiddy.mail;

public class MailMessage {
   private final String id;
   private final String title;
   private final String text;
   private final long time;
   private final NotificationPriority notificationPriority;
   private volatile boolean read;

   public MailMessage(String id, String title, String text, long time, NotificationPriority notificationPriority, boolean read) {
      this.id = id;
      this.title = title;
      this.text = text;
      this.time = time;
      this.notificationPriority = notificationPriority;
      this.read = read;
   }

   public String getId() {
      return this.id;
   }

   public String getTitle() {
      return this.title;
   }

   public String getText() {
      return this.text;
   }

   public long getTime() {
      return this.time;
   }

   public NotificationPriority getNotificationPriority() {
      return this.notificationPriority;
   }

   public boolean isRead() {
      return this.read;
   }
}
