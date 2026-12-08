package dev.skiddy.gui;

import dev.skiddy.render.BlurRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public interface CustomGuiRenderer {
   void renderGui(DrawContext var1, int var2, int var3, float var4);

   default boolean wantsBlur() {
      return true;
   }

   default boolean hasOverlay() {
      return false;
   }

   default void renderOverlay(DrawContext context, int mouseX, int mouseY) {
   }

   static boolean shouldBlur(MinecraftClient client) {
      if (client.world != null && client.player != null && !client.options.hudHidden) {
         return !(client.currentScreen instanceof CustomGuiRenderer renderer) ? false : renderer.wantsBlur() && BlurRenderer.isEnabled();
      } else {
         return false;
      }
   }
}
