package dev.skiddy.module.impl;

import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;

public class Sprint extends Module {
   @Override
   public void init() {
      this.setModuleInfo(255, -1, ModuleCategory.MISC);
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.player != null) {
         if (this.client.player.forwardSpeed > 0.0F) {
            this.client.options.sprintKey.setPressed(true);
         }
      }
   }
}
