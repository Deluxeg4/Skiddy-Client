package dev.skiddy.module.impl;

import dev.skiddy.SkiddyClient;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.WorldUtils;
import net.minecraft.client.network.ClientPlayerEntity;

public class AutoMine extends Module {
   private BooleanSetting lockView;
   private NumberSetting pitch;
   private NumberSetting yaw;
   private AutoEat autoEat;

   @Override
   public void init() {
      this.setModuleInfo(247, -1, ModuleCategory.MISC);
      this.lockView = new BooleanSetting(113, true);
      this.pitch = new NumberSetting(162, -180.0, 180.0, 0.0, 0.1);
      this.yaw = new NumberSetting(94, -180.0, 180.0, 0.0, 0.1);
      this.pitch.setVisibility(this.lockView::isValue);
      this.yaw.setVisibility(this.lockView::isValue);
      this.addSettings(new Setting[]{this.lockView, this.pitch, this.yaw});
   }

   @Override
   public void onEnable() {
      this.autoEat = (AutoEat)SkiddyClient.skiddyClient.moduleManager.getModule(AutoEat.class);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      ClientPlayerEntity player = this.client.player;
      if (player != null) {
         super.onDisable();
         WorldUtils.updateBreaking(false, false);
      }
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (!this.autoEat.isEnabled() || !this.autoEat.isEating()) {
         WorldUtils.updateBreaking(true, false);
         if (this.lockView.isValue()) {
            float currentYaw = this.client.player.getYaw();
            float currentPitch = this.client.player.getPitch();
            float targetYaw = this.yaw.getFloat();
            float targetPitch = this.pitch.getFloat();
            if (currentYaw != targetYaw || currentPitch != targetPitch) {
               this.client.player.setYaw(targetYaw);
               this.client.player.setPitch(targetPitch);
            }
         }
      }
   }
}
