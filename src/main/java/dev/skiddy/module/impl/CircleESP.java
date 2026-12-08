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
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.math.Vec3d;

public class CircleESP extends Module {
   private BooleanSetting self;
   private ColorPaletteSetting color;
   private NumberSetting scale;
   private NumberSetting speed;
   private BooleanSetting trail;

   @Override
   public void init() {
      this.setModuleInfo(3, -1, ModuleCategory.RENDER);
      this.self = new BooleanSetting(1, false);
      this.color = new ColorPaletteSetting(2, 100, 200, 255, 220);
      this.scale = new NumberSetting(3, 0.5, 3.0, 1.0, 0.1);
      this.speed = new NumberSetting(4, 0.5, 6.0, 2.0, 0.1);
      this.trail = new BooleanSetting(5, true);
      this.addSettings(new Setting[]{this.self, this.color, this.scale, this.speed, this.trail});
   }

   @Subscribe
   public void onRender3D(Render3DEvent event) {
      if (this.client.player != null && this.client.world != null) {
         boolean firstPerson = this.client.options.getPerspective() == Perspective.FIRST_PERSON;
         double t = System.nanoTime() / 1.0E9;
         Renderer3D r = event.renderer;
         Color base = this.color.getColor();

         for (AbstractClientPlayerEntity other : this.client.world.getPlayers()) {
            if ((other != this.client.player || this.self.isValue() && !firstPerson) && !other.isSpectator() && !(other.distanceTo(this.client.player) > 64.0F)
               )
             {
               Vec3d pos = other.getLerpedPos(event.tickDelta);
               double h = other.getHeight();
               double wave = t * this.speed.getValue();
               double phase = Math.sin(wave) * 0.5 + 0.5;
               double dir = Math.cos(wave) >= 0.0 ? 1.0 : -1.0;
               double radius = 0.65 * this.scale.getValue();
               double y = pos.y + phase * h;
               Fx.band(r, pos.x, pos.y + 0.02, pos.z, radius - 0.02, radius + 0.02, 48, 0.0, base, base.a / 3, base.a / 3);
               Fx.band(r, pos.x, y, pos.z, radius - 0.03, radius + 0.03, 48, 0.0, base, base.a, base.a);
               if (this.trail.isValue()) {
                  for (int k = 1; k <= 6; k++) {
                     double ty = y - dir * k * 0.06;
                     if (ty < pos.y || ty > pos.y + h) {
                        break;
                     }

                     int a = (int)(base.a * 0.55 * (1.0 - k / 7.0));
                     Fx.band(r, pos.x, ty, pos.z, radius - 0.025, radius + 0.025, 48, 0.0, base, a, a);
                  }
               }
            }
         }
      }
   }
}
