package dev.skiddy.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.skiddy.SkiddyClient;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleManager;
import dev.skiddy.module.impl.ClickGUI;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.ColorPaletteSetting;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.ItemSetting;
import dev.skiddy.setting.KeybindSetting;
import dev.skiddy.setting.NumberRangeSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.PositionSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.setting.StringSetting;
import java.io.File;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

public class ConfigService implements ProfileService {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final int LIMIT = 100;
   private final File configDir;
   private final File exportDir;
   private final File activeFile;

   public ConfigService() {
      File root = new File(MinecraftClient.getInstance().runDirectory, "skiddy");
      this.configDir = new File(root, "configs");
      this.exportDir = new File(root, "exports");
      this.configDir.mkdirs();
      this.exportDir.mkdirs();
      this.activeFile = new File(this.configDir, "active.txt");

      try {
         SkiddyClient.activeConfigId = Integer.parseInt(Files.readString(this.activeFile.toPath()).trim());
      } catch (Exception ignored) {
         SkiddyClient.activeConfigId = 0;
      }
   }

   public void loadActiveOnStartup() {
      int id = SkiddyClient.activeConfigId;
      if (id > 0) {
         JsonObject profile = this.read(this.fileFor(id));
         if (profile != null && profile.has("data")) {
            this.apply(profile.getAsJsonObject("data"));
         } else {
            SkiddyClient.activeConfigId = 0;
         }
      }
   }

   private File fileFor(int id) {
      return new File(this.configDir, id + ".json");
   }

