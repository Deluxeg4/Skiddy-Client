package dev.skiddy.discord;

import dev.skiddy.render.color.Color;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import javax.net.ssl.HttpsURLConnection;

public class DiscordWebhook {
   private final String url;
   private final List<WebhookEmbed> embeds = new ArrayList<>();
   private String content;
   private String username;
   private String avatarUrl;
   private boolean tts;

   public DiscordWebhook(String url) {
      this.url = url;
   }

   public void setContent(String content) {
      this.content = content;
   }

   public void setUsername(String username) {
      this.username = username;
   }

   public void setAvatarUrl(String avatarUrl) {
      this.avatarUrl = avatarUrl;
   }

   public void setTts(boolean tts) {
      this.tts = tts;
   }

   public void addEmbed(WebhookEmbed embed) {
      this.embeds.add(embed);
   }

   public void execute() throws IOException {
      if (this.content == null && this.embeds.isEmpty()) {
         throw new IllegalArgumentException("Set content or add at least one EmbedObject");
      }

      DiscordWebhookJson json = new DiscordWebhookJson(this);
      json.put("content", this.content);
      json.put("username", this.username);
      json.put("avatar_url", this.avatarUrl);
      json.put("tts", this.tts);
      if (!this.embeds.isEmpty()) {
         List<DiscordWebhookJson> embedList = new ArrayList<>();

         for (WebhookEmbed embed : this.embeds) {
            DiscordWebhookJson embedJson = new DiscordWebhookJson(this);
            embedJson.put("title", embed.getTitle());
            embedJson.put("description", embed.getDescription());
            embedJson.put("url", embed.getUrl());
            if (embed.getColor() != null) {
               Color color = embed.getColor();
               embedJson.put("color", ((color.r << 8) + color.g << 8) + color.b);
            }

            WebhookFooter footer = embed.getWebhookFooter();
            WebhookImage image = embed.getWebhookImage();
            WebhookThumbnail thumbnail = embed.getWebhookThumbnail();
            WebhookAuthor author = embed.getWebhookAuthor();
            List<WebhookField> fields = embed.getFields();
            if (footer != null) {
               DiscordWebhookJson footerJson = new DiscordWebhookJson(this);
               footerJson.put("text", footer.getText());
               footerJson.put("icon_url", footer.getIconUrl());
               embedJson.put("footer", footerJson);
            }

            if (image != null) {
               DiscordWebhookJson imageJson = new DiscordWebhookJson(this);
               imageJson.put("url", image.getUrl());
               embedJson.put("image", imageJson);
            }

            if (thumbnail != null) {
               DiscordWebhookJson thumbnailJson = new DiscordWebhookJson(this);
               thumbnailJson.put("url", thumbnail.getUrl());
               embedJson.put("thumbnail", thumbnailJson);
            }

            if (author != null) {
               DiscordWebhookJson authorJson = new DiscordWebhookJson(this);
               authorJson.put("name", author.getName());
               authorJson.put("url", author.getUrl());
               authorJson.put("icon_url", author.getIconUrl());
               embedJson.put("author", authorJson);
            }

            List<DiscordWebhookJson> fieldList = new ArrayList<>();

            for (WebhookField field : fields) {
               DiscordWebhookJson fieldJson = new DiscordWebhookJson(this);
               fieldJson.put("name", field.getName());
               fieldJson.put("value", field.getValue());
               fieldJson.put("inline", field.isInline());
               fieldList.add(fieldJson);
            }

            embedJson.put("fields", fieldList.toArray());
            embedList.add(embedJson);
         }

         json.put("embeds", embedList.toArray());
      }

      HttpsURLConnection connection = (HttpsURLConnection)new URL(this.url).openConnection();
      connection.addRequestProperty("Content-Type", "application/json");
      connection.addRequestProperty("User-Agent", "YourLocalLinuxUser");
      connection.setDoOutput(true);
      connection.setRequestMethod("POST");
      OutputStream output = connection.getOutputStream();
      output.write(json.toString().getBytes(StandardCharsets.UTF_8));
      output.flush();
      output.close();
      connection.getInputStream().close();
      connection.disconnect();
   }
}
