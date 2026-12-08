package dev.skiddy.setting;

import dev.skiddy.loader.SettingLabels;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public abstract class Setting {
   public final byte settingId;
   private final List<Runnable> changeListeners = new ArrayList<>();
   public byte moduleId;
   private Supplier<Boolean> visibilityCondition = () -> alwaysVisible();
   private boolean shareable = true;
   private String name = "";
   private String description = "";

   public Setting(int id) {
      this.settingId = (byte)id;
   }

   public abstract void reset();

   public void setModuleId(int moduleId) {
      this.moduleId = (byte)moduleId;
   }

   public String getLabel() {
      return SettingLabels.text(this, false);
   }

   public String getDescription() {
      return SettingLabels.text(this, true);
   }

   public boolean meetsVisibilityCondition() {
      return this.visibilityCondition.get();
   }

   public Setting setVisibility(Supplier<Boolean> visibilityCondition) {
      this.visibilityCondition = visibilityCondition;
      return this;
   }

   public boolean isShareable() {
      return this.shareable;
   }

   public Setting excludeFromSharing() {
      this.shareable = false;
      return this;
   }

   public Setting onChanged(Runnable runnable) {
      this.changeListeners.add(runnable);
      return this;
   }

   public void fireChanged() {
      for (Runnable listener : this.changeListeners) {
         listener.run();
      }
   }

   private static boolean alwaysVisible() {
      return true;
   }
}
