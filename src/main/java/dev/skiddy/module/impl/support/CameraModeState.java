package dev.skiddy.module.impl.support;

import dev.skiddy.module.impl.mode.CameraMode;
import java.util.EnumSet;
import java.util.Set;

public class CameraModeState {
   private static final Set<CameraMode> activeModes = EnumSet.noneOf(CameraMode.class);
   private static volatile boolean anyActive;

   private CameraModeState() {
   }

   public static boolean isActive() {
      return anyActive;
   }

   public static synchronized void setActive(CameraMode mode, boolean active) {
      boolean changed = active ? activeModes.add(mode) : activeModes.remove(mode);
      if (changed) {
         anyActive = !activeModes.isEmpty();
      }
   }
}
