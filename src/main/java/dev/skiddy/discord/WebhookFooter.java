package dev.skiddy.discord;

public class WebhookFooter {
   private final String text;
   private final String iconUrl;

   public WebhookFooter(WebhookEmbed embed, String text, String iconUrl) {
      this.text = text;
      this.iconUrl = iconUrl;
   }

   public String getText() {
      return this.text;
   }

   public String getIconUrl() {
      return this.iconUrl;
   }
}
