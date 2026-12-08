package dev.skiddy.util;

import dev.skiddy.SkiddyClient;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3d;

public class NumberUtil {
   public static double roundToStep(double value, double step) {
      return step * Math.round(value / step);
   }

   public static String formatForStep(double value, double step) {
      if (step >= 1.0) {
         return String.format("%.0f", value);
      } else if (step >= 0.1) {
         return String.format("%.1f", value);
      } else if (step >= 0.01) {
         return String.format("%.2f", value);
      } else if (step >= 0.001) {
         return String.format("%.3f", value);
      } else {
         return step >= 1.0E-4 ? String.format("%.4f", value) : String.valueOf(value);
      }
   }

   public static double stepTowards(float speed, double current, double target) {
      int step = (int)Math.ceil(Math.abs(target - current) * speed);
      return current < target ? Math.min(current + step, target) : Math.max(current - step, target);
   }

   public static double lerp(double t, double from, double to) {
      return from + (to - from) * t;
   }

   public static double expLerp(double from, double to, double base, double exponent) {
      return lerp(1.0F - (float)Math.pow(base, exponent), from, to);
   }

   public static double clamp(double value, double min, double max) {
      return Math.max(min, Math.min(value, max));
   }

   public static float smoothApproach(float from, float to, float speed) {
      return (float)((1.0 - clamp((float)(frameTime() * speed), 0.0, 1.0)) * from + clamp((float)(frameTime() * speed), 0.0, 1.0) * to);
   }

   public static double frameTime() {
      return SkiddyClient.minecraftClient.getCurrentFps() > 0 ? 1.0 / SkiddyClient.minecraftClient.getCurrentFps() : 1.0;
   }

   public static double parseNumber(String text) {
      if (text != null && !text.isEmpty()) {
         String number = text.replace(",", "").trim().toUpperCase();
         double multiplier = 1.0;
         if (number.endsWith("T")) {
            multiplier = 1.0E12;
            number = number.substring(0, number.length() - 1);
         } else if (number.endsWith("B")) {
            multiplier = 1.0E9;
            number = number.substring(0, number.length() - 1);
         } else if (number.endsWith("M")) {
            multiplier = 1000000.0;
            number = number.substring(0, number.length() - 1);
         } else if (number.endsWith("K")) {
            multiplier = 1000.0;
            number = number.substring(0, number.length() - 1);
         }

         try {
            return Double.parseDouble(number) * multiplier;
         } catch (NumberFormatException e) {
            return -1.0;
         }
      } else {
         return -1.0;
      }
   }

   public static Vector3d copy(Vector3d target, Vec3d source) {
      target.x = source.x;
      target.y = source.y;
      target.z = source.z;
      return target;
   }
}
