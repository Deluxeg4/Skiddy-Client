package dev.skiddy.event;

import net.minecraft.client.input.KeyInput;

public class KeyInputEvent extends CancellableEvent {
   public KeyInput input;
   public int action;
   public long windowHandle;

   public KeyInputEvent(KeyInput keyInput, long windowHandle, int action) {
      this.input = keyInput;
      this.windowHandle = windowHandle;
      this.action = action;
   }
}
