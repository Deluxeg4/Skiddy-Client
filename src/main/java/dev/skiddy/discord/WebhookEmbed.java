package dev.skiddy.discord;

import dev.skiddy.render.color.Color;
import java.util.ArrayList;
import java.util.List;

public class WebhookEmbed {
   private final List<WebhookField> fields = new ArrayList<>();
   private String title;
   private String description;
   private String url;
   private Color color;
   private WebhookFooter webhookFooter;
   private WebhookThumbnail webhookThumbnail;
   private WebhookImage webhookImage;
   private WebhookAuthor webhookAuthor;

   public String getTitle() {
      return this.title;
   }

   public WebhookEmbed setTitle(String title) {
      this.title = title;
      return this;
   }

   public String getDescription() {
      return this.description;
   }

   public WebhookEmbed setDescription(String description) {
      this.description = description;
      return this;
   }

   public String getUrl() {
      return this.url;
   }

   public WebhookEmbed setUrl(String url) {
      this.url = url;
      return this;
   }

   public Color getColor() {
      return this.color;
   }

   public WebhookEmbed setColor(Color color) {
      this.color = color;
      return this;
   }

   public WebhookFooter getWebhookFooter() {
      return this.webhookFooter;
   }

   public WebhookThumbnail getWebhookThumbnail() {
      return this.webhookThumbnail;
   }

   public WebhookEmbed setThumbnail(String url) {
      this.webhookThumbnail = new WebhookThumbnail(this, url);
      return this;
   }

   public WebhookImage getWebhookImage() {
      return this.webhookImage;
   }

   public WebhookEmbed setImage(String url) {
      this.webhookImage = new WebhookImage(this, url);
      return this;
   }

   public WebhookAuthor getWebhookAuthor() {
      return this.webhookAuthor;
   }

   public List<WebhookField> getFields() {
      return this.fields;
   }

   public WebhookEmbed setFooter(String text, String iconUrl) {
      this.webhookFooter = new WebhookFooter(this, text, iconUrl);
      return this;
   }

   public WebhookEmbed setAuthor(String name, String url, String iconUrl) {
      this.webhookAuthor = new WebhookAuthor(this, name, url, iconUrl);
      return this;
   }

   public WebhookEmbed addField(String name, String value, boolean inline) {
      this.fields.add(new WebhookField(this, name, value, inline));
      return this;
   }
}
