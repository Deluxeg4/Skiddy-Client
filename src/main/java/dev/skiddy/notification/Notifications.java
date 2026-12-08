package dev.skiddy.notification;

import dev.skiddy.SkiddyClient;
import dev.skiddy.module.impl.HUD;
import net.minecraft.item.ItemStack;

public class Notifications {
   private Notifications() {
   }

   public static void show(NotificationType type, String title, String description) {
      show(type, title, description, null);
   }

   public static void send(NotificationType type, String title, String description, ItemStack icon) {
      show(type, title, description, icon);
   }

   public static void show(NotificationType type, String title, String description, ItemStack icon) {
      ItemStack shownIcon = icon != null && !icon.isEmpty() ? icon : type.getIcon();
      if (!showToast(type, title, description, shownIcon)) {
         ToastBuilder builder = new ToastBuilder(title);
         if (description != null && !description.isEmpty()) {
            builder.description(description);
         }

         if (shownIcon != null && !shownIcon.isEmpty()) {
            builder.icon(shownIcon.getItem());
         }

         builder.duration(2500L);
         if (SkiddyClient.minecraftClient != null && SkiddyClient.minecraftClient.getToastManager() != null) {
            SkiddyClient.minecraftClient.getToastManager().add(builder.build());
         }
      }
   }

   public static boolean showToast(NotificationType type, String title, String description, ItemStack icon) {
      HUD hud = null;
      if (SkiddyClient.skiddyClient != null && SkiddyClient.skiddyClient.getModuleManager() != null) {
         hud = (HUD)SkiddyClient.skiddyClient.getModuleManager().getModule(HUD.class);
      }

      if (hud != null && hud.isEnabled()) {
         ItemStack shownIcon = icon != null && !icon.isEmpty() ? icon : type.getIcon();
         hud.notify(type, title, description, shownIcon);
         return true;
      } else {
         return false;
      }
   }

   public static boolean showToastOnly(NotificationType type, String title, String description, ItemStack icon) {
      HUD hud = null;
      if (SkiddyClient.skiddyClient != null && SkiddyClient.skiddyClient.getModuleManager() != null) {
         hud = (HUD)SkiddyClient.skiddyClient.getModuleManager().getModule(HUD.class);
      }

      if (hud == null) {
         return false;
      }

      ItemStack shownIcon = icon != null && !icon.isEmpty() ? icon : type.getIcon();
      hud.notifyAlways(type, title, description, shownIcon);
      return true;
   }

   public static void success(String title, String description) {
      show(NotificationType.SUCCESS, title, description);
   }

   public static void warn(String title, String description) {
      show(NotificationType.WARN, title, description);
   }

   public static void error(String title, String description) {
      show(NotificationType.ERROR, title, description);
   }

   public static void errorToast(String title, String description) {
      showToastOnly(NotificationType.ERROR, title, description, null);
   }
}
