package dev.skiddy.hud.element;

import dev.skiddy.gui.PanelRenderer;
import dev.skiddy.hud.HudElement;
import dev.skiddy.module.impl.HUD;
import dev.skiddy.render.LogoTexture;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.render.text.TextRenderer;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.PositionSetting;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;

public class WatermarkElement implements HudElement {
   private final BooleanSetting enabled;
   private final BooleanSetting showText;
   private final PositionSetting position;
   private long fontGeneration = -1L;
   private float titleWidth;

   public WatermarkElement(BooleanSetting enabled, BooleanSetting showText, PositionSetting position) {
      this.enabled = enabled;
      this.showText = showText;
      this.position = position;
   }

   @Override
   public void render(HUD hud, DrawContext context, int screenWidth, int screenHeight) {
      if (this.enabled.isValue()) {
         boolean showLogo = LogoTexture.get() != null;
         boolean showText = this.showText.isValue() || !showLogo;
         float logoSize = 34.666668F;
         if (this.fontGeneration != FontManager.getGeneration()) {
            this.fontGeneration = FontManager.getGeneration();
            this.titleWidth = (float)TextRenderer.get().getWidth("SKIDDY+");
         }

         float width = 20.0F + (showLogo ? logoSize : 0.0F) + (showLogo && showText ? 5.0F : 0.0F) + (showText ? this.titleWidth : 0.0F);
         float widthWithoutText = width - (showText ? (int)this.titleWidth : 0);
         float x = hud.resolveX(this.position, hud.nextTopRowX(width), width);
         float y = hud.resolveY(this.position, 8.0F, 26.0F);
         hud.registerElement("Watermark", x, y, width, 26.0F);
         hud.layoutElement("Watermark", this.position, x, y, width, widthWithoutText, showText ? "SKIDDY+" : null, null, null);
         PanelRenderer.drawGlass(x, y, x + width, y + 26.0F, 13.0, hud.getBackgroundTint());
         float drawX = x + 10.0F;
         float centerY = y + 13.0F;
         if (showLogo) {
            context.drawTexture(
               RenderPipelines.GUI_TEXTURED, LogoTexture.get(), (int)drawX, (int)(centerY - 10.0F), 0.0F, 0.0F, Math.round(logoSize), 20, 208, 120, 208, 120
            );
            drawX += logoSize + 5.0F;
         }

         if (showText) {
            TextRenderer.get().draw("SKIDDY+", drawX, centerY - TextRenderer.get().getHeight() / 2.0, hud.getColor(), false);
         }
      }
   }
}
