package dev.skiddy.animation;

import dev.skiddy.gui.AnimationMode;
import dev.skiddy.module.impl.ClickGUI;

public class Animations {
   private static long lastFrameNanos;
   private static double frameSeconds = 0.016666666666666666;
   private static boolean disabled;

   private Animations() {
   }

   public static void tick() {
      long now = System.nanoTime();
      frameSeconds = lastFrameNanos == 0L ? 0.016666666666666666 : Math.min(0.1, Math.max(0.0, (now - lastFrameNanos) / 1.0E9));
      lastFrameNanos = now;
      disabled = ClickGUI.animations.is(AnimationMode.Off);
   }

   public static double approach(double current, double target, double duration) {
      if (disabled) {
         return target;
      }

      double eased = current + (target - current) * -Math.expm1(-frameSeconds * 3.0 / Math.max(0.001, duration));
      return Math.abs(eased - target) < 0.001 ? target : eased;
   }
}
