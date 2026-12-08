package dev.skiddy.hud.element;

import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.render.text.FontManager;

public class TargetHudState {
   private String text;
   private double size = -1.0;
   private long fontGeneration = -1L;
   private double textWidth;

   public double measureWidth(GuiRenderer renderer, String text, double size) {
      long fontGeneration = FontManager.getGeneration();
      if (text != this.text || size != this.size || fontGeneration != this.fontGeneration) {
         this.text = text;
         this.size = size;
         this.fontGeneration = fontGeneration;
         this.textWidth = renderer.textWidth(text, size);
      }

      return this.textWidth;
   }
}
