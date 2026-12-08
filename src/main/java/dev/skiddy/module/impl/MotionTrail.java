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
import dev.skiddy.util.ColorUtil;
import java.util.ArrayDeque;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.math.Vec3d;

public class MotionTrail extends Module {
   private final ArrayDeque<double[]> samples = new ArrayDeque<>();
   private ColorPaletteSetting color;
   private NumberSetting lifetime;
   private NumberSetting height;
   private BooleanSetting rainbow;

   @Override
   public void init() {
      this.setModuleInfo(10, -1, ModuleCategory.RENDER);
      this.color = new ColorPaletteSetting(1, 110, 170, 255, 200);
      this.lifetime = new NumberSetting(2, 0.2, 3.0, 1.0, 0.1);
      this.height = new NumberSetting(3, 0.1, 2.0, 1.0, 0.1);
      this.rainbow = new BooleanSetting(4, false);
      this.addSettings(new Setting[]{this.color, this.lifetime, this.height, this.rainbow});
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.samples.clear();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.samples.clear();
   }

   @Subscribe
   public void onRender3D(Render3DEvent event) {
      if (this.client.player != null && this.client.world != null) {
         ClientPlayerEntity player = this.client.player;
         boolean firstPerson = this.client.options.getPerspective() == Perspective.FIRST_PERSON;
         long now = System.currentTimeMillis();
         long lifeMs = (long)(this.lifetime.getValue() * 1000.0);
         Vec3d pos = player.getLerpedPos(event.tickDelta);
         double[] last = this.samples.peekFirst();
         if (last == null || Math.hypot(last[0] - pos.x, Math.hypot(last[1] - pos.y, last[2] - pos.z)) >= 0.08) {
            this.samples.addFirst(new double[]{pos.x, pos.y, pos.z, now});
         }

         while (!this.samples.isEmpty() && now - (long)((double[])this.samples.peekLast())[3] > lifeMs) {
            this.samples.pollLast();
         }

         if (this.samples.size() >= 2) {
            Renderer3D r = event.renderer;
            Color base = this.color.getColor();
            double h = this.height.getValue();
            Color c0 = new Color(0, 0, 0, 0);
            Color c1 = new Color(0, 0, 0, 0);
            double[] prev = new double[]{pos.x, pos.y, pos.z, now};
            int index = 0;

            for (double[] cur : this.samples) {
               index++;
               double a0 = 1.0 - (now - prev[3]) / lifeMs;
               double a1 = 1.0 - (now - cur[3]) / lifeMs;
               boolean skip = firstPerson && Math.hypot(cur[0] - pos.x, cur[2] - pos.z) < 1.2;
               if (!skip) {
                  int r0 = base.r;
                  int g0 = base.g;
                  int b0 = base.b;
                  if (this.rainbow.isValue()) {
                     Color rb = ColorUtil.rainbow(index, 255);
                     r0 = rb.r;
                     g0 = rb.g;
                     b0 = rb.b;
                  }

                  c0.set(r0, g0, b0, Fx.clamp((int)(base.a * a0)));
                  c1.set(r0, g0, b0, Fx.clamp((int)(base.a * a1)));
                  Fx.quad(r, prev[0], prev[1], prev[2], prev[0], prev[1] + h, prev[2], cur[0], cur[1] + h, cur[2], cur[0], cur[1], cur[2], c0, c0, c1, c1);
               }

               prev = cur;
            }
         }
      }
   }
}
