package dev.skiddy.render.svg;

import java.util.Objects;

public final class SvgFlatCommand {
   public final SvgPaintMode svgPaintMode;
   public final double halfStroke;
   public final double[] segments;
   public final int segmentCount;

   public SvgFlatCommand(SvgPaintMode svgPaintMode, double halfStroke, double[] segments, int segmentCount) {
      this.svgPaintMode = svgPaintMode;
      this.halfStroke = halfStroke;
      this.segments = segments;
      this.segmentCount = segmentCount;
   }

   @Override
   public String toString() {
      return "SvgFlatCommand[svgPaintMode="
         + this.svgPaintMode
         + ", halfStroke="
         + this.halfStroke
         + ", segments="
         + this.segments
         + ", segmentCount="
         + this.segmentCount
         + "]";
   }

   @Override
   public int hashCode() {
      int result = 0;
      result = 31 * result + Objects.hashCode(this.svgPaintMode);
      result = 31 * result + Double.hashCode(this.halfStroke);
      result = 31 * result + Objects.hashCode(this.segments);
      return 31 * result + Integer.hashCode(this.segmentCount);
   }

   @Override
   public boolean equals(Object that) {
      if (this == that) {
         return true;
      } else {
         return !(that instanceof SvgFlatCommand other)
            ? false
            : Objects.equals(this.svgPaintMode, other.svgPaintMode)
               && Double.compare(this.halfStroke, other.halfStroke) == 0
               && Objects.equals(this.segments, other.segments)
               && this.segmentCount == other.segmentCount;
      }
   }

   public SvgPaintMode getSvgPaintMode() {
      return this.svgPaintMode;
   }

   public double halfStroke() {
      return this.halfStroke;
   }

   public double[] segments() {
      return this.segments;
   }

   public int segmentCount() {
      return this.segmentCount;
   }
}
