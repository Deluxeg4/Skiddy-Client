package dev.skiddy.module.impl;

import dev.skiddy.event.HudRenderEvent;
import dev.skiddy.event.Render3DEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.PlayerEspShape;
import dev.skiddy.module.impl.mode.PlayerEspSide;
import dev.skiddy.module.impl.mode.TracerOrigin;
import dev.skiddy.render.BoxRenderMode;
import dev.skiddy.render.Renderer2D;
import dev.skiddy.render.Renderer3D;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.ColorPaletteSetting;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.ColorUtil;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class PlayerESP extends Module {
   private EnumSetting<PlayerEspShape> mode;
   private NumberSetting alpha;
   private NumberSetting lineWidth;
   private BooleanSetting fillRect;
   private NumberSetting thickness;
   private BooleanSetting tracers;
   private BooleanSetting flashOnDamage;
   private EnumSetting<TracerOrigin> tracerY;
   private EnumSetting<PlayerEspSide> healthbarPosition;
   private ColorPaletteSetting outlineColor;
   private ColorPaletteSetting rectFill;
   private ColorPaletteSetting healthBarBackground;
   private ColorPaletteSetting healthBarColor;
   private final Map<UUID, float[]> smoothedBoxes = new HashMap<>();
   private final Set<UUID> seenPlayers = new HashSet<>();
   private final Matrix4f savedProjection = new Matrix4f();
   private final Color fillColor = new Color();
   private final Color accentColor = new Color();
   private final Color hurtColor = new Color();
   private final Color rectFillColor = new Color();
   private final Color labelBackground = new Color();
   private final Color healthColor = new Color();

   @Override
   public void init() {
      this.setModuleInfo(21, -1, ModuleCategory.RENDER);
      this.mode = new EnumSetting<>(106, PlayerEspShape.Box, PlayerEspShape.class);
      this.alpha = new NumberSetting(68, 0.0, 255.0, 100.0, 1.0);
      this.lineWidth = new NumberSetting(232, 1.0, 10.0, 1.0, 1.0);
      this.fillRect = new BooleanSetting(249, false);
      this.thickness = new NumberSetting(241, 0.1, 5.0, 0.4, 0.1);
      this.tracers = new BooleanSetting(187, false);
      this.flashOnDamage = new BooleanSetting(53, true);
      this.tracerY = new EnumSetting<>(199, TracerOrigin.Crosshair, TracerOrigin.class);
      this.healthbarPosition = new EnumSetting<>(240, PlayerEspSide.Left, PlayerEspSide.class);
      this.outlineColor = new ColorPaletteSetting(210, 255, 100, 180);
      this.rectFill = new ColorPaletteSetting(227, 50, 50, 140);
      this.healthBarBackground = new ColorPaletteSetting(88, 30, 30, 30);
      this.healthBarColor = new ColorPaletteSetting(230, 255, 255, 255);
      this.alpha.setVisibility(this::isBox);
      this.lineWidth.setVisibility(this::isBox);
      this.fillRect.setVisibility(this::isRect);
      this.thickness.setVisibility(this::isRect);
      this.flashOnDamage.setVisibility(this::isRect);
      this.tracerY.setVisibility(this::rectTracers);
      this.healthbarPosition.setVisibility(this::isRect);
      this.outlineColor.setVisibility(this::isRect);
      this.rectFill.setVisibility(this::isRect);
      this.healthBarBackground.setVisibility(this::isRect);
      this.healthBarColor.setVisibility(this::isRect);
      Setting[] settings = new Setting[]{
         this.mode,
         this.alpha,
         this.lineWidth,
         this.fillRect,
         this.thickness,
         this.tracers,
         this.flashOnDamage,
         this.tracerY,
         this.healthbarPosition,
         this.outlineColor,
         this.rectFill,
         this.healthBarBackground,
         this.healthBarColor
      };
      this.addSettings(settings);
   }

   @Subscribe
   public void onRender3D(Render3DEvent event) {
      if (this.mode.is(PlayerEspShape.Box)) {
         if (this.client.world != null && this.client.player != null) {
            float tickDelta = event.tickDelta;
            Color baseColor = ColorUtil.accent(this.alpha.getInt(), 1);
            Color fillColor = this.fillOf(this.fillColor, baseColor);
            Color lineColor = this.tracers.isValue() ? this.accentColor.set(ColorUtil.accent(255, 1)) : null;

            for (PlayerEntity player : this.client.world.getPlayers()) {
               if (player != this.client.player) {
                  double x = MathHelper.lerp(tickDelta, player.lastRenderX, player.getX());
                  double y = MathHelper.lerp(tickDelta, player.lastRenderY, player.getY());
                  double z = MathHelper.lerp(tickDelta, player.lastRenderZ, player.getZ());
                  Box box = player.getBoundingBox();
                  double offsetX = x - player.getX();
                  double offsetY = y - player.getY();
                  double offsetZ = z - player.getZ();
                  event.renderer
                     .box(
                        (float)(box.minX + offsetX),
                        (float)(box.minY + offsetY),
                        (float)(box.minZ + offsetZ),
                        (float)(box.maxX + offsetX),
                        (float)(box.maxY + offsetY),
                        (float)(box.maxZ + offsetZ),
                        fillColor,
                        fillColor,
                        BoxRenderMode.Sides,
                        0
                     );
                  if (this.tracers.isValue()) {
                     event.renderer
                        .line(Renderer3D.cameraOrigin.x, Renderer3D.cameraOrigin.y, Renderer3D.cameraOrigin.z, x, y + player.getHeight() / 2.0F, z, lineColor);
                  }
               }
            }
         }
      }
   }

   @Subscribe
   public void onHudRender(HudRenderEvent event) {
      if (this.mode.is(PlayerEspShape.Rect)) {
         if (this.client.world != null && this.client.player != null) {
            float tickDelta = event.tickDelta;
            double scale = this.client.getWindow().getScaleFactor();
            float screenWidth = (float)(this.client.getWindow().getFramebufferWidth() / scale);
            float screenHeight = (float)(this.client.getWindow().getFramebufferHeight() / scale);
            this.savedProjection.set(Renderer3D.projectionMatrix);
            boolean savedProjectionFlag = Renderer3D.worldProjectionActive;
            Renderer3D.useFramebufferProjection();
            Renderer2D.COLORED.beginBatch();
            this.seenPlayers.clear();

            for (PlayerEntity player : this.client.world.getPlayers()) {
               this.seenPlayers.add(player.getUuid());
            }

            this.smoothedBoxes.keySet().retainAll(this.seenPlayers);

            for (PlayerEntity player : this.client.world.getPlayers()) {
               if (player != this.client.player) {
                  double x = MathHelper.lerp(tickDelta, player.lastRenderX, player.getX());
                  double y = MathHelper.lerp(tickDelta, player.lastRenderY, player.getY());
                  double z = MathHelper.lerp(tickDelta, player.lastRenderZ, player.getZ());
                  float height = player.getHeight();
                  Vector3f feet = Renderer3D.project(x, y, z);
                  Vector3f head = Renderer3D.project(x, y + height, z);
                  if (feet != null && head != null) {
                     float top = Math.min(head.y, feet.y);
                     float bottom = Math.max(head.y, feet.y);
                     float centerX = (feet.x + head.x) / 2.0F;
                     float boxHeight = bottom - top;
                     if (!(boxHeight < 2.0F) && !(boxHeight > Math.min(screenWidth, screenHeight) * 0.75F)) {
                        float aspect = player.getWidth() / player.getHeight();
                        float halfWidth = boxHeight * aspect / 2.0F;
                        float halfHeight = boxHeight / 2.0F;
                        float centerY = (top + bottom) / 2.0F;
                        UUID uuid = player.getUuid();
                        float[] smoothed = this.smoothedBoxes.get(uuid);
                        if (smoothed != null) {
                           float widthRatio = smoothed[0] > 0.0F ? halfWidth / smoothed[0] : 1.0F;
                           float heightRatio = smoothed[1] > 0.0F ? halfHeight / smoothed[1] : 1.0F;
                           boolean jumped = widthRatio > 2.0F || widthRatio < 0.5F || heightRatio > 2.0F || heightRatio < 0.5F;
                           if (!jumped) {
                              float smoothing = 0.15F;
                              halfWidth = MathHelper.lerp(smoothing, smoothed[0], halfWidth);
                              halfHeight = MathHelper.lerp(smoothing, smoothed[1], halfHeight);
                           }

                           smoothed[0] = halfWidth;
                           smoothed[1] = halfHeight;
                        } else {
                           this.smoothedBoxes.put(uuid, new float[]{halfWidth, halfHeight});
                        }

                        float left = centerX - halfWidth;
                        float right = centerX + halfWidth;
                        float upper = centerY - halfHeight;
                        float lower = centerY + halfHeight;
                        double x1 = left * scale;
                        double y1 = upper * scale;
                        double x2 = right * scale;
                        double y2 = lower * scale;
                        double rectHeight = y2 - y1;
                        double zero = 0.0;
                        double outlineWidth = rectHeight * this.thickness.getValue() * 0.008;
                        Color color = this.outlineColor.copyColor();
                        if (this.flashOnDamage.isValue() && player.hurtTime > 0) {
                           float hurtProgress = player.hurtTime / 10.0F;
                           color = this.hurtColor
                              .set(
                                 MathHelper.lerp(hurtProgress, color.r, 255),
                                 MathHelper.lerp(hurtProgress, color.g, 50),
                                 MathHelper.lerp(hurtProgress, color.b, 50),
                                 color.a
                              );
                        }

                        if (this.fillRect.isValue()) {
                           Renderer2D.fillRoundedRect(
                              this.rectFillColor.set(this.rectFill.copyColor()).setA(Math.min(this.rectFill.copyColor().a, 80)),
                              x1,
                              y1,
                              x2,
                              y2,
                              zero,
                              zero,
                              zero,
                              zero
                           );
                        }

                        Renderer2D.drawRoundedOutline(color, x1, y1, x2, y2, zero, zero, zero, zero, outlineWidth);
                        if (!this.healthbarPosition.is(PlayerEspSide.Off)) {
                           double screenWidthScaled = screenWidth * scale;
                           double screenHeightScaled = screenHeight * scale;
                           double rectWidth = x2 - x1;
                           if (rectHeight < screenHeightScaled * 0.85 && rectWidth < screenWidthScaled * 0.85) {
                              float health = MathHelper.clamp(player.getHealth() / player.getMaxHealth(), 0.0F, 1.0F);
                              Color background = this.labelBackground.set(this.healthBarBackground.getColor()).setA(180);
                              Color healthBase = this.healthBarColor.copyColor();
                              Color healthColor;
                              if (health > 0.5F) {
                                 healthColor = this.healthColor.set(MathHelper.lerp((health - 0.5F) * 2.0F, 255, 0), 255, 0, healthBase.a);
                              } else if (health > 0.25F) {
                                 healthColor = this.healthColor.set(255, MathHelper.lerp((health - 0.25F) * 4.0F, 200, 255), 0, healthBase.a);
                              } else {
                                 healthColor = this.healthColor.set(255, MathHelper.lerp(health * 4.0F, 0, 200), 0, healthBase.a);
                              }

                              if (this.healthbarPosition.is(PlayerEspSide.Top)) {
                                 double barThickness = Math.max(rectHeight * 0.018, 2.0 * scale);
                                 double barGap = barThickness * 1.3;
                                 double barLeft = Math.max(x1, 0.0);
                                 double barRight = Math.min(x2, screenWidthScaled);
                                 if (barRight <= barLeft) {
                                    continue;
                                 }

                                 double barLength = barRight - barLeft;
                                 double filledLength = barLength * health;
                                 double barTop = Math.max(y1 - barGap - barThickness, 0.0);
                                 Renderer2D.fillRoundedRect(background, barLeft, barTop, barRight, barTop + barThickness, 0.0, 0.0, 0.0, 0.0);
                                 if (filledLength > 0.0) {
                                    Renderer2D.fillRoundedRect(healthColor, barLeft, barTop, barLeft + filledLength, barTop + barThickness, 0.0, 0.0, 0.0, 0.0);
                                 }
                              } else {
                                 double barThickness = Math.max(rectHeight * 0.018, 2.0 * scale);
                                 double barGap = barThickness * 1.3;
                                 double barTop = Math.max(y1, 0.0);
                                 double barBottom = Math.min(y2, screenHeightScaled);
                                 if (barBottom <= barTop) {
                                    continue;
                                 }

                                 double barLength = barBottom - barTop;
                                 double filledLength = barLength * health;
                                 double barLeft = this.healthbarPosition.is(PlayerEspSide.Left)
                                    ? Math.max(x1 - barGap - barThickness, 0.0)
                                    : Math.min(x2 + barGap, screenWidthScaled - barThickness);
                                 Renderer2D.fillRoundedRect(background, barLeft, barTop, barLeft + barThickness, barBottom, 0.0, 0.0, 0.0, 0.0);
                                 if (filledLength > 0.0) {
                                    Renderer2D.fillRoundedRect(
                                       healthColor, barLeft, barBottom - filledLength, barLeft + barThickness, barBottom, 0.0, 0.0, 0.0, 0.0
                                    );
                                 }
                              }
                           }
                        }

                        if (this.tracers.isValue()) {
                           double tracerStartX = screenWidth / 2.0 * scale;

                           double tracerStartY = switch ((TracerOrigin)this.tracerY.getValue()) {
                              case Feet -> screenHeight * scale;
                              case Center -> screenHeight / 2.0 * scale;
                              default -> screenHeight / 2.0 * scale;
                           };
                           Renderer2D.COLORED.line(tracerStartX, tracerStartY, (x1 + x2) / 2.0, y2, color);
                        }
                     }
                  }
               }
            }

            Renderer2D.COLORED.endBatch();
            Renderer3D.projectionMatrix.set(this.savedProjection);
            Renderer3D.worldProjectionActive = savedProjectionFlag;
         }
      }
   }

   private Color fillOf(Color target, Color source) {
      int red = source.r;
      int green = source.g;
      int blue = source.b;
      if (red == 0 && green == 0 && blue == 0) {
         return target.set(3, 3, 3, source.a);
      }

      if (red > 0 && red < 3) {
         red = 3;
      }

      if (green > 0 && green < 3) {
         green = 3;
      }

      if (blue > 0 && blue < 3) {
         blue = 3;
      }

      return target.set(Math.min((int)(red / 0.7), 255), Math.min((int)(green / 0.7), 255), Math.min((int)(blue / 0.7), 255), source.a);
   }

   private boolean rectTracers() {
      return this.mode.is(PlayerEspShape.Rect) && this.tracers.isValue();
   }

   private boolean isRect() {
      return this.mode.is(PlayerEspShape.Rect);
   }

   private boolean isBox() {
      return this.mode.is(PlayerEspShape.Box);
   }
}
