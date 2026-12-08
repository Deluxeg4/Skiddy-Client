package dev.skiddy.module.impl;

import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;

public class RealHitBox extends Module {
   private static RealHitBox realHitBox;

   public static RealHitBox getRealHitBox() {
      return realHitBox;
   }

   @Override
   public void init() {
      realHitBox = this;
      this.setModuleInfo(195, -1, ModuleCategory.RENDER);
   }
}
