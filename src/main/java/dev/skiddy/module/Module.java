package dev.skiddy.module;

import dev.skiddy.SkiddyClient;
import dev.skiddy.event.EventBus;
import dev.skiddy.loader.ModuleMetadata;
import dev.skiddy.notification.Notifications;
import dev.skiddy.setting.Setting;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.MinecraftClient;

public abstract class Module {
   private static final long FNV_OFFSET_BASIS = -3750763034362895579L;
   private static final long FNV_PRIME = 1099511628211L;
   private final List<Setting> settings = new ArrayList<>();
   private final List<BiConsumer<Module, Boolean>> toggleListeners = new ArrayList<>();
   private byte id;
   public ModuleCategory moduleCategory;
   public MinecraftClient client = SkiddyClient.minecraftClient;
   private boolean enabled;
   private boolean enabling;
   private boolean hidden;
   private int keybind;
   private String disableMessage;
   public String name = "";
   public String description = "";
   public String dataString = "";
   public long dataValue;
   public boolean dataLoaded;

   public void setModuleInfo(int rawId, int keybind, ModuleCategory moduleCategory) {
      byte id = (byte)rawId;
      this.id = id;
      this.enabled = false;
      this.keybind = keybind;
      this.moduleCategory = moduleCategory;
   }

   private boolean ensureDataLoaded() {
      return ModuleMetadata.prepare(this);
   }

   public void init() {
   }

   public void toggle() {
      this.setEnabled(!this.enabled);
   }

   public String getName() {
      return !this.ensureDataLoaded() ? "" : this.name;
   }

   public final long getDataValue(long defaultValue) {
      if (!this.ensureDataLoaded()) {
         return defaultValue;
      } else {
         return this.dataLoaded ? this.dataValue : defaultValue;
      }
   }

   public final String getDataString(String defaultValue) {
      if (!this.ensureDataLoaded()) {
         return defaultValue;
      } else {
         return this.dataString.isEmpty() ? defaultValue : this.dataString;
      }
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public void setEnabled(boolean enable) {
      boolean state = this.enabled;
      if (enable != state) {
         if (enable) {
            this.disableMessage = null;
            this.enabled = true;
            SkiddyClient.skiddyClient.getEventBus().register(this);
            this.enabling = true;

            try {
               this.onEnable();
            } finally {
               this.enabling = false;
            }

            if (!this.enabled) {
               if (this.disableMessage == null) {
                  return;
               }

               if (this.disableMessage.isBlank()) {
                  return;
               }

               String label = this.getName();
               Notifications.errorToast(label, this.disableMessage);
               return;
            }
         } else {
            this.enabled = false;
            this.onDisable();
            SkiddyClient.skiddyClient.getEventBus().unregister(this);
            if (this.enabling) {
               return;
            }
         }

         for (BiConsumer<Module, Boolean> listener : this.toggleListeners) {
            listener.accept(this, enable);
         }
      }
   }

   public final void disableWithMessage(String message) {
      this.disableMessage = message;
      this.setEnabled(false);
   }

   public String getDescription() {
      return !this.ensureDataLoaded() ? "" : this.description;
   }

   public int getKeybind() {
      return this.keybind;
   }

   public void setKeybind(int keybind) {
      this.keybind = keybind;
   }

   public ModuleCategory getModuleCategory() {
      return this.moduleCategory;
   }

   public List<Setting> getSettings() {
      return this.settings;
   }

   public void onEnable() {
   }

   public void onDisable() {
   }

   public boolean isHoldMode() {
      return false;
   }

   public void addSetting(Setting setting) {
      this.applyModuleId(setting);
      this.settings.add(setting);
   }

   public void addSettings(Setting[] newSettings) {
      for (int i = 0; i < newSettings.length; i++) {
         this.applyModuleId(newSettings[i]);
      }

      this.settings.addAll(Arrays.asList(newSettings));
   }

   private void applyModuleId(Setting setting) {
      setting.setModuleId(this.id);
   }

   public void setEnabledSilently(boolean enable) {
      this.enabled = enable;
      if (SkiddyClient.skiddyClient != null) {
         if (SkiddyClient.skiddyClient.getEventBus() != null) {
            EventBus manager = SkiddyClient.skiddyClient.getEventBus();
            manager.unregister(this);
         }
      }
   }

   public boolean isHidden() {
      return this.hidden;
   }

   public void setHidden(boolean value) {
      this.hidden = value;
   }

   public void addToggleListener(BiConsumer<Module, Boolean> listener) {
      this.toggleListeners.add(listener);
   }
}
