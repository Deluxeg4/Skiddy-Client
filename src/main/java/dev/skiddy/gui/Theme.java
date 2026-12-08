package dev.skiddy.gui;

import dev.skiddy.render.color.Color;
import dev.skiddy.util.ColorUtil;

public class Theme {
   public static final Color TRANSPARENT = new Color(0, 0, 0, 0);
   private static final Color WINDOW = new Color(34, 35, 33, 240);
   private static final Color WINDOW_DARK = new Color(8, 8, 10, 180);
   private static final Color PANEL = new Color(20, 20, 24, 180);
   private static final Color SURFACE = new Color(28, 28, 33, 210);
   private static final Color SURFACE_RAISED = new Color(41, 41, 47, 210);
   private static final Color FIELD = new Color(20, 20, 24, 210);
   private static final Color FIELD_HOVERED = new Color(34, 34, 40, 210);
   private static final Color CONTROL = new Color(41, 41, 47, 210);
   private static final Color CONTROL_RAISED = new Color(58, 58, 66, 210);
   public static final Color GLASS_HIGHLIGHT = new Color(255, 255, 255, 65);
   public static final Color GLASS_EDGE = new Color(255, 255, 255, 12);
   public static final Color DIVIDER = new Color(255, 255, 255, 12);
   public static final Color SUCCESS = new Color(46, 160, 86, 235);
   public static final Color DANGER = new Color(184, 52, 57, 235);
   public static final Color TEXT = new Color(246, 246, 248, 255);
   public static final Color TEXT_SECONDARY = new Color(195, 196, 203, 255);
   public static final Color TEXT_MUTED = new Color(142, 142, 150, 255);
   private static final Color SELECTION = new Color(72, 143, 235, 85);
   private static final Color BLUE = new Color(10, 122, 255, 255);
   private static final Color LIGHT_BLUE = new Color(69, 161, 255, 255);
   private static final Color SLATE = new Color(167, 174, 188, 255);
   private static final Color TINT = new Color(8, 12, 10, 214);
   private static final Color TINT_STRONG = new Color(8, 12, 10, 237);

   private Theme() {
   }

   public static Color window() {
      return WINDOW;
   }

   public static Color panel() {
      return PANEL;
   }

   public static Color surface() {
      return SURFACE;
   }

   public static Color surfaceRaised() {
      return SURFACE_RAISED;
   }

   public static Color field() {
      return FIELD;
   }

   public static Color fieldHovered() {
      return FIELD_HOVERED;
   }

   public static Color control() {
      return CONTROL;
   }

   public static Color controlRaised() {
      return CONTROL_RAISED;
   }

   public static Color window(Color color, int alpha) {
      return color.set(WINDOW).setA(alpha);
   }

   public static Color panel(Color color, int alpha) {
      return color.set(PANEL).setA(alpha);
   }

   public static Color selection() {
      return SELECTION;
   }

   public static Color blue() {
      return BLUE;
   }

   public static Color lightBlue() {
      return LIGHT_BLUE;
   }

   public static Color slate() {
      return SLATE;
   }

   public static Color tint() {
      return TINT;
   }

   public static Color tintStrong() {
      return TINT_STRONG;
   }

   public static Color tint(Color color, int alpha) {
      return color.set(8, 12, 10, alpha);
   }

   public static Color accent() {
      return ColorUtil.accent(255, 0);
   }

   public static Color accent(int alpha) {
      return ColorUtil.accent(alpha, 0);
   }

   public static Color accentFaint() {
      return accent(40);
   }

   public static Color paletteAccent(ThemePalette theme) {
      return theme.accent;
   }

   public static void apply(ThemePalette theme) {
      Color[] shades = new Color[]{WINDOW, WINDOW_DARK, PANEL, SURFACE, SURFACE_RAISED, FIELD, FIELD_HOVERED, CONTROL, CONTROL_RAISED};

      for (int i = 0; i < shades.length; i++) {
         int[] rgb = theme.shades[i];
         int alpha = i < 3 ? 240 : 220;
         shades[i].set(rgb[0], rgb[1], rgb[2], alpha);
      }
   }
}
