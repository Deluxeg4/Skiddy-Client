package dev.skiddy.render.svg;

public class SvgRasterizer {
   private SvgRasterizer() {
   }

   public static byte[] rasterize(SvgPath shape) {
      return render(shape);
   }

   public static byte[] render(SvgPath shape) {
      int size = 128;
      int padding = 10;
      int samples = 2;
      if (shape.commands().length == 0) {
         return new byte[size * size];
      }

      double scale = (size - 2.0 * padding) / Math.max(shape.width(), shape.height());
      double offsetX = (size - shape.width() * scale) * 0.5 - shape.minX() * scale;
      double offsetY = (size - shape.height() * scale) * 0.5 - shape.minY() * scale;
      SvgFlatCommand[] paths = new SvgFlatCommand[shape.commands().length];

      for (int i = 0; i < shape.commands().length; i++) {
         SvgCommand path = shape.commands()[i];
         int segmentCount = path.count();
         double[] segments = new double[segmentCount * 4];

         for (int j = 0; j < segmentCount; j++) {
            segments[j * 4] = path.points()[j * 4] * scale + offsetX;
            segments[j * 4 + 1] = path.points()[j * 4 + 1] * scale + offsetY;
            segments[j * 4 + 2] = path.points()[j * 4 + 2] * scale + offsetX;
            segments[j * 4 + 3] = path.points()[j * 4 + 3] * scale + offsetY;
         }

         double halfStroke = path.getSvgPaintMode() == SvgPaintMode.STROKE ? path.lineWidth() * scale * 0.5 : 0.0;
         paths[i] = new SvgFlatCommand(path.getSvgPaintMode(), halfStroke, segments, segmentCount);
      }

      byte[] pixels = new byte[size * size];
      double spread = 2.0 * padding;
      double step = 1.0 / samples;
      double halfStep = step * 0.5;
      double sampleWeight = 1.0 / (samples * samples);

      for (int row = 0; row < size; row++) {
         for (int column = 0; column < size; column++) {
            double sum = 0.0;

            for (int sy = 0; sy < samples; sy++) {
               double sampleY = row + halfStep + sy * step;

               for (int sx = 0; sx < samples; sx++) {
                  double sampleX = column + halfStep + sx * step;
                  double best = Double.NEGATIVE_INFINITY;

                  for (SvgFlatCommand path : paths) {
                     double distance = path.svgPaintMode == SvgPaintMode.FILL
                        ? fillDistance(sampleX, sampleY, path.segments, path.segmentCount)
                        : strokeDistance(sampleX, sampleY, path.segments, path.segmentCount, path.halfStroke);
                     if (distance > best) {
                        best = distance;
                     }
                  }

                  sum += best;
               }
            }

            double average = sum * sampleWeight;
            double value = 0.5 + average / spread;
            if (value < 0.0) {
               value = 0.0;
            } else if (value > 1.0) {
               value = 1.0;
            }

            pixels[row * size + column] = (byte)Math.round(value * 255.0);
         }
      }

      return pixels;
   }

   private static double fillDistance(double x, double y, double[] segments, int segmentCount) {
      double minDistanceSq = Double.MAX_VALUE;
      boolean inside = false;

      for (int i = 0; i < segmentCount; i++) {
         double x1 = segments[i * 4];
         double y1 = segments[i * 4 + 1];
         double x2 = segments[i * 4 + 2];
         double y2 = segments[i * 4 + 3];
         double distanceSq = segmentDistanceSq(x, y, x1, y1, x2, y2);
         if (distanceSq < minDistanceSq) {
            minDistanceSq = distanceSq;
         }

         if (y1 <= y != y2 <= y) {
            double crossingX = x1 + (y - y1) * (x2 - x1) / (y2 - y1);
            if (crossingX > x) {
               inside = !inside;
            }
         }
      }

      double distance = Math.sqrt(minDistanceSq);
      return inside ? distance : -distance;
   }

   private static double strokeDistance(double x, double y, double[] segments, int segmentCount, double halfWidth) {
      double minDistanceSq = Double.MAX_VALUE;

      for (int i = 0; i < segmentCount; i++) {
         double distanceSq = segmentDistanceSq(x, y, segments[i * 4], segments[i * 4 + 1], segments[i * 4 + 2], segments[i * 4 + 3]);
         if (distanceSq < minDistanceSq) {
            minDistanceSq = distanceSq;
         }
      }

      return halfWidth - Math.sqrt(minDistanceSq);
   }

   private static double segmentDistanceSq(double px, double py, double x1, double y1, double x2, double y2) {
      double dx = x2 - x1;
      double dy = y2 - y1;
      double lengthSq = dx * dx + dy * dy;
      double t;
      if (lengthSq < 1.0E-12) {
         t = 0.0;
      } else {
         t = ((px - x1) * dx + (py - y1) * dy) / lengthSq;
         if (t < 0.0) {
            t = 0.0;
         } else if (t > 1.0) {
            t = 1.0;
         }
      }

      double closestX = x1 + t * dx;
      double closestY = y1 + t * dy;
      double ex = px - closestX;
      double ey = py - closestY;
      return ex * ex + ey * ey;
   }
}
