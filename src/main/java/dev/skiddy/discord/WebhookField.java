package dev.skiddy.discord;

public class WebhookField {
   private final String name;
   private final String value;
   private final boolean inline;

   public WebhookField(WebhookEmbed embed, String name, String value, boolean inline) {
      this.name = name;
      this.value = value;
      this.inline = inline;
   }

   public String getName() {
      return this.name;
   }

   public String getValue() {
      return this.value;
   }

   public boolean isInline() {
      return this.inline;
   }
}
