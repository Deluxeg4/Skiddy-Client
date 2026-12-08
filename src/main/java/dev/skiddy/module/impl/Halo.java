package dev.skiddy.module.impl;

import dev.skiddy.event.Render3DEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.support.Fx;
import dev.skiddy.render.Renderer3D;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.ColorPaletteSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.math.Vec3d;

public class Halo extends Module {
   private ColorPaletteSetting color;
   private NumberSetting size;
   private NumberSetting spin;
   private BooleanSetting glow;
   private BooleanSetting sparkles;

   @Override
   public void init() {
      this.setModuleInfo(1, -1, ModuleCategory.RENDER);
      this.color = new ColorPaletteSetting(1, 255, 214, 90, 235);
      this.size = new NumberSetting(2, 0.15, 0.6, 0.32, 0.01);
      this.spin = new NumberSetting(3, 0.0, 6.0, 1.0, 0.1);
      this.glow = new BooleanSetting(4, true);
      this.sparkles = new BooleanSetting(5, true);
      this.addSettings(new Setting[]{this.color, this.size, this.spin, this.glow, this.sparkles});
   }

   @Subscribe
   public void onRender3D(Render3DEvent event) {
      if (this.client.player != null && this.client.world != null) {
         if (this.client.options.getPerspective() != Perspective.FIRST_PERSON) {
            ClientPlayerEntity player = this.client.player;
            if (!player.isInvisible() && !player.isSpectator()) {
               Renderer3D r = event.renderer;
               double t = System.nanoTime() / 1.0E9;
               Vec3d pos = player.getLerpedPos(event.tickDelta);
               double cy = pos.y + player.getHeight() + 0.16 + Math.sin(t * 2.0) * 0.03;
               double radius = this.size.getValue();
               double rot = t * this.spin.getValue();
               Color base = this.color.getColor();
               int a = base.a;
               Fx.band(r, pos.x, cy, pos.z, radius - 0.022, radius + 0.022, 48, rot, base, a, a);
               if (this.glow.isValue()) {
                  Fx.band(r, pos.x, cy, pos.z, radius + 0.022, radius + 0.09, 48, rot, base, a / 2, 0);
                  Fx.band(r, pos.x, cy, pos.z, radius - 0.09, radius - 0.022, 48, rot, base, 0, a / 2);
               }

               if (this.sparkles.isValue()) {
                  for (int i = 0; i < 5; i++) {
                     double ang = rot * 1.6 + i * Math.PI * 2.0 / 5.0;
                     double h = 0.07 + 0.04 * Math.sin(t * 3.0 + i * 1.7);
                     Fx.orb(r, pos.x + Math.cos(ang) * radius, cy + h, pos.z + Math.sin(ang) * radius, 0.022, base, a, a / 2);
                  }
               }
            }
         }
      }
   }
}
