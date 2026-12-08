package dev.skiddy.music;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.Locale;

public class ITunesSearch {
   private ITunesSearch() {
   }

   public static JsonObject bestMatch(JsonArray results, String title, String artist, String album) {
      if (results != null && !artist.isBlank() && !title.isBlank()) {
         JsonObject best = null;
         int bestScore = -1;

         for (JsonElement element : results) {
            if (element.isJsonObject()) {
               JsonObject entry = element.getAsJsonObject();
               String trackName = getString(entry, "trackName");
               String artistName = getString(entry, "artistName");
               String artwork = getString(entry, "artworkUrl100");
               if (!artwork.isBlank()) {
                  String wantedTitle = normalize(stripFeatures(title));
                  if (wantedTitle.equals(normalize(stripFeatures(trackName)))) {
                     String wantedArtist = normalize(stripFeatures(artist));
                     if (wantedArtist.equals(normalize(stripFeatures(artistName)))) {
                        int score = normalize(title).equals(normalize(trackName)) ? 2 : 0;
                        if (!album.isBlank() && normalize(album).equals(normalize(getString(entry, "collectionName")))) {
                           score += 10;
                        }

                        if (score > bestScore) {
                           best = entry;
                           bestScore = score;
                        }
                     }
                  }
               }
            }
         }

         return best;
      } else {
         return null;
      }
   }

   public static String stripFeatures(String title) {
      return title.replaceAll("(?iu)\\s*[\\[(](?:feat\\.?|ft\\.?|featuring)\\s+[^\\])]*[\\])]", "")
         .replaceAll("(?iu)\\s+(?:feat\\.?|ft\\.?|featuring)\\s+.*$", "")
         .strip();
   }

   private static String normalize(String text) {
      return Normalizer.normalize(text.toLowerCase(Locale.ROOT).replace("&", "and"), Form.NFKD).replaceAll("\\p{M}", "").replaceAll("[^\\p{L}\\p{N}]", "");
   }

   private static String getString(JsonObject jsonObject, String name) {
      return jsonObject.has(name) && jsonObject.get(name).isJsonPrimitive() ? jsonObject.get(name).getAsString() : "";
   }
}
