package dev.skiddy.module.impl;

import dev.skiddy.event.Render3DEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.render.BoxRenderMode;
import dev.skiddy.render.Renderer3D;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.MobColorMapSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.MathHelper;

public class MobESP extends Module {
   private NumberSetting alpha;
   private BooleanSetting tracers;
   private MobColorMapSetting colors;
   private final Map<EntityType<?>, int[]> colorCache = new HashMap<>();

   @Override
   public void init() {
      this.setModuleInfo(228, -1, ModuleCategory.RENDER);
      this.alpha = new NumberSetting(162, 1.0, 255.0, 100.0, 1.0);
      this.tracers = new BooleanSetting(183, false);
      this.colors = new MobColorMapSetting();
      Setting[] settings = new Setting[]{this.alpha, this.tracers, this.colors};
      this.addSettings(settings);
   }

   @Subscribe
   public void onRender3D(Render3DEvent event) {
      if (this.client.world != null && this.client.player != null) {
         if (!this.colors.getEntries().isEmpty()) {
            float tickDelta = event.tickDelta;

            for (Entity entity : this.client.world.getEntities()) {
               if (entity != this.client.player) {
                  EntityType<?> type = entity.getType();
                  if (this.colors.contains(type)) {
                     Color color = this.colorFor(type, this.alpha.getInt());
                     double x = MathHelper.lerp(tickDelta, entity.lastRenderX, entity.getX());
                     double y = MathHelper.lerp(tickDelta, entity.lastRenderY, entity.getY());
                     double z = MathHelper.lerp(tickDelta, entity.lastRenderZ, entity.getZ());
                     float halfWidth = entity.getWidth() / 2.0F;
                     event.renderer
                        .box(
                           (float)x - halfWidth,
                           (float)y,
                           (float)z - halfWidth,
                           (float)x + halfWidth,
                           (float)y + entity.getHeight(),
                           (float)z + halfWidth,
                           color,
                           color,
                           BoxRenderMode.Sides,
                           0
                        );
                     if (this.tracers.isValue()) {
                        event.renderer
                           .line(
                              Renderer3D.cameraOrigin.x,
                              Renderer3D.cameraOrigin.y,
                              Renderer3D.cameraOrigin.z,
                              x,
                              y + entity.getHeight() / 2.0F,
                              z,
                              this.colorFor(type, 255)
                           );
                     }
                  }
               }
            }
         }
      }
   }

   private Color colorFor(EntityType<?> type, int alpha) {
      Color custom = this.colors.getColor(type);
      if (custom != null) {
         return new Color(custom.r, custom.g, custom.b, alpha);
      }

      int[] rgb = this.colorCache.get(type);
      if (rgb == null) {
         Random random = new Random(Registries.ENTITY_TYPE.getId(type).hashCode());
         rgb = new int[]{100 + random.nextInt(156), 100 + random.nextInt(156), 100 + random.nextInt(156)};
         this.colorCache.put(type, rgb);
      }

      return new Color(rgb[0], rgb[1], rgb[2], alpha);
   }
}
