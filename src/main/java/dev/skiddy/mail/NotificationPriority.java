package dev.skiddy.mail;

public enum NotificationPriority {
   NORMAL,
   IMPORTANT,
   CRITICAL;

   public static NotificationPriority parse(String name) {
      if (name == null) {
         return NORMAL;
      }

      switch (name.trim().toUpperCase()) {
         case "IMPORTANT":
            return IMPORTANT;
         case "CRITICAL":
            return CRITICAL;
         default:
            return NORMAL;
      }
   }
}
