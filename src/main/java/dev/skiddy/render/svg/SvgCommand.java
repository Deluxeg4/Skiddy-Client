package dev.skiddy.render.svg;

public record SvgCommand(SvgPaintMode svgPaintMode, double lineWidth, double[] points, int count) {
   public SvgPaintMode getSvgPaintMode() {
      return this.svgPaintMode;
   }
}
