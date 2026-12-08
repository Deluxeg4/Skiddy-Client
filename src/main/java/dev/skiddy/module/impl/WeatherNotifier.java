package dev.skiddy.module.impl;

import dev.skiddy.event.HudRenderEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.PanelRenderer;
import dev.skiddy.hud.HudEditorRegistry;
import dev.skiddy.hud.HudSettingsPanel;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.WeatherState;
import dev.skiddy.render.Renderer3D;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.render.text.TextRenderer;
import dev.skiddy.setting.ColorPaletteSetting;
import dev.skiddy.setting.PositionSetting;
import dev.skiddy.setting.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.sound.SoundEvents;

public class WeatherNotifier extends Module {
   private static final Color TITLE = new Color(240, 240, 245);
   private static final Color DESCRIPTION = new Color(160, 160, 170, 220);
   private static final Color BAR = new Color(255, 255, 255, 40);
   private ColorPaletteSetting clearColor;
   private ColorPaletteSetting rainColor;
   private ColorPaletteSetting thunderColor;
   private PositionSetting position;
   private WeatherState current = null;
   private boolean showing = false;
   private long shownAt = 0L;
   private WeatherState announced = null;
   private final Color backgroundColor = new Color();
   private WeatherState weatherState;
   private long fontGeneration = -1L;
   private double layoutScale = -1.0;
   private double textWidth;

   @Override
   public void init() {
      this.setModuleInfo(132, -1, ModuleCategory.MISC);
      this.clearColor = new ColorPaletteSetting(41, 255, 200, 60);
      this.rainColor = new ColorPaletteSetting(138, 80, 150, 230);
      this.thunderColor = new ColorPaletteSetting(235, 220, 80, 80);
      this.position = new PositionSetting(224);
      this.addSettings(new Setting[]{this.clearColor, this.rainColor, this.thunderColor, this.position});
      HudSettingsPanel.register("Weather", this);
      HudEditorRegistry.setListener("Weather", this.position::set);
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.current = null;
      this.showing = false;
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.current = null;
      this.showing = false;
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.world != null) {
         ClientWorld world = this.client.world;
         WeatherState weather;
         if (world.isThundering()) {
            weather = WeatherState.THUNDER;
         } else if (this.client.world.isRaining()) {
            weather = WeatherState.RAIN;
         } else {
            weather = WeatherState.CLEAR;
         }

         if (this.current == null) {
            this.current = weather;
         } else {
            if (weather != this.current) {
               this.announced = weather;
               this.showing = true;
               this.shownAt = System.currentTimeMillis();
               if (this.client.player != null) {
                  this.client.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0F, 1.0F);
               }

               this.current = weather;
            }
         }
      }
   }

   @Subscribe
   public void onHudRender(HudRenderEvent event) {
      if (this.showing && this.announced != null) {
         long elapsed = System.currentTimeMillis() - this.shownAt;
         if (elapsed > 10000L) {
            this.showing = false;
         } else {
            float alpha;
            if (elapsed < 250L) {
               alpha = (float)elapsed / 250.0F;
            } else if (elapsed > 9750L) {
               alpha = 1.0F - (float)(elapsed - 9750L) / 250.0F;
            } else {
               alpha = 1.0F;
            }

            if (!(alpha <= 0.0F)) {
               DrawContext context = event.context;
               double scale = this.client.getWindow().getScaleFactor();
               TextRenderer textRenderer = TextRenderer.get();
               double halfScale = scale / 2.0;
               long fontStamp = FontManager.getGeneration();
               if (this.weatherState != this.announced || this.fontGeneration != fontStamp || this.layoutScale != halfScale) {
                  this.weatherState = this.announced;
                  this.fontGeneration = fontStamp;
                  this.layoutScale = halfScale;
                  this.textWidth = Math.max(
                        textRenderer.getWidth(this.announced.displayName, false, halfScale),
                        textRenderer.getWidth(this.announced.description, false, halfScale)
                     )
                     / scale;
               }

               double textWidth = this.textWidth;
               int screenWidth = this.client.getWindow().getScaledWidth();
               int screenHeight = this.client.getWindow().getScaledHeight();
               int width = Math.min(screenWidth - 4, Math.max(170, (int)Math.ceil(textWidth) + 52));
               int height = 48;
               if (width > 48 && screenHeight >= height + 4) {
                  int preferredX = this.position.isSet() ? this.position.resolveX(width, screenWidth) : (screenWidth - width) / 2;
                  int preferredY = this.position.isSet() ? this.position.resolveY(height, screenHeight) : 8;
                  int x = Math.max(0, Math.min(preferredX, screenWidth - width));
                  int y = Math.max(0, Math.min(preferredY, screenHeight - height));
                  HudEditorRegistry.register("Weather", x, y, width, height);
                  double textScale = halfScale * Math.min(1.0, (width - 48) / Math.max(1.0, textWidth));
                  double textHeight = textRenderer.getHeight(false, textScale);

                  Color accent = switch (this.announced) {
                     case CLEAR -> this.clearColor.getColor();
                     case RAIN -> this.rainColor.getColor();
                     case THUNDER -> this.thunderColor.getColor();
                  };
                  GuiRenderer renderer = GuiRenderer.INSTANCE;
                  boolean previousFlag = Renderer3D.worldProjectionActive;

                  try {
                     renderer.begin(context);

                     try {
                        PanelRenderer.drawGlass(x * scale, y * scale, (x + width) * scale, (y + height) * scale, 16.0 * scale, HUD.panelColor(), alpha);
                        renderer.pushAlphaStack(alpha);
                        Color iconBackground = this.backgroundColor.set(accent).setA(24);
                        renderer.fillRoundedRect(iconBackground, (x + 6) * scale, (y + 8) * scale, (x + 32) * scale, (y + 34) * scale, 9.0 * scale);
                        double textX = (x + 36) * scale;
                        double textY = (y + 9) * scale + (12.0 * scale - textHeight) / 2.0;
                        renderer.drawText(this.announced.displayName, textX, textY, TITLE, textScale);
                        renderer.drawText(this.announced.description, textX, textY + 12.0 * scale, DESCRIPTION, textScale);
                        double barX = (x + 12) * scale;
                        double barY = (y + height - 14) * scale;
                        double barWidth = (width - 24) * scale;
                        renderer.fillRoundedRect(BAR, barX, barY, barX + barWidth, barY + 2.0 * scale, scale);
                        double remaining = Math.clamp(1.0 - elapsed / 10000.0, 0.0, 1.0);
                        if (remaining > 0.0) {
                           renderer.fillRoundedRect(accent, barX, barY, barX + barWidth * remaining, barY + 2.0 * scale, scale);
                        }
                     } finally {
                        renderer.end();
                     }

                     Renderer3D.worldProjectionActive = false;
                     context.drawItem(this.announced.icon, x + 11, y + 12);
                  } finally {
                     Renderer3D.worldProjectionActive = previousFlag;
                  }
               }
            }
         }
      }
   }
}
