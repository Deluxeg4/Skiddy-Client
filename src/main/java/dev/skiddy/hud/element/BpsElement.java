package dev.skiddy.hud.element;

import dev.skiddy.hud.HudElement;
import dev.skiddy.hud.HudElementRenderer;
import dev.skiddy.module.impl.HUD;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.render.text.TextRenderer;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.PositionSetting;
import net.minecraft.client.gui.DrawContext;

public class BpsElement implements HudElement {
   private final BooleanSetting enabled;
   private final PositionSetting position;
   private double lastBps = Double.NaN;
   private String text = "";
   private float textWidth;
   private long fontVersion = -1L;

   public BpsElement(BooleanSetting enabled, PositionSetting position) {
      this.enabled = enabled;
      this.position = position;
   }

   @Override
   public void render(HUD hud, DrawContext context, int screenWidth, int screenHeight) {
      if (this.enabled.isValue()) {
         double bps = Math.round(hud.getBlocksPerSecond() * 10.0) / 10.0;
         long fontVersion = FontManager.getGeneration();
         if (this.lastBps != bps || this.fontVersion != fontVersion) {
            this.lastBps = bps;
            this.fontVersion = fontVersion;
            this.text = bps + " Bps";
            this.textWidth = (int)TextRenderer.get().getWidth(this.text);
         }

         HudElementRenderer.drawTextElement(hud, "bps", this.text, this.textWidth, this.position, "BPS");
      }
   }
}
