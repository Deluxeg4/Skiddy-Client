package dev.skiddy.hud.element;

import dev.skiddy.gui.GlassRenderer;
import dev.skiddy.hud.HudElement;
import dev.skiddy.hud.HudElementRenderer;
import dev.skiddy.module.impl.HUD;
import dev.skiddy.render.Renderer2D;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.render.text.TextRenderer;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.ColorPaletteSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.PositionSetting;
import dev.skiddy.util.ColorUtil;
import dev.skiddy.util.NumberUtil;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

public class RadarElement implements HudElement {
   private static final Color CROSSHAIR = new Color(255, 255, 255, 50);
   private static final Color RING = new Color(255, 255, 255, 30);
   private static final Color LETTER = new Color(255, 255, 255, 100);
   private static final Color HEAD_BACKGROUND = new Color(12, 14, 20, 230);
   private static final String NAME = "Radar";
   private final BooleanSetting enabled;
   private final NumberSetting size;
   private final NumberSetting range;
   private final NumberSetting opacity;
   private final BooleanSetting rainbow;
   private final ColorPaletteSetting color;
   private final PositionSetting position;
   private final Map<UUID, RadarDot> dots = new HashMap<>();
   private int frame;
   private final Color ringColor = new Color(0, 0, 0, 0);
   private final Color backgroundColor = new Color(0, 0, 0, 0);
   private final Color northColor = new Color(0, 0, 0, 0);
   private final Color headBorderColor = new Color(0, 0, 0, 0);
   private final Color dotColor = new Color(0, 0, 0, 0);
   private long fontGeneration = -1L;
   private float northWidth;
   private float southWidth;
   private float eastWidth;
   private float westWidth;

   public RadarElement(
      BooleanSetting enabled,
      NumberSetting size,
      NumberSetting range,
      NumberSetting opacity,
      BooleanSetting rainbow,
      ColorPaletteSetting color,
      PositionSetting position
   ) {
      this.enabled = enabled;
      this.size = size;
      this.range = range;
      this.opacity = opacity;
      this.rainbow = rainbow;
      this.color = color;
      this.position = position;
   }

