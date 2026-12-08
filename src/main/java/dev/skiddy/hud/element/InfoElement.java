package dev.skiddy.hud.element;

import dev.skiddy.gui.PanelRenderer;
import dev.skiddy.hud.HudElement;
import dev.skiddy.hud.HudElementRenderer;
import dev.skiddy.module.impl.HUD;
import dev.skiddy.render.svg.SvgIconBaker;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.render.text.TextRenderer;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.PositionSetting;
import java.text.SimpleDateFormat;
import java.util.Date;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

public class InfoElement implements HudElement {
   private static final SimpleDateFormat TIME_FORMAT = new SimpleDateFormat("HH:mm:ss");
   private final BooleanSetting enabled;
   private final BooleanSetting showPlayer;
   private final BooleanSetting showFps;
   private final BooleanSetting showTime;
   private final PositionSetting position;
   private long timeSecond = -1L;
   private String timeText = "";
   private int fps = Integer.MIN_VALUE;
   private String fpsText = "";
   private String playerName = "";
   private String measuredFps = "";
   private String time = "";
   private float playerWidth;
   private float fpsWidth;
   private float timeWidth;
   private long fontGeneration = -1L;
   private Text name;
   private String nameText = "";

   public InfoElement(BooleanSetting enabled, BooleanSetting showPlayer, BooleanSetting showFps, BooleanSetting showTime, PositionSetting position) {
      this.enabled = enabled;
      this.showPlayer = showPlayer;
      this.showFps = showFps;
      this.showTime = showTime;
      this.position = position;
   }

   @Override
   public void render(HUD hud, DrawContext context, int screenWidth, int screenHeight) {
      MinecraftClient client = MinecraftClient.getInstance();
      boolean showPlayer = this.showPlayer.isValue() && client.player != null;
      boolean showFps = this.showFps.isValue();
      boolean showTime = this.showTime.isValue();
      boolean enabled = this.enabled.isValue();
      if (enabled && (showPlayer || showFps || showTime)) {
         String playerName = showPlayer ? this.nameText(client.player.getName()) : null;
         String fps = showFps ? this.fpsText(client.getCurrentFps()) : null;
         String time = showTime ? this.timeText() : null;
         this.measure(playerName, fps, time);
         float width = totalWidth(showPlayer, showFps, showTime, this.playerWidth, this.fpsWidth, this.timeWidth);
         float decorationWidth = width - (showPlayer ? this.playerWidth : 0.0F) - (showFps ? this.fpsWidth : 0.0F) - (showTime ? this.timeWidth : 0.0F);
         float x = hud.resolveX(this.position, hud.nextTopRowX(width), width);
         float y = hud.resolveY(this.position, 8.0F, 26.0F);
         hud.registerElement("Info", x, y, width, 26.0F);
         hud.layoutElement("Info", this.position, x, y, width, decorationWidth, playerName, fps, time);
         PanelRenderer.drawGlass(x, y, x + width, y + 26.0F, 13.0, hud.getBackgroundTint());
         renderParts(hud, x, y, showPlayer, showFps, showTime, playerName, fps, time, this.playerWidth, this.fpsWidth, this.timeWidth);
      }
   }

   private static float totalWidth(boolean showPlayer, boolean showFps, boolean showTime, float playerWidth, float fpsWidth, float timeWidth) {
      float width = 10.0F;
      boolean first = true;
      if (showPlayer) {
         width += partWidth("player", playerWidth);
         first = false;
      }

      if (showFps) {
         width += (first ? 0.0F : 14.0F) + partWidth("frame", fpsWidth);
         first = false;
      }

      if (showTime) {
         width += (first ? 0.0F : 14.0F) + partWidth("time", timeWidth);
      }

      return width + 10.0F;
   }

   private static float partWidth(String icon, float textWidth) {
      float iconWidth = SvgIconBaker.isReady(icon) ? 30.0F : 0.0F;
      return iconWidth + textWidth;
   }

   private static void renderParts(
      HUD hud,
      float x,
      float y,
      boolean showPlayer,
      boolean showFps,
      boolean showTime,
      String playerName,
      String fps,
      String time,
      float playerWidth,
      float fpsWidth,
      float timeWidth
   ) {
      float partX = x + 10.0F;
      float centerY = y + 13.0F;
      boolean first = true;
      if (showPlayer) {
         partX = renderPart(hud, "player", playerName, playerWidth, partX, centerY, y, first);
         first = false;
      }

      if (showFps) {
         partX = renderPart(hud, "frame", fps, fpsWidth, partX, centerY, y, first);
         first = false;
      }

      if (showTime) {
         renderPart(hud, "time", time, timeWidth, partX, centerY, y, first);
      }
   }

   private static float renderPart(HUD hud, String icon, String text, float textWidth, float x, float centerY, float y, boolean first) {
      float partX = first ? x : HudElementRenderer.drawPaddedSeparator(hud, x, y);
      if (SvgIconBaker.isReady(icon)) {
         HudElementRenderer.drawIcon(icon, partX, centerY - 9.0F, 18.0F, hud.getColor());
         partX = HudElementRenderer.drawSeparator(hud, partX + 23.0F, y);
      }

      TextRenderer.get().draw(text, (int)partX, (int)(centerY - TextRenderer.get().getHeight() / 2.0), hud.getHighlight(), false);
      return partX + textWidth;
   }

   private String fpsText(int fps) {
      if (this.fps != fps) {
         this.fps = fps;
         this.fpsText = fps + " Fps";
      }

      return this.fpsText;
   }

   private String timeText() {
      long second = System.currentTimeMillis() / 1000L;
      if (this.timeSecond != second) {
         this.timeSecond = second;
         this.timeText = TIME_FORMAT.format(new Date());
      }

      return this.timeText;
   }

   private String nameText(Text name) {
      if (this.name != name) {
         this.name = name;
         this.nameText = name.getString();
      }

      return this.nameText;
   }

   private void measure(String playerName, String fps, String time) {
      long fontVersion = FontManager.getGeneration();
      if (this.fontGeneration != fontVersion) {
         this.fontGeneration = fontVersion;
         this.playerName = "";
         this.measuredFps = "";
         this.time = "";
      }

      if (playerName != null && !playerName.equals(this.playerName)) {
         this.playerName = playerName;
         this.playerWidth = (int)TextRenderer.get().getWidth(playerName);
      }

      if (fps != null && !fps.equals(this.measuredFps)) {
         this.measuredFps = fps;
         this.fpsWidth = (int)TextRenderer.get().getWidth(fps);
      }

      if (time != null && !time.equals(this.time)) {
         this.time = time;
         this.timeWidth = (int)TextRenderer.get().getWidth(time);
      }
   }
}
