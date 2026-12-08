package dev.skiddy.util.world;

public record ChunkScanMask(int[] counts, boolean[] flagged, boolean special) {
}