   private JsonObject read(File file) {
      if (file != null && file.isFile()) {
         try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            JsonElement element = JsonParser.parseReader(reader);
            return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
         } catch (Exception e) {
            return null;
         }
      } else {
         return null;
      }
   }

   private void write(File file, JsonObject object) {
      try {
         Files.writeString(file.toPath(), GSON.toJson(object), StandardCharsets.UTF_8);
      } catch (Exception e) {
         throw new RuntimeException("Could not write " + file.getName());
      }
   }

   private int nextId() {
      int max = 0;
      File[] files = this.configDir.listFiles((dir, name) -> name.endsWith(".json"));
      if (files != null) {
         for (File file : files) {
            try {
               max = Math.max(max, Integer.parseInt(file.getName().replace(".json", "")));
            } catch (NumberFormatException var8) {
            }
         }
      }

      return max + 1;
   }

   private void setActive(int id) {
      SkiddyClient.activeConfigId = id;

      try {
         if (id > 0) {
            Files.writeString(this.activeFile.toPath(), Integer.toString(id));
         } else {
            Files.deleteIfExists(this.activeFile.toPath());
         }
      } catch (Exception var3) {
      }
   }

   private static String safeName(String name) {
      String cleaned = name.replaceAll("[^A-Za-z0-9._ -]", "_").strip();
      return cleaned.isEmpty() ? "config" : cleaned;
   }

   private static String key(Setting setting) {
      return String.format("%02x", setting.settingId & 255);
   }

   private static JsonElement encode(Setting setting) {
      if (setting instanceof BooleanSetting s) {
         return GSON.toJsonTree(s.isValue());
      } else if (setting instanceof NumberSetting s) {
         return GSON.toJsonTree(s.getValue());
      } else if (setting instanceof NumberRangeSetting s) {
         JsonArray array = new JsonArray();
         array.add(s.getLower());
         array.add(s.getUpper());
         return array;
      } else if (setting instanceof EnumSetting<?> s) {
         return GSON.toJsonTree(s.getIndex());
      } else if (setting instanceof ColorPaletteSetting s) {
         JsonArray array = new JsonArray();
         array.add(s.getRed());
         array.add(s.getGreen());
         array.add(s.getBlue());
         array.add(s.getAlpha());
         return array;
      } else if (setting instanceof KeybindSetting s) {
         return GSON.toJsonTree(s.getKey());
      } else if (setting instanceof StringSetting s) {
         return s.getValue() == null ? null : GSON.toJsonTree(s.getValue());
      } else if (setting instanceof PositionSetting s) {
         if (!s.isSet()) {
            return null;
         }

         JsonArray array = new JsonArray();
         array.add(s.getX());
         array.add(s.getY());
         return array;
      } else if (setting instanceof ItemSetting s) {
         return s.getValue() == null ? null : GSON.toJsonTree(Registries.ITEM.getId(s.getValue()).toString());
      } else {
         return null;
      }
   }

   private static void decode(Setting setting, JsonElement value) {
      if (setting instanceof BooleanSetting s) {
         s.setValue(value.getAsBoolean());
      } else if (setting instanceof NumberSetting s) {
         s.setValue(value.getAsDouble());
      } else if (setting instanceof NumberRangeSetting s) {
         JsonArray array = value.getAsJsonArray();
         s.setLower(array.get(0).getAsDouble());
         s.setUpper(array.get(1).getAsDouble());
      } else if (setting instanceof EnumSetting<?> s) {
         s.setIndex(value.getAsInt());
      } else if (setting instanceof ColorPaletteSetting s) {
         JsonArray array = value.getAsJsonArray();
         s.setColor(array.get(0).getAsInt(), array.get(1).getAsInt(), array.get(2).getAsInt(), array.get(3).getAsInt());
      } else if (setting instanceof KeybindSetting s) {
         int keyCode = value.getAsInt();
         s.setKey(keyCode);
      } else if (setting instanceof StringSetting s) {
         s.setValue(value.getAsString());
      } else if (setting instanceof PositionSetting s) {
         JsonArray array = value.getAsJsonArray();
         s.set(array.get(0).getAsInt(), array.get(1).getAsInt());
      } else if (setting instanceof ItemSetting s) {
         Identifier id = Identifier.tryParse(value.getAsString());
         if (id != null) {
            Item item = Registries.ITEM.get(id);
            s.setValue(item);
         }
      }
   }

   private ModuleManager manager() {
      return SkiddyClient.skiddyClient.getModuleManager();
   }

   private JsonObject snapshot(boolean onlyShareable) {
      JsonObject root = new JsonObject();

      for (Module module : this.manager().getModules()) {
         JsonObject entry = new JsonObject();
         if (!(module instanceof ClickGUI)) {
            entry.addProperty("enabled", module.isEnabled());
         }

         JsonObject settings = new JsonObject();

         for (Setting setting : module.getSettings()) {
            if (!onlyShareable || setting.isShareable()) {
               try {
                  JsonElement encoded = encode(setting);
                  if (encoded != null) {
                     settings.add(key(setting), encoded);
                  }
               } catch (Throwable var10) {
               }
            }
         }

         entry.add("settings", settings);
         root.add(module.getClass().getSimpleName(), entry);
      }

      return root;
   }

   private void apply(JsonObject data) {
      this.resetAll(false);

      for (Module module : this.manager().getModules()) {
         JsonElement element = data.get(module.getClass().getSimpleName());
         if (element != null && element.isJsonObject()) {
            JsonObject entry = element.getAsJsonObject();
            JsonElement settingsElement = entry.get("settings");
            if (settingsElement != null && settingsElement.isJsonObject()) {
               JsonObject settings = settingsElement.getAsJsonObject();

               for (Setting setting : module.getSettings()) {
                  JsonElement value = settings.get(key(setting));
                  if (value != null) {
                     try {
                        decode(setting, value);
                     } catch (Throwable var12) {
                     }
                  }
               }
            }

            if (!(module instanceof ClickGUI) && entry.has("enabled")) {
               try {
                  if (entry.get("enabled").getAsBoolean() != module.isEnabled()) {
                     module.setEnabled(entry.get("enabled").getAsBoolean());
                  }
               } catch (Throwable var13) {
               }
            }
         }
      }
   }

   private void resetSetting(Setting setting, Module module) {
      setting.reset();
      if (setting instanceof KeybindSetting keybind) {
         if (keybind.isModuleKeybind()) {
            int keyCode = keybind.getDefaultKey();
            module.setKeybind(keyCode);
         }
      }
   }

   private void resetAll(boolean onlyMatching) {
      for (Module module : this.manager().getModules()) {
         if (module.isEnabled() && !(module instanceof ClickGUI)) {
            module.setEnabled(false);
         }

         for (Setting setting : module.getSettings()) {
            if (!onlyMatching || setting.isShareable()) {
               this.resetSetting(setting, module);
            }
         }
      }
   }

   @Override
   public List<ConfigProfile> listConfigs() {
      List<ConfigProfile> profiles = new ArrayList<>();
      File[] files = this.configDir.listFiles((dir, namex) -> namex.endsWith(".json"));
      if (files == null) {
         return profiles;
      }

      for (File file : files) {
         JsonObject object = this.read(file);
         if (object != null) {
            boolean dirty = false;
            int id = -1;

            try {
               id = Integer.parseInt(file.getName().replace(".json", ""));
            } catch (NumberFormatException var14) {
            }

            if (id <= 0) {
               id = this.nextId();
               String base = file.getName().replaceAll("\\.json$", "");
               JsonObject wrapped = new JsonObject();
               wrapped.addProperty("id", id);
               wrapped.addProperty("name", object.has("name") ? object.get("name").getAsString() : base);
               wrapped.addProperty("icon", object.has("icon") ? object.get("icon").getAsString() : "");
               wrapped.addProperty("updatedAt", System.currentTimeMillis());
               wrapped.add("data", object.has("data") ? object.get("data") : object);
               this.write(this.fileFor(id), wrapped);
               file.delete();
               object = wrapped;
            }

            String name = object.has("name") ? object.get("name").getAsString() : "Config " + id;
            long updated = object.has("updatedAt") ? object.get("updatedAt").getAsLong() : file.lastModified();
            String icon = object.has("icon") ? object.get("icon").getAsString() : "";
            profiles.add(new ConfigProfile(id, name, updated, icon));
         }
      }

      profiles.sort(Comparator.comparingLong(ConfigProfile::updatedAt).reversed());
      return profiles;
   }

   @Override
   public int configLimit() {
      return 100;
   }

   @Override
   public void requestConfigs() {
   }

   @Override
   public void requestCommunityConfigs(String text) {
   }

   @Override
   public void loadConfig(int id) {
      JsonObject profile = this.read(this.fileFor(id));
      if (profile != null && profile.has("data")) {
         this.apply(profile.getAsJsonObject("data"));
         this.setActive(id);
      } else {
         throw new RuntimeException("Config not found");
      }
   }

   @Override
   public void saveConfig(int id, String text) {
      int target = id <= 0 ? this.nextId() : id;
      JsonObject existing = id > 0 ? this.read(this.fileFor(id)) : null;
      JsonObject object = new JsonObject();
      object.addProperty("id", target);
      object.addProperty("name", existing != null && existing.has("name") ? existing.get("name").getAsString() : text);
      object.addProperty("icon", existing != null && existing.has("icon") ? existing.get("icon").getAsString() : "");
      object.addProperty("updatedAt", System.currentTimeMillis());
      object.add("data", this.snapshot(false));
      this.write(this.fileFor(target), object);
      this.setActive(target);
   }

   @Override
   public void saveActiveConfig() {
      int id = SkiddyClient.activeConfigId;
      if (id > 0) {
         try {
            JsonObject existing = this.read(this.fileFor(id));
            if (existing == null) {
               return;
            }

            existing.addProperty("updatedAt", System.currentTimeMillis());
            existing.add("data", this.snapshot(false));
            this.write(this.fileFor(id), existing);
         } catch (Throwable var3) {
         }
      }
   }

   @Override
   public void deleteConfig(int id) {
      this.fileFor(id).delete();
      if (SkiddyClient.activeConfigId == id) {
         this.setActive(0);
      }
   }

   @Override
   public void renameConfig(int id, String text) {
      JsonObject object = this.read(this.fileFor(id));
      if (object == null) {
         throw new RuntimeException("Config not found");
      }

      object.addProperty("name", text);
      this.write(this.fileFor(id), object);
   }

   @Override
   public void setConfigIcon(int id, String text) {
      JsonObject object = this.read(this.fileFor(id));
      if (object != null) {
         object.addProperty("icon", text);
         this.write(this.fileFor(id), object);
      }
   }

   @Override
   public void duplicateConfig(int id, String text) {
      JsonObject object = this.read(this.fileFor(id));
      if (object == null) {
         throw new RuntimeException("Config not found");
      }

      int target = this.nextId();
      object.addProperty("id", target);
      object.addProperty("name", text);
      object.addProperty("updatedAt", System.currentTimeMillis());
      this.write(this.fileFor(target), object);
   }

   @Override
   public void shareConfig(String text) {
      JsonObject object = new JsonObject();
      object.addProperty("name", text);
      object.add("data", this.snapshot(true));
      this.write(new File(this.exportDir, safeName(text) + ".json"), object);
   }

   @Override
   public void importConfig(String text) {
   }

   @Override
   public void toggleLike(int id) {
   }

   @Override
   public void applySharedConfig(int id) {
   }

   @Override
   public void resetSettings() {
      this.resetAll(false);
   }
}
