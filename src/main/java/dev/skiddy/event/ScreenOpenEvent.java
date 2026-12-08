package dev.skiddy.event;

import net.minecraft.client.gui.screen.Screen;

public class ScreenOpenEvent extends CancellableEvent {
   public Screen screen;

   public ScreenOpenEvent(Screen screen) {
      this.screen = screen;
   }
}
