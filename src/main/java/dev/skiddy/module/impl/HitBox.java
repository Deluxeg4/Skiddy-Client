package dev.skiddy.module.impl;

import dev.skiddy.event.EntityHitboxEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import net.minecraft.entity.player.PlayerEntity;

public class HitBox extends Module {
   private NumberSetting expand;
   private BooleanSetting enableRender;

   @Override
   public void init() {
      this.setModuleInfo(151, -1, ModuleCategory.COMBAT);
      this.expand = new NumberSetting(148, 0.0, 2.0, 0.5, 0.05);
      this.enableRender = new BooleanSetting(222, true);
      Setting[] settings = new Setting[]{this.enableRender, this.expand};
      this.addSettings(settings);
   }

   @Subscribe
   public void onTargetingMargin(EntityHitboxEvent event) {
      if (event.entity instanceof PlayerEntity) {
         event.callback.setReturnValue((float)this.expand.getValue());
      }
   }

   public double getExpand() {
      return !this.enableRender.isValue() ? 0.0 : this.expand.getValue();
   }
}
