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

public class BackOrbs extends Module {
   private ColorPaletteSetting color;
   private NumberSetting count;
   private NumberSetting size;
   private NumberSetting spread;
   private BooleanSetting glow;

   @Override
   public void init() {
      this.setModuleInfo(4, -1, ModuleCategory.RENDER);
      this.color = new ColorPaletteSetting(1, 184, 160, 255, 240);
      this.count = new NumberSetting(2, 1.0, 18.0, 7.0, 1.0);
      this.size = new NumberSetting(3, 0.02, 0.2, 0.07, 0.005);
      this.spread = new NumberSetting(4, 0.15, 1.2, 0.6, 0.05);
      this.glow = new BooleanSetting(5, true);
      this.addSettings(new Setting[]{this.color, this.count, this.size, this.spread, this.glow});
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
               double yaw = Math.toRadians(player.getYaw(event.tickDelta));
               double backX = Math.sin(yaw);
               double backZ = -Math.cos(yaw);
               double rightX = -Math.cos(yaw);
               double rightZ = -Math.sin(yaw);
               double height = player.getHeight();
               Color base = this.color.getColor();
               int orbs = this.count.getInt();
               double spreadValue = this.spread.getValue();

               for (int i = 0; i < orbs; i++) {
                  int seed = i * 7 + 13;
                  double phase = Fx.rnd(seed + 41) * Math.PI * 2.0;
                  double lateral = (Fx.rnd(seed + 1) - 0.5) * spreadValue * 2.0 + Math.sin(t * 0.6 + phase) * 0.08;
                  double back = 0.45 + Fx.rnd(seed + 3) * spreadValue * 0.8 + Math.cos(t * 0.5 + phase) * 0.06;
                  double y = pos.y + 0.15 + Fx.rnd(seed + 2) * height + Math.sin(t * 0.9 + phase) * 0.06;
                  double x = pos.x + backX * back + rightX * lateral;
                  double z = pos.z + backZ * back + rightZ * lateral;
                  double radius = this.size.getValue() * (0.8 + 0.4 * Fx.rnd(seed + 4));
                  if (this.glow.isValue()) {
                     Fx.orb(r, x, y, z, radius * 1.9, base, base.a / 6, base.a / 12);
                  }

                  Fx.orb(r, x, y, z, radius, base, base.a, base.a * 2 / 3);
               }
            }
         }
      }
   }
}
