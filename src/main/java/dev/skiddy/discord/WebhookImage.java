package dev.skiddy.discord;

public class WebhookImage {
   private final String url;

   public WebhookImage(WebhookEmbed embed, String url) {
      this.url = url;
   }

   public String getUrl() {
      return this.url;
   }
}
