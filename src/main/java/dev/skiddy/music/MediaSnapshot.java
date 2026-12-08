package dev.skiddy.music;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public record MediaSnapshot(
   String title, String artist, String album, long position, long duration, boolean playing, double rate, long sampledAt, long updatedAt
) {
   public static MediaSnapshot parse(String line) {
      JsonObject json = JsonParser.parseString(line.substring("MEDIA|".length())).getAsJsonObject();
      String title = string(json, "title");
      String artist = string(json, "artist");
      if (title.isBlank()) {
         throw new IllegalArgumentException("Missing media title");
      } else {
         return new MediaSnapshot(
            title,
            artist,
            string(json, "album"),
            Math.max(0L, json.get("position").getAsLong()),
            Math.max(0L, json.get("duration").getAsLong()),
            json.get("playing").getAsBoolean(),
            json.has("rate") && !json.get("rate").isJsonNull() ? json.get("rate").getAsDouble() : 1.0,
            json.get("sampledAt").getAsLong(),
            json.get("updatedAt").getAsLong()
         );
      }
   }

   private static String string(JsonObject json, String key) {
      return json.has(key) && !json.get(key).isJsonNull() ? json.get(key).getAsString().strip() : "";
   }
}
