package dev.skiddy.discord;

public class WebhookAuthor {
   private final String name;
   private final String url;
   private final String iconUrl;

   public WebhookAuthor(WebhookEmbed embed, String name, String url, String iconUrl) {
      this.name = name;
      this.url = url;
      this.iconUrl = iconUrl;
   }

   public String getName() {
      return this.name;
   }

   public String getUrl() {
      return this.url;
   }

   public String getIconUrl() {
      return this.iconUrl;
   }
}
