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
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;

public class HitParticles extends Module {
   private final List<HitParticles.Particle> particles = new ArrayList<>();
   private final Random random = new Random();
   private ColorPaletteSetting color;
   private NumberSetting count;
   private NumberSetting size;
   private NumberSetting lifetime;
   private BooleanSetting gravity;

   @Override
   public void init() {
      this.setModuleInfo(7, -1, ModuleCategory.RENDER);
      this.color = new ColorPaletteSetting(1, 255, 230, 120, 240);
      this.count = new NumberSetting(2, 4.0, 40.0, 14.0, 1.0);
      this.size = new NumberSetting(3, 0.01, 0.08, 0.035, 0.005);
      this.lifetime = new NumberSetting(4, 0.3, 2.0, 0.8, 0.1);
      this.gravity = new BooleanSetting(5, true);
      this.addSettings(new Setting[]{this.color, this.count, this.size, this.lifetime, this.gravity});
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.particles.clear();
   }

   @Subscribe
   public void onAttack(AttackEvent event) {
      if (this.client.crosshairTarget instanceof EntityHitResult entityHit) {
         Entity entity = entityHit.getEntity();
         Vec3d center = entity.getBoundingBox().getCenter();
         long now = System.currentTimeMillis();

         for (int i = 0; i < this.count.getInt(); i++) {
            double dx = this.random.nextGaussian();
            double dy = this.random.nextGaussian();
            double dz = this.random.nextGaussian();
            double len = Math.max(1.0E-4, Math.sqrt(dx * dx + dy * dy + dz * dz));
            double speed = 1.2 + this.random.nextDouble() * 2.2;
            HitParticles.Particle p = new HitParticles.Particle();
            p.x = center.x + dx / len * 0.2;
            p.y = center.y + dy / len * 0.2;
            p.z = center.z + dz / len * 0.2;
            p.vx = dx / len * speed;
            p.vy = dy / len * speed + 0.8;
            p.vz = dz / len * speed;
            p.born = now;
            this.particles.add(p);
         }
      }
   }

   @Subscribe
   public void onRender3D(Render3DEvent event) {
      if (!this.particles.isEmpty()) {
         Renderer3D r = event.renderer;
         Color base = this.color.getColor();
         long now = System.currentTimeMillis();
         double life = this.lifetime.getValue();
         double g = this.gravity.isValue() ? -6.0 : 0.0;
         Iterator<HitParticles.Particle> it = this.particles.iterator();

         while (it.hasNext()) {
            HitParticles.Particle p = it.next();
            double age = (now - p.born) / 1000.0;
            if (age >= life) {
               it.remove();
            } else {
               double progress = age / life;
               double drag = 1.0 - 0.5 * progress;
               double x = p.x + p.vx * age * drag;
               double y = p.y + p.vy * age * drag + 0.5 * g * age * age;
               double z = p.z + p.vz * age * drag;
               double radius = this.size.getValue() * (1.0 - 0.6 * progress);
               int a = (int)(base.a * (1.0 - progress));
               Fx.orb(r, x, y, z, radius * 1.8, base, a / 5, a / 10);
               Fx.orb(r, x, y, z, radius, base, a, a * 2 / 3);
            }
         }
      }
   }

   private static final class Particle {
      double x;
      double y;
      double z;
      double vx;
      double vy;
      double vz;
      long born;
   }
}
