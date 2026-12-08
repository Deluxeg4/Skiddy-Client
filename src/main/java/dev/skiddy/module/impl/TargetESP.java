package dev.skiddy.module.impl;

import dev.skiddy.event.AttackEvent;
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
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;

public class TargetESP extends Module {
   private static final int TRAIL = 16;
   private ColorPaletteSetting color;
   private NumberSetting duration;
   private NumberSetting speed;
   private BooleanSetting ring;
   private LivingEntity target;
   private long hitTime;

   @Override
   public void init() {
      this.setModuleInfo(5, -1, ModuleCategory.RENDER);
      this.color = new ColorPaletteSetting(1, 255, 90, 140, 235);
      this.duration = new NumberSetting(2, 1.0, 10.0, 3.0, 0.5);
      this.speed = new NumberSetting(3, 0.5, 6.0, 2.5, 0.1);
      this.ring = new BooleanSetting(4, true);
      this.addSettings(new Setting[]{this.color, this.duration, this.speed, this.ring});
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.target = null;
   }

   @Subscribe
   public void onAttack(AttackEvent event) {
      if (this.client.crosshairTarget instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof LivingEntity living) {
         this.target = living;
         this.hitTime = System.currentTimeMillis();
      }
   }

   @Subscribe
   public void onRender3D(Render3DEvent event) {
      if (this.target != null && this.client.world != null) {
         double age = (System.currentTimeMillis() - this.hitTime) / 1000.0;
         double life = this.duration.getValue();
         if (!(age > life) && !this.target.isRemoved()) {
            double fade = Math.min(1.0, (life - age) / 0.5);
            Renderer3D r = event.renderer;
            Color base = this.color.getColor();
            Vec3d pos = this.target.getLerpedPos(event.tickDelta);
            double h = this.target.getHeight();
            double radius = this.target.getWidth() * 0.5 + 0.35;
            double t = System.nanoTime() / 1.0E9;
            double spd = t * this.speed.getValue();
            if (this.ring.isValue()) {
               int a = (int)(base.a * fade * (0.35 + 0.15 * Math.sin(t * 4.0)));
               Fx.band(r, pos.x, pos.y + 0.02, pos.z, radius - 0.03, radius + 0.03, 48, 0.0, base, a, a);
               Fx.band(r, pos.x, pos.y + 0.02, pos.z, radius + 0.03, radius + 0.25, 48, 0.0, base, a / 2, 0);
            }

            Color c0 = new Color(base.r, base.g, base.b, 0);
            Color c1 = new Color(base.r, base.g, base.b, 0);

            for (int blade = 0; blade < 2; blade++) {
               for (int k = 0; k < 16; k++) {
                  double ang0 = spd + blade * Math.PI - k * 0.11;
                  double ang1 = spd + blade * Math.PI - (k + 1) * 0.11;
                  double y0 = pos.y + h * (0.5 + 0.45 * Math.sin(t * 1.7 + blade * Math.PI - k * 0.11));
                  double y1 = pos.y + h * (0.5 + 0.45 * Math.sin(t * 1.7 + blade * Math.PI - (k + 1) * 0.11));
                  c0.set(base.r, base.g, base.b, Fx.clamp((int)(base.a * fade * (1.0 - k / 16.0))));
                  c1.set(base.r, base.g, base.b, Fx.clamp((int)(base.a * fade * (1.0 - (k + 1) / 16.0))));
                  double half = 0.07 * (1.0 - k / 32.0);
                  double x0 = pos.x + Math.cos(ang0) * radius;
                  double z0 = pos.z + Math.sin(ang0) * radius;
                  double x1 = pos.x + Math.cos(ang1) * radius;
                  double z1 = pos.z + Math.sin(ang1) * radius;
                  Fx.quad(r, x0, y0 - half, z0, x0, y0 + half, z0, x1, y1 + half, z1, x1, y1 - half, z1, c0, c0, c1, c1);
               }

               double headAng = spd + blade * Math.PI;
               double headY = pos.y + h * (0.5 + 0.45 * Math.sin(t * 1.7 + blade * Math.PI));
               Fx.orb(
                  r,
                  pos.x + Math.cos(headAng) * radius,
                  headY,
                  pos.z + Math.sin(headAng) * radius,
                  0.06,
                  base,
                  (int)(base.a * fade),
                  (int)(base.a * fade * 0.7)
               );
            }
         } else {
            this.target = null;
         }
      }
   }
}
