package dev.skiddy.util;

public interface KeyBindingAccess {
   boolean isPhysicallyPressed();

   void syncPressedState();
}
