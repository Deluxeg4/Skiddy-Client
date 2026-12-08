package dev.skiddy.loader;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public final class ModuleMetadata {
   private static final Map<String, JsonObject> MODULES = load();

   private static Map<String, JsonObject> load() {
      try (InputStream input = ModuleMetadata.class.getResourceAsStream("/dev/skiddy/data/modules.json")) {
         if (input == null) {
            throw new IllegalStateException("module data unavailable");
         }

         HashMap<String, JsonObject> modules = new HashMap<>();

         for (JsonElement element : JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonArray()) {
            JsonObject module = element.getAsJsonObject();
            modules.put(module.get("class").getAsString(), module);
         }

         return Map.copyOf(modules);
      } catch (IOException e) {
         throw new IllegalStateException("module data unreadable", e);
      }
   }

   public static boolean prepare(Module module) {
      JsonObject data = MODULES.get(module.getClass().getName());
      if (data == null) {
         return false;
      }

      synchronized (module) {
         if (module.dataLoaded) {
            return true;
         }

         JsonObject fields = data.getAsJsonObject("fields");
         module.name = fields.get("name").getAsString();
         module.description = fields.get("description").getAsString();
         module.dataString = fields.get("dataString").getAsString();
         module.dataValue = fields.get("dataValue").getAsLong();
         module.moduleCategory = ModuleCategory.values()[data.get("categoryOrdinal").getAsInt()];
         module.dataLoaded = true;
         return true;
      }
   }
}
