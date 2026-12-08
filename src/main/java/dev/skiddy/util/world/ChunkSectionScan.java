package dev.skiddy.util.world;

public record ChunkSectionScan(int[] counts, boolean[] flagged, int radius, boolean special) {
}
