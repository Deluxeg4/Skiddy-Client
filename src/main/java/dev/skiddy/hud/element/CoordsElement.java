package dev.skiddy.hud.element;

import dev.skiddy.hud.HudElement;
import dev.skiddy.hud.HudElementRenderer;
import dev.skiddy.module.impl.HUD;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.render.text.TextRenderer;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.PositionSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public class CoordsElement implements HudElement {
   private final BooleanSetting enabled;
   private final PositionSetting position;
   private long lastX = Long.MIN_VALUE;
   private long lastY = Long.MIN_VALUE;
   private long lastZ = Long.MIN_VALUE;
   private String text = "";
   private float textWidth;
   private long fontVersion = -1L;

   public CoordsElement(BooleanSetting enabled, PositionSetting position) {
      this.enabled = enabled;
      this.position = position;
   }

   @Override
   public void render(HUD hud, DrawContext context, int screenWidth, int screenHeight) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (this.enabled.isValue() && client.player != null) {
         long x = Math.round(client.player.getX());
         long y = Math.round(client.player.getY());
         long z = Math.round(client.player.getZ());
         long fontVersion = FontManager.getGeneration();
         if (this.lastX != x || this.lastY != y || this.lastZ != z || this.fontVersion != fontVersion) {
            this.lastX = x;
            this.lastY = y;
            this.lastZ = z;
            this.fontVersion = fontVersion;
            this.text = x + " | " + y + " | " + z;
            this.textWidth = (int)TextRenderer.get().getWidth(this.text);
         }

         HudElementRenderer.drawTextElement(hud, "compass", this.text, this.textWidth, this.position, "Coords");
      }
   }
}
