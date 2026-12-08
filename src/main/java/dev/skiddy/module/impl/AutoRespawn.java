package dev.skiddy.module.impl;

import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import net.minecraft.client.gui.screen.DeathScreen;

public class AutoRespawn extends Module {
   private NumberSetting delay;
   private int ticks;

   @Override
   public void init() {
      this.setModuleInfo(119, -1, ModuleCategory.MISC);
      this.delay = new NumberSetting(33, 0.0, 100.0, 0.0, 1.0);
      Setting[] settings = new Setting[]{this.delay};
      this.addSettings(settings);
   }

   @Override
   public void onDisable() {
      this.ticks = 0;
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.player != null && this.client.currentScreen instanceof DeathScreen) {
         if (this.ticks++ >= this.delay.getInt()) {
            this.ticks = 0;
            this.client.player.requestRespawn();
            this.client.setScreen(null);
         }
      } else {
         this.ticks = 0;
      }
   }
}
