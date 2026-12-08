package dev.skiddy.render.svg;

public record SvgPath(double minX, double minY, double width, double height, SvgCommand[] commands) {
}
