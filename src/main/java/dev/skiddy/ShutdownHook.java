package dev.skiddy;

import dev.skiddy.event.HudRenderEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.module.impl.HUD;

public class ShutdownHook {
   @Subscribe(priority = 4)
   public void onHudRender(HudRenderEvent event) {
      if (SkiddyClient.skiddyClient != null) {
         HUD hud = HUD.get();
         if (hud != null) {
            if (!hud.isEnabled() || SkiddyClient.minecraftClient.currentScreen == SkiddyClient.skiddyClient.clickGuiScreen) {
               hud.render(event);
            }
         }
      }
   }
}
