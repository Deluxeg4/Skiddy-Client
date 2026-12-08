package dev.skiddy.hud.element;

import dev.skiddy.hud.HudElement;
import dev.skiddy.hud.HudElementRenderer;
import dev.skiddy.module.impl.HUD;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.render.text.TextRenderer;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.PositionSetting;
import net.minecraft.client.gui.DrawContext;

public class TpsElement implements HudElement {
   private final BooleanSetting enabled;
   private final PositionSetting position;
   private double lastTps = Double.NaN;
   private String text = "";
   private float textWidth;
   private long fontVersion = -1L;

   public TpsElement(BooleanSetting enabled, PositionSetting position) {
      this.enabled = enabled;
      this.position = position;
   }

   @Override
   public void render(HUD hud, DrawContext context, int screenWidth, int screenHeight) {
      if (this.enabled.isValue()) {
         double tps = Math.round(hud.getServerTps() * 10.0) / 10.0;
         long fontVersion = FontManager.getGeneration();
         if (this.lastTps != tps || this.fontVersion != fontVersion) {
            this.lastTps = tps;
            this.fontVersion = fontVersion;
            this.text = tps + " Ticks";
            this.textWidth = (int)TextRenderer.get().getWidth(this.text);
         }

         HudElementRenderer.drawTextElement(hud, "ticks", this.text, this.textWidth, this.position, "TPS");
      }
   }
}