   @Override
   public void render(HUD hud, DrawContext context, int screenWidth, int screenHeight) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (this.enabled.isValue()) {
         if (client.player != null) {
            if (client.world != null) {
               float radius = this.size.getFloat();
               float size = radius * 2.0F;
               float x = hud.resolveX(this.position, 20.0F, size);
               float y = hud.resolveY(this.position, 120.0F, size);
               float centerX = x + radius;
               float centerY = y + radius;
               hud.registerElement("Radar", x, y, size, size);
               Color accent = this.rainbow.isValue() ? ColorUtil.rainbow(2, 255) : this.color.getColor();
               Color shadow = HudElementRenderer.TRANSPARENT;
               GlassRenderer.drawPanel(
                  centerX - radius - 1.0F,
                  centerY - radius - 1.0F,
                  centerX + radius + 1.0F,
                  centerY + radius + 1.0F,
                  radius + 1.0F,
                  radius + 1.0F,
                  radius + 1.0F,
                  radius + 1.0F,
                  this.ringColor.set(accent).setA(100),
                  shadow,
                  shadow,
                  0.0,
                  false
               );
               GlassRenderer.drawPanel(
                  centerX - radius,
                  centerY - radius,
                  centerX + radius,
                  centerY + radius,
                  radius,
                  radius,
                  radius,
                  radius,
                  this.backgroundColor.set(20, 20, 30, (int)(this.opacity.getFloat() * 100.0F)),
                  shadow,
                  shadow,
                  0.0,
                  true
               );
               float crossHalf = radius * 0.85F;
               Renderer2D.fillBox((int)(centerX - crossHalf), (int)centerY, (int)(centerX + crossHalf), (int)centerY + 1, CROSSHAIR.getPacked());
               Renderer2D.fillBox((int)centerX, (int)(centerY - crossHalf), (int)centerX + 1, (int)(centerY + crossHalf), CROSSHAIR.getPacked());

               for (int ring = 1; ring <= 2; ring++) {
                  float ringRadius = (radius - 10.0F) * ring / 2.0F;
                  GlassRenderer.drawPanel(
                     centerX - ringRadius,
                     centerY - ringRadius,
                     centerX + ringRadius,
                     centerY + ringRadius,
                     ringRadius,
                     ringRadius,
                     ringRadius,
                     ringRadius,
                     RING,
                     shadow,
                     shadow,
                     0.0,
                     false
                  );
               }

               this.renderCompass(client, centerX, centerY, radius, accent);
               this.drawPlayers(context, client, centerX, centerY, radius, accent);
               Color dotColor = this.rainbow.isValue() ? ColorUtil.rainbow(2, 255) : this.color.getColor();
               GlassRenderer.drawPanel(
                  centerX - 6.0F,
                  centerY - 6.0F,
                  centerX + 6.0F,
                  centerY + 6.0F,
                  6.0,
                  6.0,
                  6.0,
                  6.0,
                  this.dotColor.set(dotColor).setA(120),
                  shadow,
                  shadow,
                  0.0,
                  false
               );
               GlassRenderer.drawPanel(centerX - 4.0F, centerY - 4.0F, centerX + 4.0F, centerY + 4.0F, 4.0, 4.0, 4.0, 4.0, dotColor, shadow, shadow, 0.0, false);
            }
         }
      }
   }

   private void renderCompass(MinecraftClient client, float centerX, float centerY, float radius, Color accent) {
      Color northColor = this.northColor.set(accent).setA(200);
      this.measureLetters();
      float letterRadius = radius - 14.0F;
      float yaw = client.player.getYaw();
      float angle = (float)Math.toRadians(yaw);
      drawLetter("N", this.northWidth, angle, centerX, centerY, letterRadius, northColor);
      drawLetter("S", this.southWidth, angle + (float) Math.PI, centerX, centerY, letterRadius, LETTER);
      drawLetter("E", this.eastWidth, angle - (float) (Math.PI / 2), centerX, centerY, letterRadius, LETTER);
      drawLetter("W", this.westWidth, angle + (float) (Math.PI / 2), centerX, centerY, letterRadius, LETTER);
   }

   private static void drawLetter(String letter, float width, float angle, float centerX, float centerY, float distance, Color color) {
      float x = centerX + (float)(Math.sin(angle) * distance);
      float y = centerY + (float)(Math.cos(angle) * distance);
      double textY = (int)(y - TextRenderer.get().getHeight() / 2.0);
      TextRenderer.get().draw(letter, (int)(x - width / 2.0F), textY, color, false);
   }

   private void measureLetters() {
      long fontVersion = FontManager.getGeneration();
      if (this.fontGeneration != fontVersion) {
         this.fontGeneration = fontVersion;
         this.northWidth = (int)TextRenderer.get().getWidth("N");
         this.southWidth = (int)TextRenderer.get().getWidth("S");
         this.eastWidth = (int)TextRenderer.get().getWidth("E");
         this.westWidth = (int)TextRenderer.get().getWidth("W");
      }
   }

   private void drawPlayers(DrawContext context, MinecraftClient client, float centerX, float centerY, float radius, Color accent) {
      this.frame++;
      Vec3d self = client.player.getEntityPos();
      double yaw = Math.toRadians(client.player.getYaw());
      double cos = Math.cos(yaw);
      double sin = Math.sin(yaw);
      float range = this.range.getFloat();
      double rangeSq = (double)range * range;
      double scale = (radius - 15.0F) / range;
      double inner = radius - 15.0F;
      double innerSq = inner * inner;
      int inRange = 0;
      List<AbstractClientPlayerEntity> players = client.world.getPlayers();

      for (int i = 0; i < players.size(); i++) {
         PlayerEntity player = players.get(i);
         if (player != client.player) {
            Vec3d pos = player.getEntityPos();
            double dx = pos.x - self.x;
            double dy = pos.y - self.y;
            double dz = pos.z - self.z;
            double distanceSq = dx * dx + dy * dy + dz * dz;
            if (!(distanceSq > rangeSq)) {
               inRange++;
               double forward = dx * cos + dz * sin;
               double side = dz * cos - dx * sin;
               float targetY = (float)(centerY - side * scale);
               float targetX = (float)(centerX - forward * scale);
               RadarDot dot = this.dotFor(player, targetX, targetY);
               double offsetX = dot.x - centerX;
               double offsetY = dot.y - centerY;
               if (offsetX * offsetX + offsetY * offsetY <= innerSq) {
                  this.renderHead(context, client, player, dot.x, dot.y, accent);
               }
            }
         }
      }

      if (this.dots.size() > inRange) {
         this.removeStaleDots();
      }
   }

   private RadarDot dotFor(PlayerEntity player, float targetX, float targetY) {
      UUID uuid = player.getUuid();
      RadarDot dot = this.dots.get(uuid);
      if (dot == null) {
         dot = new RadarDot();
         dot.x = targetX;
         dot.y = targetY;
         this.dots.put(uuid, dot);
      } else {
         dot.x = (float)NumberUtil.lerp(0.15, dot.x, targetX);
         dot.y = (float)NumberUtil.lerp(0.15, dot.y, targetY);
      }

      dot.frame = this.frame;
      return dot;
   }

   private void removeStaleDots() {
      Iterator<RadarDot> iterator = this.dots.values().iterator();

      while (iterator.hasNext()) {
         if (iterator.next().frame != this.frame) {
            iterator.remove();
         }
      }
   }

   private void renderHead(DrawContext context, MinecraftClient client, PlayerEntity player, float x, float y, Color accent) {
      int left = Math.round(x - 8.0F);
      int top = Math.round(y - 8.0F);
      Renderer2D.fillRoundedRect(this.headBorderColor.set(accent).setA(110), left - 2, top - 2, left + 18, top + 18, 5.0);
      Renderer2D.fillRoundedRect(HEAD_BACKGROUND, left - 1, top - 1, left + 17, top + 17, 4.0);
      PlayerListEntry entry = client.getNetworkHandler() == null ? null : client.getNetworkHandler().getPlayerListEntry(player.getUuid());
      Identifier skin = entry != null ? entry.getSkinTextures().body().texturePath() : DefaultSkinHelper.getSkinTextures(player.getUuid()).body().texturePath();
      double scaleFactor = client.getWindow().getScaleFactor();
      context.getMatrices().pushMatrix();
      context.getMatrices().translate((float)(left / scaleFactor), (float)(top / scaleFactor));
      context.getMatrices().scale((float)(1.0 / scaleFactor), (float)(1.0 / scaleFactor));
      context.drawTexture(RenderPipelines.GUI_TEXTURED, skin, 0, 0, 8.0F, 8.0F, 16, 16, 8, 8, 64, 64);
      context.drawTexture(RenderPipelines.GUI_TEXTURED, skin, 0, 0, 40.0F, 8.0F, 16, 16, 8, 8, 64, 64);
      context.getMatrices().popMatrix();
   }
}
