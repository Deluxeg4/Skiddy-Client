package dev.skiddy.event;

import net.minecraft.client.gui.DrawContext;

public class HudRenderEvent implements Event {
   public DrawContext context;
   public float tickDelta;

   public HudRenderEvent(DrawContext drawContext, float tickDelta) {
      this.context = drawContext;
      this.tickDelta = tickDelta;
   }
}
