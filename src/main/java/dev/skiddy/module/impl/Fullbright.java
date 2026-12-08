package dev.skiddy.module.impl;

import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;

public class Fullbright extends Module {
   private static Fullbright fullbright;

   public static Fullbright getFullbright() {
      return fullbright;
   }

   @Override
   public void init() {
      fullbright = this;
      this.setModuleInfo(218, -1, ModuleCategory.RENDER);
   }
}
