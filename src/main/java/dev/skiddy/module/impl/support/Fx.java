package dev.skiddy.module.impl.support;

import dev.skiddy.render.Renderer3D;
import dev.skiddy.render.color.Color;

public final class Fx {
   private static final Color INNER = new Color(0, 0, 0, 0);
   private static final Color OUTER = new Color(0, 0, 0, 0);
   private static final Color TOP = new Color(0, 0, 0, 0);
   private static final Color MID = new Color(0, 0, 0, 0);

   private Fx() {
   }

   public static int clamp(int alpha) {
      return Math.max(0, Math.min(255, alpha));
   }

   public static void quad(
      Renderer3D r,
      double x1,
      double y1,
      double z1,
      double x2,
      double y2,
      double z2,
      double x3,
      double y3,
      double z3,
      double x4,
      double y4,
      double z4,
      Color c1,
      Color c2,
      Color c3,
      Color c4
   ) {
      r.gradientQuad(x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, c2, c3, c4, c1);
   }

   public static void band(
      Renderer3D r,
      double cx,
      double cy,
      double cz,
      double innerRadius,
      double outerRadius,
      int segments,
      double rotation,
      Color base,
      int innerAlpha,
      int outerAlpha
   ) {
      INNER.set(base.r, base.g, base.b, clamp(innerAlpha));
      OUTER.set(base.r, base.g, base.b, clamp(outerAlpha));
      if (INNER.a > 0 || OUTER.a > 0) {
         double step = (Math.PI * 2) / segments;

         for (int i = 0; i < segments; i++) {
            double a0 = rotation + i * step;
            double a1 = a0 + step;
            double c0 = Math.cos(a0);
            double s0 = Math.sin(a0);
            double c1 = Math.cos(a1);
            double s1 = Math.sin(a1);
            quad(
               r,
               cx + c0 * outerRadius,
               cy,
               cz + s0 * outerRadius,
               cx + c1 * outerRadius,
               cy,
               cz + s1 * outerRadius,
               cx + c1 * innerRadius,
               cy,
               cz + s1 * innerRadius,
               cx + c0 * innerRadius,
               cy,
               cz + s0 * innerRadius,
               OUTER,
               OUTER,
               INNER,
               INNER
            );
         }
      }
   }

   public static void orb(Renderer3D r, double cx, double cy, double cz, double radius, Color base, int tipAlpha, int midAlpha) {
      TOP.set(base.r, base.g, base.b, clamp(tipAlpha));
      MID.set(base.r, base.g, base.b, clamp(midAlpha));
      if (TOP.a > 0 || MID.a > 0) {
         double[][] eq = new double[][]{{radius, 0.0, 0.0}, {0.0, 0.0, radius}, {-radius, 0.0, 0.0}, {0.0, 0.0, -radius}};

         for (int i = 0; i < 4; i++) {
            double[] a = eq[i];
            double[] b = eq[(i + 1) % 4];
            quad(r, cx, cy + radius, cz, cx + a[0], cy, cz + a[2], cx + b[0], cy, cz + b[2], cx + b[0], cy, cz + b[2], TOP, MID, MID, MID);
            quad(r, cx, cy - radius, cz, cx + b[0], cy, cz + b[2], cx + a[0], cy, cz + a[2], cx + a[0], cy, cz + a[2], TOP, MID, MID, MID);
         }
      }
   }

   public static double frac(double v) {
      return v - Math.floor(v);
   }

   public static double rnd(int n) {
      return frac(Math.sin(n * 127.1 + 311.7) * 43758.5453);
   }
}
