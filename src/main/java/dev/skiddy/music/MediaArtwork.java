package dev.skiddy.music;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.Base64;

public record MediaArtwork(String title, String artist, String album, byte[] image) {
   public static final int MAX_IMAGE_BYTES = 2097152;

   public static MediaArtwork parse(String message) {
      if (message.startsWith("ART|") && message.length() <= 2861738) {
         JsonObject json = JsonParser.parseString(message.substring(4)).getAsJsonObject();
         String base64 = json.get("data").getAsString();
         if (base64.length() > 2796204) {
            throw new IllegalArgumentException("Native artwork too large");
         } else {
            byte[] image = Base64.getDecoder().decode(base64);
            if (image.length != 0 && image.length <= 2097152) {
               return new MediaArtwork(
                  json.get("title").getAsString().strip(), json.get("artist").getAsString().strip(), json.get("album").getAsString().strip(), image
               );
            } else {
               throw new IllegalArgumentException("Invalid native artwork size");
            }
         }
      } else {
         throw new IllegalArgumentException("Invalid native artwork message");
      }
   }

   public boolean matches(String title, String artist, String album) {
      return !this.title.isBlank() && this.title.equals(title) && this.artist.equals(artist) && this.album.equals(album);
   }
}
