package dev.skiddy.module.impl;

import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.MovementDirection;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.Setting;

public class AutoWalk extends Module {
   private EnumSetting<MovementDirection> direction;

   @Override
   public void init() {
      this.setModuleInfo(233, -1, ModuleCategory.MISC);
      this.direction = new EnumSetting<>(241, MovementDirection.Forward, MovementDirection.class);
      this.addSettings(new Setting[]{this.direction});
   }

   @Override
   public void onDisable() {
      super.onDisable();
      if (this.client.player != null) {
         this.client.options.forwardKey.setPressed(false);
         this.client.options.backKey.setPressed(false);
         this.client.options.leftKey.setPressed(false);
         this.client.options.rightKey.setPressed(false);
      }
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.player != null) {
         switch ((MovementDirection)this.direction.getValue()) {
            case Forward:
               this.client.options.forwardKey.setPressed(true);
               break;
            case Backward:
               this.client.options.backKey.setPressed(true);
               break;
            case Left:
               this.client.options.leftKey.setPressed(true);
               break;
            case Right:
               this.client.options.rightKey.setPressed(true);
         }
      }
   }
}
