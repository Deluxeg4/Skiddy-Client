package dev.skiddy.hud;

import dev.skiddy.hud.element.NotificationElement;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.HUD;
import dev.skiddy.notification.NotificationType;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.render.text.TextRenderer;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.util.NumberUtil;
import net.minecraft.item.ItemStack;

public class HudNotification {
   public final String title;
   public final String message;
   public final ItemStack icon;
   public final NotificationType type;
   private final long fixedDurationIn;
   private final long creationTime = System.currentTimeMillis();
   private final boolean moduleEnabled;
   public final boolean fixedDuration;
   private final Color backgroundColor = new Color(0, 0, 0, 0);
   private final Color textColor = new Color(0, 0, 0, 0);
   public float fade;
   public boolean dismissed;
   private long fontGeneration = -1L;
   public double titleWidth;
   public double messageWidth;

   private HudNotification(String title, String message, ItemStack icon, NotificationType type, long duration, boolean enabled, boolean fixedDuration) {
      this.title = title;
      this.message = message;
      this.icon = icon;
      this.type = type;
      this.fixedDurationIn = duration;
      this.moduleEnabled = enabled;
      this.fixedDuration = fixedDuration;
   }

   public static HudNotification moduleToggle(String moduleName, boolean enabled, ModuleCategory category) {
      ItemStack icon = categoryIcon(category);
      return new HudNotification(moduleName, enabled ? "Has been enabled." : "Has been disabled.", icon, null, 0L, enabled, false);
   }

   public static HudNotification create(String title, String message, ItemStack icon, long duration) {
      return new HudNotification(title, message, icon, null, duration, true, true);
   }

   public static HudNotification create_k(NotificationType type, String title, String message, ItemStack icon) {
      return new HudNotification(title, message, icon, type, 2500L, true, true);
   }

   private static ItemStack categoryIcon(ModuleCategory category) {
      return switch (category) {
         case COMBAT -> NotificationElement.ICON_COMBAT;
         case MISC -> NotificationElement.ICON_MISC;
         case DONUT -> NotificationElement.ICON_DONUT;
         case RENDER -> NotificationElement.ICON_RENDER;
         case CLIENT -> NotificationElement.ICON_CLIENT;
         default -> NotificationElement.ICON_OTHER;
      };
   }

   private long duration(NumberSetting durationSetting) {
      return this.fixedDuration ? this.fixedDurationIn : durationSetting.getInt();
   }

   public void measure() {
      long fontGeneration = FontManager.getGeneration();
      if (this.fontGeneration != fontGeneration) {
         this.fontGeneration = fontGeneration;
         TextRenderer textRenderer = TextRenderer.get();
         this.titleWidth = textRenderer.getWidth(this.title, false, 0.9F);
         this.messageWidth = textRenderer.getWidth(this.message, false, 0.72F);
      }
   }

   public Color background(float alpha) {
      boolean highlighted = this.fixedDuration || this.moduleEnabled;
      int red = highlighted ? 50 : 55;
      int green = highlighted ? 55 : 45;
      int blue = highlighted ? 60 : 45;
      return this.backgroundColor.set(red, green, blue, (int)(220.0F * alpha));
   }

   public Color accent(float alpha) {
      return this.textColor.set(HUD.textColor()).setA((int)(255.0F * alpha));
   }

   public void updateFade(NumberSetting durationSetting) {
      long elapsed = System.currentTimeMillis() - this.creationTime;
      long duration = this.duration(durationSetting);
      this.fade = elapsed < 300L
         ? NumberUtil.smoothApproach(this.fade, 1.0F, 20.0F)
         : (elapsed < duration - 300L ? 1.0F : NumberUtil.smoothApproach(this.fade, 0.0F, 20.0F));
   }

   public float slideProgress(NumberSetting durationSetting) {
      long elapsed = System.currentTimeMillis() - this.creationTime;
      long duration = this.duration(durationSetting);
      if (elapsed < 200L) {
         return (float)elapsed / 200.0F;
      } else {
         return elapsed > duration - 200L ? 1.0F - (float)(elapsed - (duration - 200L)) / 200.0F : 1.0F;
      }
   }

   public float remaining(NumberSetting durationSetting) {
      long elapsed = System.currentTimeMillis() - this.creationTime;
      return Math.max(0.0F, Math.min(1.0F, 1.0F - (float)elapsed / (float)this.duration(durationSetting)));
   }

   public boolean isExpired(NumberSetting durationSetting) {
      return this.dismissed || System.currentTimeMillis() - this.creationTime > this.duration(durationSetting);
   }
}
