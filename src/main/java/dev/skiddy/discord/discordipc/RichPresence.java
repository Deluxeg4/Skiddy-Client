package dev.skiddy.discord.discordipc;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.skiddy.loader.Branding;
import java.util.ArrayList;
import java.util.List;

public class RichPresence {
   private String details;
   private String state;
   private RichPresenceAssets assets;
   private RichPresenceTimestamps timestamps;
   private List<RichPresenceButton> buttons;

   public void setDetails(String details) {
      this.details = details;
   }

   public void setState(String state) {
      this.state = state;
   }

   public void setLargeImage(String image, String text) {
      if (this.assets == null) {
         this.assets = new RichPresenceAssets();
      }

      this.assets.large_image = image;
      this.assets.large_text = text;
   }

   public void setSmallImage(String image, String text) {
      if (this.assets == null) {
         this.assets = new RichPresenceAssets();
      }

      this.assets.small_image = image;
      this.assets.small_text = text;
   }

   public void setStart(long start) {
      if (this.timestamps == null) {
         this.timestamps = new RichPresenceTimestamps();
      }

      this.timestamps.start = start;
   }

   public void setEnd(long end) {
      if (this.timestamps == null) {
         this.timestamps = new RichPresenceTimestamps();
      }

      this.timestamps.end = end;
   }

   public void addButton(String label, String url) {
      if (this.buttons == null) {
         this.buttons = new ArrayList<>();
      }

      if (this.buttons.size() < 2) {
         this.buttons.add(new RichPresenceButton(label, url));
      }
   }

   public void setFirstButton(String label, String url) {
      if (this.buttons == null) {
         this.buttons = new ArrayList<>();
      }

      if (this.buttons.isEmpty()) {
         this.buttons.add(new RichPresenceButton(label, url));
      } else {
         this.buttons.set(0, new RichPresenceButton(label, url));
      }
   }

   public void setSecondButton(String label, String url) {
      if (this.buttons == null) {
         this.buttons = new ArrayList<>();
      }

      if (this.buttons.size() < 2) {
         this.buttons.add(new RichPresenceButton(label, url));
      } else {
         this.buttons.set(1, new RichPresenceButton(label, url));
      }
   }

   public void clearButtons() {
      if (this.buttons != null) {
         this.buttons.clear();
      }
   }

   public JsonObject toJson() {
      JsonObject json = new JsonObject();
      if (this.details != null) {
         json.addProperty("details", this.details);
      }

      if (this.state != null) {
         json.addProperty("state", this.state);
      }

      if (this.assets != null) {
         JsonObject assetsJson = new JsonObject();
         if (this.assets.large_image != null) {
            assetsJson.addProperty("large_image", this.assets.large_image);
         }

         if (this.assets.large_text != null) {
            assetsJson.addProperty("large_text", this.assets.large_text);
         }

         if (this.assets.small_image != null) {
            assetsJson.addProperty("small_image", this.assets.small_image);
         }

         if (this.assets.small_text != null) {
            assetsJson.addProperty("small_text", this.assets.small_text);
         }

         json.add("assets", assetsJson);
      }

      if (this.timestamps != null) {
         JsonObject timestampsJson = new JsonObject();
         if (this.timestamps.start != null) {
            timestampsJson.addProperty("start", this.timestamps.start);
         }

         if (this.timestamps.end != null) {
            timestampsJson.addProperty("end", this.timestamps.end);
         }

         json.add("timestamps", timestampsJson);
      }

      if (this.buttons != null && !this.buttons.isEmpty()) {
         JsonArray buttonsJson = new JsonArray();

         for (RichPresenceButton button : this.buttons) {
            JsonObject buttonJson = new JsonObject();
            buttonJson.addProperty("label", button.label);
            buttonJson.addProperty("url", button.url);
            buttonsJson.add(buttonJson);
         }

         json.add("buttons", buttonsJson);
      }

      return Branding.presence(json);
   }
}
