package dev.skiddy.module.impl;

import dev.skiddy.event.AttackEvent;
import dev.skiddy.event.Render3DEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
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
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.EntityHitResult;

public class Shockwave extends Module {
   private final List<Shockwave.Wave> waves = new ArrayList<>();
   private ColorPaletteSetting color;
   private NumberSetting radius;
   private NumberSetting duration;
   private NumberSetting minFall;
   private BooleanSetting onAttack;
   private boolean airborne;
   private double peakY;

   @Override
   public void init() {
      this.setModuleInfo(8, -1, ModuleCategory.RENDER);
      this.color = new ColorPaletteSetting(1, 120, 200, 255, 230);
      this.radius = new NumberSetting(2, 1.0, 8.0, 3.5, 0.5);
      this.duration = new NumberSetting(3, 0.3, 2.0, 0.8, 0.1);
      this.minFall = new NumberSetting(4, 0.5, 6.0, 1.5, 0.5);
      this.onAttack = new BooleanSetting(5, false);
      this.addSettings(new Setting[]{this.color, this.radius, this.duration, this.minFall, this.onAttack});
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.waves.clear();
      this.airborne = false;
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.waves.clear();
   }

   private void spawn(double x, double y, double z, double strength) {
      Shockwave.Wave wave = new Shockwave.Wave();
      wave.x = x;
      wave.y = y;
      wave.z = z;
      wave.born = System.currentTimeMillis();
      wave.strength = strength;
      this.waves.add(wave);
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.player != null) {
         ClientPlayerEntity player = this.client.player;
         if (!player.isOnGround()) {
            if (!this.airborne) {
               this.airborne = true;
               this.peakY = player.getY();
            }

            this.peakY = Math.max(this.peakY, player.getY());
         } else if (this.airborne) {
            this.airborne = false;
            double drop = this.peakY - player.getY();
            if (drop >= this.minFall.getValue()) {
               this.spawn(player.getX(), player.getY(), player.getZ(), Math.min(1.0, 0.5 + drop / 10.0));
            }
         }
      }
   }

   @Subscribe
   public void onAttack(AttackEvent event) {
      if (this.onAttack.isValue()) {
         if (this.client.crosshairTarget instanceof EntityHitResult entityHit) {
            Entity entity = entityHit.getEntity();
            this.spawn(entity.getX(), entity.getY(), entity.getZ(), 0.7);
         }
      }
   }

   @Subscribe
   public void onRender3D(Render3DEvent event) {
      if (!this.waves.isEmpty()) {
         Renderer3D r = event.renderer;
         Color base = this.color.getColor();
         long now = System.currentTimeMillis();
         double life = this.duration.getValue();
         Iterator<Shockwave.Wave> it = this.waves.iterator();

         while (it.hasNext()) {
            Shockwave.Wave wave = it.next();
            double progress = (now - wave.born) / 1000.0 / life;
            if (progress >= 1.0) {
               it.remove();
            } else {
               double ease = 1.0 - Math.pow(1.0 - progress, 3.0);
               double outer = 0.2 + this.radius.getValue() * wave.strength * ease;
               double width = Math.max(0.05, 0.45 * (1.0 - progress));
               int a = (int)(base.a * (1.0 - progress));
               double y = wave.y + 0.03;
               Fx.band(r, wave.x, y, wave.z, Math.max(0.0, outer - width), outer, 64, 0.0, base, 0, a);
               Fx.band(r, wave.x, y, wave.z, outer, outer + 0.06, 64, 0.0, base, a, a / 3);
               Fx.band(r, wave.x, y, wave.z, Math.max(0.0, outer - width * 2.5), Math.max(0.0, outer - width), 64, 0.0, base, 0, a / 4);
            }
         }
      }
   }

   private static final class Wave {
      double x;
      double y;
      double z;
      long born;
      double strength;
   }
}
