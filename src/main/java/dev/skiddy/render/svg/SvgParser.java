package dev.skiddy.render.svg;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SvgParser {
   private static final Pattern VIEW_BOX = Pattern.compile("viewBox\\s*=\\s*\"([^\"]+)\"");
   private static final Pattern ROOT = Pattern.compile("<svg\\b([^>]*)>", 32);
   private static final Pattern PATH = Pattern.compile("<path\\b([^>]*?)/?>", 32);
   private static final Pattern CIRCLE = Pattern.compile("<circle\\b([^>]*?)/?>", 32);
   private static final Pattern ELLIPSE = Pattern.compile("<ellipse\\b([^>]*?)/?>", 32);
   private static final Pattern LINE = Pattern.compile("<line\\b([^>]*?)/?>", 32);
   private static final Pattern RECT = Pattern.compile("<rect\\b([^>]*?)/?>", 32);
   private static final Pattern POLYLINE = Pattern.compile("<polyline\\b([^>]*?)/?>", 32);
   private static final Pattern POLYGON = Pattern.compile("<polygon\\b([^>]*?)/?>", 32);
   private static final Pattern ATTRIBUTE = Pattern.compile("([A-Za-z][A-Za-z0-9_-]*)\\s*=\\s*\"([^\"]*)\"");

   private SvgParser() {
   }

   public static SvgPath parse(String svg) {
      double minX = 0.0;
      double minY = 0.0;
      double width = 24.0;
      double height = 24.0;
      Matcher viewBox = VIEW_BOX.matcher(svg);
      if (viewBox.find()) {
         String[] values = viewBox.group(1).trim().split("[\\s,]+");
         if (values.length >= 4) {
            minX = Double.parseDouble(values[0]);
            minY = Double.parseDouble(values[1]);
            width = Double.parseDouble(values[2]);
            height = Double.parseDouble(values[3]);
         }
      }

      String fill = "black";
      String stroke = null;
      String strokeWidth = "1";
      Matcher root = ROOT.matcher(svg);
      if (root.find()) {
         String attributes = root.group(1);
         String value = attribute(attributes, "fill");
         if (value != null) {
            fill = value;
         }

         value = attribute(attributes, "stroke");
         if (value != null) {
            stroke = value;
         }

         value = attribute(attributes, "stroke-width");
         if (value != null) {
            strokeWidth = value;
         }
      }

      List<SvgCommand> shapes = new ArrayList<>();
      Matcher paths = PATH.matcher(svg);

      while (paths.find()) {
         String attributes = paths.group(1);
         String data = attribute(attributes, "d");
         if (data != null && !data.isEmpty()) {
            DoubleList segments = new DoubleList();
            parsePath(data, segments);
            addShape(shapes, attributes, fill, stroke, strokeWidth, segments);
         }
      }

      Matcher circles = CIRCLE.matcher(svg);

      while (circles.find()) {
         String attributes = circles.group(1);
         double cx = parseDouble(attribute(attributes, "cx"), 0.0);
         double cy = parseDouble(attribute(attributes, "cy"), 0.0);
         double r = parseDouble(attribute(attributes, "r"), 0.0);
         if (!(r <= 0.0)) {
            DoubleList segments = new DoubleList();
            addEllipse(cx, cy, r, r, segments);
            addShape(shapes, attributes, fill, stroke, strokeWidth, segments);
         }
      }

      Matcher ellipses = ELLIPSE.matcher(svg);

      while (ellipses.find()) {
         String attributes = ellipses.group(1);
         double cx = parseDouble(attribute(attributes, "cx"), 0.0);
         double cy = parseDouble(attribute(attributes, "cy"), 0.0);
         double rx = parseDouble(attribute(attributes, "rx"), 0.0);
         double ry = parseDouble(attribute(attributes, "ry"), 0.0);
         if (!(rx <= 0.0) && !(ry <= 0.0)) {
            DoubleList segments = new DoubleList();
            addEllipse(cx, cy, rx, ry, segments);
            addShape(shapes, attributes, fill, stroke, strokeWidth, segments);
         }
      }

      Matcher lines = LINE.matcher(svg);

      while (lines.find()) {
         String attributes = lines.group(1);
         double x1 = parseDouble(attribute(attributes, "x1"), 0.0);
         double y1 = parseDouble(attribute(attributes, "y1"), 0.0);
         double x2 = parseDouble(attribute(attributes, "x2"), 0.0);
         double y2 = parseDouble(attribute(attributes, "y2"), 0.0);
         DoubleList segments = new DoubleList();
         addLine(segments, x1, y1, x2, y2);
         addShape(shapes, attributes, fill, stroke, strokeWidth, segments);
      }

      Matcher rects = RECT.matcher(svg);

      while (rects.find()) {
         String attributes = rects.group(1);
         double x = parseDouble(attribute(attributes, "x"), 0.0);
         double y = parseDouble(attribute(attributes, "y"), 0.0);
         double w = parseDouble(attribute(attributes, "width"), 0.0);
         double h = parseDouble(attribute(attributes, "height"), 0.0);
         if (!(w <= 0.0) && !(h <= 0.0)) {
            DoubleList segments = new DoubleList();
            addLine(segments, x, y, x + w, y);
            addLine(segments, x + w, y, x + w, y + h);
            addLine(segments, x + w, y + h, x, y + h);
            addLine(segments, x, y + h, x, y);
            addShape(shapes, attributes, fill, stroke, strokeWidth, segments);
         }
      }

      Matcher polylines = POLYLINE.matcher(svg);

      while (polylines.find()) {
         addPolyline(shapes, polylines.group(1), false, fill, stroke, strokeWidth);
      }

      Matcher polygons = POLYGON.matcher(svg);

      while (polygons.find()) {
         addPolyline(shapes, polygons.group(1), true, fill, stroke, strokeWidth);
      }

      return new SvgPath(minX, minY, width, height, shapes.toArray(new SvgCommand[0]));
   }

   private static void addShape(
      List<SvgCommand> shapes, String attributes, String defaultFill, String defaultStroke, String defaultStrokeWidth, DoubleList segments
   ) {
      if (segments.size() != 0) {
         String fill = orDefault(attribute(attributes, "fill"), defaultFill);
         String stroke = orDefault(attribute(attributes, "stroke"), defaultStroke);
         String strokeWidth = orDefault(attribute(attributes, "stroke-width"), defaultStrokeWidth);
         boolean filled = fill != null && !fill.equals("none") && !fill.isBlank();
         boolean stroked = stroke != null && !stroke.equals("none") && !stroke.isBlank();
         if (!filled && !stroked) {
            filled = true;
         }

         double[] points = segments.toArray();
         int count = segments.size() / 4;
         if (filled) {
            shapes.add(new SvgCommand(SvgPaintMode.FILL, 0.0, points, count));
         }

         if (stroked) {
            double lineWidth = parseDouble(strokeWidth, 1.0);
            shapes.add(new SvgCommand(SvgPaintMode.STROKE, lineWidth, points, count));
         }
      }
   }

   private static void addPolyline(List<SvgCommand> shapes, String attributes, boolean closed, String fill, String stroke, String strokeWidth) {
      String points = attribute(attributes, "points");
      if (points != null) {
         String[] values = points.trim().split("[\\s,]+");
         if (values.length >= 4) {
            DoubleList segments = new DoubleList();
            double firstX = 0.0;
            double firstY = 0.0;
            double lastX = 0.0;
            double lastY = 0.0;

            for (int i = 0; i + 1 < values.length; i += 2) {
               double x = parseDouble(values[i], 0.0);
               double y = parseDouble(values[i + 1], 0.0);
               if (i == 0) {
                  firstX = x;
                  firstY = y;
               } else {
                  addLine(segments, lastX, lastY, x, y);
               }

               lastX = x;
               lastY = y;
            }

            if (closed) {
               addLine(segments, lastX, lastY, firstX, firstY);
            }

            addShape(shapes, attributes, fill, stroke, strokeWidth, segments);
         }
      }
   }

   private static void addEllipse(double cx, double cy, double rx, double ry, DoubleList segments) {
      double kx = rx * 0.5522847498307933;
      double ky = ry * 0.5522847498307933;
      addCubic(cx + rx, cy, cx + rx, cy + ky, cx + kx, cy + ry, cx, cy + ry, segments);
      addCubic(cx, cy + ry, cx - kx, cy + ry, cx - rx, cy + ky, cx - rx, cy, segments);
      addCubic(cx - rx, cy, cx - rx, cy - ky, cx - kx, cy - ry, cx, cy - ry, segments);
      addCubic(cx, cy - ry, cx + kx, cy - ry, cx + rx, cy - ky, cx + rx, cy, segments);
   }

   private static String attribute(String attributes, String name) {
      Matcher matcher = ATTRIBUTE.matcher(attributes);

      while (matcher.find()) {
         if (matcher.group(1).equalsIgnoreCase(name)) {
            return matcher.group(2);
         }
      }

      return null;
   }

   private static String orDefault(String value, String fallback) {
      return value != null ? value : fallback;
   }

   private static double parseDouble(String value, double fallback) {
      if (value == null) {
         return fallback;
      }

      try {
         return Double.parseDouble(value.trim());
      } catch (NumberFormatException e) {
         return fallback;
      }
   }

   private static void parsePath(String path, DoubleList segments) {
      SvgPathReader tokens = new SvgPathReader(path);
      double x = 0.0;
      double y = 0.0;
      double startX = 0.0;
      double startY = 0.0;
      double lastCubicX = 0.0;
      double lastCubicY = 0.0;
      double lastQuadX = 0.0;
      double lastQuadY = 0.0;
      int previous = 0;
      int command = 0;

      while (tokens.hasMore()) {
         if (tokens.nextIsNumber()) {
            command = tokens.nextCommand();
         } else if (command == 0) {
            throw new IllegalStateException("Path data starts with number, not command");
         }

         char upper = Character.toUpperCase((char)command);
         boolean relative = Character.isLowerCase((char)command);
         switch (upper) {
            case 'A': {
               double rx = tokens.nextNumber();
               double ry = tokens.nextNumber();
               double rotation = tokens.nextNumber();
               double largeArc = tokens.nextNumber();
               double sweep = tokens.nextNumber();
               double ex = tokens.nextNumber() + (relative ? x : 0.0);
               double ey = tokens.nextNumber() + (relative ? y : 0.0);
               addArc(x, y, rx, ry, rotation, largeArc != 0.0, sweep != 0.0, ex, ey, segments);
               x = ex;
               y = ey;
               break;
            }
            case 'B':
            case 'D':
            case 'E':
            case 'F':
            case 'G':
            case 'I':
            case 'J':
            case 'K':
            case 'N':
            case 'O':
            case 'P':
            case 'R':
            case 'U':
            case 'W':
            case 'X':
            case 'Y':
            default:
               throw new IllegalStateException("Unsupported SVG path command: " + (char)command);
            case 'C': {
               double x1 = tokens.nextNumber() + (relative ? x : 0.0);
               double y1 = tokens.nextNumber() + (relative ? y : 0.0);
               double x2 = tokens.nextNumber() + (relative ? x : 0.0);
               double y2 = tokens.nextNumber() + (relative ? y : 0.0);
               double ex = tokens.nextNumber() + (relative ? x : 0.0);
               double ey = tokens.nextNumber() + (relative ? y : 0.0);
               addCubic(x, y, x1, y1, x2, y2, ex, ey, segments);
               lastCubicX = x2;
               lastCubicY = y2;
               x = ex;
               y = ey;
               break;
            }
            case 'H': {
               double nx = tokens.nextNumber() + (relative ? x : 0.0);
               addLine(segments, x, y, nx, y);
               x = nx;
               break;
            }
            case 'L': {
               double nx = tokens.nextNumber() + (relative ? x : 0.0);
               double ny = tokens.nextNumber() + (relative ? y : 0.0);
               addLine(segments, x, y, nx, ny);
               x = nx;
               y = ny;
               break;
            }
            case 'M': {
               double nx = tokens.nextNumber() + (relative ? x : 0.0);
               double ny = tokens.nextNumber() + (relative ? y : 0.0);
               x = nx;
               y = ny;
               startX = x;
               startY = y;
               command = relative ? 108 : 76;
               break;
            }
            case 'Q': {
               double x1 = tokens.nextNumber() + (relative ? x : 0.0);
               double y1 = tokens.nextNumber() + (relative ? y : 0.0);
               double ex = tokens.nextNumber() + (relative ? x : 0.0);
               double ey = tokens.nextNumber() + (relative ? y : 0.0);
               addQuadratic(x, y, x1, y1, ex, ey, segments);
               lastQuadX = x1;
               lastQuadY = y1;
               x = ex;
               y = ey;
               break;
            }
            case 'S': {
               double x1;
               double y1;
               if (previous != 67 && previous != 83) {
                  x1 = x;
                  y1 = y;
               } else {
                  x1 = 2.0 * x - lastCubicX;
                  y1 = 2.0 * y - lastCubicY;
               }

               double x2 = tokens.nextNumber() + (relative ? x : 0.0);
               double y2 = tokens.nextNumber() + (relative ? y : 0.0);
               double ex = tokens.nextNumber() + (relative ? x : 0.0);
               double ey = tokens.nextNumber() + (relative ? y : 0.0);
               addCubic(x, y, x1, y1, x2, y2, ex, ey, segments);
               lastCubicX = x2;
               lastCubicY = y2;
               x = ex;
               y = ey;
               break;
            }
            case 'T': {
               double y1;
               double x1;
               if (previous != 81 && previous != 84) {
                  x1 = x;
                  y1 = y;
               } else {
                  x1 = 2.0 * x - lastQuadX;
                  y1 = 2.0 * y - lastQuadY;
               }

               double ex = tokens.nextNumber() + (relative ? x : 0.0);
               double ey = tokens.nextNumber() + (relative ? y : 0.0);
               addQuadratic(x, y, x1, y1, ex, ey, segments);
               lastQuadX = x1;
               lastQuadY = y1;
               x = ex;
               y = ey;
               break;
            }
            case 'V': {
               double ny = tokens.nextNumber() + (relative ? y : 0.0);
               addLine(segments, x, y, x, ny);
               y = ny;
               break;
            }
            case 'Z':
               addLine(segments, x, y, startX, startY);
               x = startX;
               y = startY;
         }

         previous = upper;
      }
   }

   private static void addLine(DoubleList segments, double x1, double y1, double x2, double y2) {
      if (x1 != x2 || y1 != y2) {
         segments.add(x1);
         segments.add(y1);
         segments.add(x2);
         segments.add(y2);
      }
   }

   private static void addCubic(double x0, double y0, double x1, double y1, double x2, double y2, double x3, double y3, DoubleList segments) {
      double previousX = x0;
      double previousY = y0;

      for (int i = 1; i <= 32; i++) {
         double t = i / 32.0;
         double mt = 1.0 - t;
         double mt2 = mt * mt;
         double t2 = t * t;
         double px = mt2 * mt * x0 + 3.0 * mt2 * t * x1 + 3.0 * mt * t2 * x2 + t2 * t * x3;
         double py = mt2 * mt * y0 + 3.0 * mt2 * t * y1 + 3.0 * mt * t2 * y2 + t2 * t * y3;
         addLine(segments, previousX, previousY, px, py);
         previousX = px;
         previousY = py;
      }
   }

   private static void addQuadratic(double x0, double y0, double x1, double y1, double x2, double y2, DoubleList segments) {
      double previousX = x0;
      double previousY = y0;

      for (int i = 1; i <= 20; i++) {
         double t = i / 20.0;
         double mt = 1.0 - t;
         double px = mt * mt * x0 + 2.0 * mt * t * x1 + t * t * x2;
         double py = mt * mt * y0 + 2.0 * mt * t * y1 + t * t * y2;
         addLine(segments, previousX, previousY, px, py);
         previousX = px;
         previousY = py;
      }
   }

   private static void addArc(
      double x0, double y0, double rx, double ry, double rotation, boolean largeArc, boolean sweep, double x1, double y1, DoubleList segments
   ) {
      if (x0 != x1 || y0 != y1) {
         if (rx != 0.0 && ry != 0.0) {
            rx = Math.abs(rx);
            ry = Math.abs(ry);
            double phi = Math.toRadians(rotation);
            double cos = Math.cos(phi);
            double sin = Math.sin(phi);
            double halfDx = (x0 - x1) / 2.0;
            double halfDy = (y0 - y1) / 2.0;
            double x1p = cos * halfDx + sin * halfDy;
            double y1p = -sin * halfDx + cos * halfDy;
            double rx2 = rx * rx;
            double ry2 = ry * ry;
            double x1p2 = x1p * x1p;
            double y1p2 = y1p * y1p;
            double lambda = x1p2 / rx2 + y1p2 / ry2;
            if (lambda > 1.0) {
               double scale = Math.sqrt(lambda);
               rx *= scale;
               ry *= scale;
               rx2 = rx * rx;
               ry2 = ry * ry;
            }

            double sign = largeArc == sweep ? -1.0 : 1.0;
            double numerator = (rx2 * ry2 - rx2 * y1p2 - ry2 * x1p2) / (rx2 * y1p2 + ry2 * x1p2);
            if (numerator < 0.0) {
               numerator = 0.0;
            }

            double coefficient = sign * Math.sqrt(numerator);
            double cxp = coefficient * (rx * y1p) / ry;
            double cyp = coefficient * (-ry * x1p) / rx;
            double cx = cos * cxp - sin * cyp + (x0 + x1) / 2.0;
            double cy = sin * cxp + cos * cyp + (y0 + y1) / 2.0;
            double ux = (x1p - cxp) / rx;
            double uy = (y1p - cyp) / ry;
            double vx = (-x1p - cxp) / rx;
            double vy = (-y1p - cyp) / ry;
            double startAngle = angleBetween(1.0, 0.0, ux, uy);
            double sweepAngle = angleBetween(ux, uy, vx, vy);
            if (!sweep && sweepAngle > 0.0) {
               sweepAngle -= Math.PI * 2;
            }

            if (sweep && sweepAngle < 0.0) {
               sweepAngle += Math.PI * 2;
            }

            int pieces = (int)Math.ceil(Math.abs(sweepAngle) / (Math.PI / 2));
            if (pieces < 1) {
               pieces = 1;
            }

            double step = sweepAngle / pieces;
            double handle = 2.6666666666666665 * Math.sin(step / 4.0) * Math.sin(step / 4.0) / Math.sin(step / 2.0);
            double angle = startAngle;
            double previousX = x0;
            double previousY = y0;

            for (int i = 0; i < pieces; i++) {
               double nextAngle = angle + step;
               double cos1 = Math.cos(angle);
               double sin1 = Math.sin(angle);
               double cos2 = Math.cos(nextAngle);
               double sin2 = Math.sin(nextAngle);
               double ax = rx * cos1;
               double ay = ry * sin1;
               double bx = rx * cos2;
               double by = ry * sin2;
               double c1x = ax - handle * rx * sin1;
               double c1y = ay + handle * ry * cos1;
               double c2x = bx + handle * rx * sin2;
               double c2y = by - handle * ry * cos2;
               double p1x = cos * c1x - sin * c1y + cx;
               double p1y = sin * c1x + cos * c1y + cy;
               double p2x = cos * c2x - sin * c2y + cx;
               double p2y = sin * c2x + cos * c2y + cy;
               double endX = cos * bx - sin * by + cx;
               double endY = sin * bx + cos * by + cy;
               addCubic(previousX, previousY, p1x, p1y, p2x, p2y, endX, endY, segments);
               previousX = endX;
               previousY = endY;
               angle = nextAngle;
            }
         } else {
            addLine(segments, x0, y0, x1, y1);
         }
      }
   }

   private static double angleBetween(double ux, double uy, double vx, double vy) {
      double dot = ux * vx + uy * vy;
      double length = Math.sqrt((ux * ux + uy * uy) * (vx * vx + vy * vy));
      if (length < 1.0E-12) {
         return 0.0;
      }

      double cosine = dot / length;
      if (cosine < -1.0) {
         cosine = -1.0;
      } else if (cosine > 1.0) {
         cosine = 1.0;
      }

      double angle = Math.acos(cosine);
      return ux * vy - uy * vx < 0.0 ? -angle : angle;
   }
}
