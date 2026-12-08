package dev.skiddy.hud;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;

public class HudEditorRegistry {
   private static final Map<String, int[]> positions = new LinkedHashMap<>();
   private static final Map<String, int[]> sizes = new LinkedHashMap<>();
   private static final Map<String, PositionListener> listeners = new LinkedHashMap<>();
   private static final Map<String, int[][]> hitRects = new LinkedHashMap<>();
   private static final Set<String> visible = new LinkedHashSet<>();

   public static void clearVisible() {
      visible.clear();
   }

   public static Iterable<String> visibleElements() {
      return visible;
   }

   public static boolean isVisible(String name) {
      return visible.contains(name);
   }

   private static void put(Map<String, int[]> map, String name, int first, int second) {
      int[] values = map.computeIfAbsent(name, HudEditorRegistry::newEntry);
      values[0] = first;
      values[1] = second;
   }

   public static void register(String name, int x, int y, int width, int height) {
      visible.add(name);
      put(sizes, name, width, height);
      put(positions, name, x, y);
   }

   public static void setListener(String name, PositionListener listener) {
      listeners.put(name, listener);
   }

   public static void setHitRects(String name, int[][] rects) {
      if (rects != null && rects.length != 0) {
         hitRects.put(name, rects);
      } else {
         hitRects.remove(name);
      }
   }

   public static boolean isOverElement(double x, double y) {
      for (Entry<String, int[][]> entry : hitRects.entrySet()) {
         if (visible.contains(entry.getKey())) {
            for (int[] rect : entry.getValue()) {
               if (x >= rect[0] && x < rect[0] + rect[2] && y >= rect[1] && y < rect[1] + rect[3]) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   public static void move(String name, int a, int second) {
      put(positions, name, a, second);
      PositionListener listener = listeners.get(name);
      if (listener != null) {
         int[] position = sizes.get(name);
         listener.onMoved(a, second, position != null ? position[0] : 0, position != null ? position[1] : 0);
      }
   }

   public static Map<String, int[]> positions() {
      return positions;
   }

   public static Map<String, int[]> sizes() {
      return sizes;
   }

   private static int[] newEntry(String name) {
      return new int[2];
   }
}
