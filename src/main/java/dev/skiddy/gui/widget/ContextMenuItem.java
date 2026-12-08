package dev.skiddy.gui.widget;

public record ContextMenuItem(String id, String label, String icon, boolean destructive, boolean separatorBefore, Runnable action) {
}
