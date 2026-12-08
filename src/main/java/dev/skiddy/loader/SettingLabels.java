package dev.skiddy.loader;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.skiddy.setting.Setting;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public final class SettingLabels {
   private static final Map<Integer, String[]> LABELS = new HashMap<>();

   public static String text(Setting setting, boolean description) {
      String[] label = LABELS.get((setting.moduleId & 255) << 8 | setting.settingId & 255);
      if (label != null) {
         return label[description ? 1 : 0];
      } else {
         return description ? "" : "Keybind";
      }
   }

   public static void install() {
      try (InputStream input = SettingLabels.class.getResourceAsStream("/dev/skiddy/data/setting-labels.json")) {
         if (input == null) {
            throw new IllegalStateException("setting labels unavailable");
         }

         for (JsonElement element : JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonArray()) {
            JsonObject entry = element.getAsJsonObject();
            LABELS.put(
               Integer.parseInt(entry.get("id").getAsString(), 16),
               new String[]{entry.get("label").getAsString(), entry.has("description") ? entry.get("description").getAsString() : ""}
            );
         }
      } catch (IOException exception) {
         throw new IllegalStateException("setting labels unreadable", exception);
      }
   }
}
