package dev.skiddy.event;

import net.minecraft.client.gui.Click;

public class MouseButtonEvent extends CancellableEvent {
   public Click click;
   public int action;
   public long windowHandle;

   public MouseButtonEvent(Click click, long windowHandle, int action) {
      this.click = click;
      this.windowHandle = windowHandle;
      this.action = action;
   }
}
