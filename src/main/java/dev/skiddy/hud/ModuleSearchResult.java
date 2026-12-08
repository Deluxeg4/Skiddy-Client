package dev.skiddy.hud;

import dev.skiddy.module.Module;
import dev.skiddy.setting.Setting;
import java.util.List;

public record ModuleSearchResult(Module module, List<Setting> matches) {
   public Module getModule() {
      return this.module;
   }
}
