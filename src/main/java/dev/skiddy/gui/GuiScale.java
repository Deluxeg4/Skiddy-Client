package dev.skiddy.gui;

import dev.skiddy.SkiddyClient;
import dev.skiddy.module.impl.ClickGUI;

public class GuiScale {
   private static double renderScale = 1.0;
   private static double lockedScale;
   public static int[] LAYOUT = new int[6];

   private GuiScale() {
   }

   public static double getGuiScale() {
      return lockedScale > 0.0 ? lockedScale : ClickGUI.guiScale.getValue();
   }

   public static void lockScale() {
      if (lockedScale == 0.0) {
         lockedScale = getGuiScale();
      }
   }

   public static void unlockScale() {
      lockedScale = 0.0;
   }

   public static double screenToGui() {
      return SkiddyClient.minecraftClient.getWindow().getScaleFactor() / getGuiScale();
   }

   public static int screenWidth() {
      return (int)Math.floor(SkiddyClient.minecraftClient.getWindow().getFramebufferWidth() / getGuiScale());
   }

   public static int screenHeight() {
      return (int)Math.floor(SkiddyClient.minecraftClient.getWindow().getFramebufferHeight() / getGuiScale());
   }

   public static double getRenderScale() {
      return renderScale;
   }

   public static double pixelScale() {
      return renderScale;
   }

   public static void setRenderScale(double value) {
      renderScale = value;
   }

   public static void resetRenderScale() {
      renderScale = 1.0;
   }
}
