package dev.skiddy.hud;

import dev.skiddy.gui.PanelRenderer;
import dev.skiddy.module.impl.HUD;
import dev.skiddy.render.Renderer2D;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.svg.SvgIconBaker;
import dev.skiddy.render.text.TextRenderer;
import dev.skiddy.setting.PositionSetting;

public class HudElementRenderer {
   public static final Color TRANSPARENT = new Color(0, 0, 0, 0);
   public static final Color FAINT_WHITE = new Color(255, 255, 255, 40);

   private HudElementRenderer() {
   }

   public static void drawIcon(String icon, float x, float y, float size, Color color) {
      if (SvgIconBaker.isReady(icon)) {
         SvgIconBaker.draw(icon, x, y - 1.0F, size, color);
      }
   }

   public static float drawSeparator(HUD hud, float x, float y) {
      Renderer2D.fillBox((int)x, (int)(y + 4.0F), (int)(x + 2.0F), (int)(y + 26.0F - 4.0F), hud.getFaintColor());
      return x + 2.0F + 5.0F;
   }

   public static float drawPaddedSeparator(HUD hud, float x, float y) {
      float barX = x + 6.0F;
      Renderer2D.fillBox((int)barX, (int)(y + 4.0F), (int)(barX + 2.0F), (int)(y + 26.0F - 4.0F), hud.getFaintColor());
      return barX + 2.0F + 6.0F;
   }

   public static void drawTextElement(HUD hud, String icon, String text, float textWidth, PositionSetting position, String elementName) {
      boolean hasIcon = SvgIconBaker.isReady(icon);
      float iconWidth = hasIcon ? 30.0F : 0.0F;
      float padding = 20.0F + iconWidth;
      float width = padding + textWidth;
      float x = hud.resolveX(position, hud.nextSecondRowX(width), width);
      float y = hud.resolveY(position, 42.0F, 26.0F);
      hud.registerElement(elementName, x, y, width, 26.0F);
      hud.layoutElement(elementName, position, x, y, width, padding, text, null, null);
      PanelRenderer.drawGlass(x, y, x + width, y + 26.0F, 13.0, hud.getBackgroundTint());
      float contentX = x + 10.0F;
      float centerY = y + 13.0F;
      if (hasIcon) {
         drawIcon(icon, contentX, centerY - 9.0F, 18.0F, hud.getColor());
         contentX = drawSeparator(hud, contentX + 23.0F, y);
      }

      TextRenderer.get().draw(text, (int)contentX, (int)(centerY - TextRenderer.get().getHeight() / 2.0), hud.getHighlight(), false);
   }

   public static float toPixels(float value) {
      return value * 128.0F / 108.0F;
   }
}
