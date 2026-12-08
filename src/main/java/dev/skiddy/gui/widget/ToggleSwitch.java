package dev.skiddy.gui.widget;

import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.Theme;
import dev.skiddy.render.color.Color;
import dev.skiddy.util.ColorUtil;

public class ToggleSwitch {
   public static final int SWITCH_WIDTH = 32;
   public static final int SWITCH_HEIGHT = 16;
   public static final int SWITCH_MARGIN = 11;
   private static final Color KNOB_COLOR = new Color(250, 250, 252);
   private static final Color trackColor = new Color();

   private ToggleSwitch() {
   }

   public static double switchX(double right, double offset) {
      return right + offset - 11.0 - 32.0;
   }

   public static void drawSwitch(GuiRenderer renderer, double x, double centerY, double amount, Color color) {
      float progress = (float)Math.max(0.0, Math.min(1.0, amount));
      trackColor.setPacked(ColorUtil.lerp(Theme.fieldHovered().getPacked(), color.getPacked(), progress));
      renderer.drawGlassRect(trackColor, x, centerY - 8.0, x + 32.0, centerY + 8.0, 8.0);
      double knobX = x + 8.0 + 16.0F * progress;
      renderer.drawGlassRect(KNOB_COLOR, knobX - 6.0, centerY - 6.0, knobX + 6.0, centerY + 6.0, 6.0);
   }

   public static boolean isOverSwitch(double mouseX, double mouseY, double x, double centerY) {
      return mouseX >= x - 2.0 && mouseX <= x + 32.0 + 2.0 && mouseY >= centerY - 8.0 - 2.0 && mouseY <= centerY + 8.0 + 2.0;
   }
}
