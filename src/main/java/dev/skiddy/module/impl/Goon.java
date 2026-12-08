package dev.skiddy.module.impl;

import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.Setting;

public class Goon extends Module {
   private BooleanSetting hauntBeingATard;

   @Override
   public void init() {
      this.setModuleInfo(2, -1, ModuleCategory.MISC);
      this.hauntBeingATard = new BooleanSetting(1, false);
      Setting[] settings = new Setting[]{this.hauntBeingATard};
      this.addSettings(settings);
   }

   public boolean isHauntBeingATard() {
      return this.hauntBeingATard.isValue();
   }
}
