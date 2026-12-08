package dev.skiddy.setting;

import dev.skiddy.render.color.Color;
import dev.skiddy.render.icon.IconSource;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class ItemColorMapSetting<T> extends Setting {
   private final IconSource<T> iconSource;
   private final Map<T, Color> defaults;
   private Map<T, Color> colors;

   public ItemColorMapSetting(int id, IconSource<T> iconSource, Map<T, Color> defaults) {
      super(id);
      this.iconSource = iconSource;
      this.colors = new HashMap<>(defaults);
      this.defaults = new HashMap<>(defaults);
   }

   public IconSource<T> getIconSource() {
      return this.iconSource;
   }

   public Map<T, Color> getColors() {
      return this.colors;
   }

   public void setColors(Map<T, Color> colors) {
      this.colors = new HashMap<>(colors);
      this.fireChanged();
   }

   public Set<T> getEntries() {
      return this.colors.keySet();
   }

   public Color getColor(T entry) {
      return this.colors.get(entry);
   }

   public boolean contains(T entry) {
      return this.colors.containsKey(entry);
   }

   public Map<T, Color> getDefaults() {
      return this.defaults;
   }

   public Color randomColor(T entry) {
      Random random = new Random(this.iconSource.getId(entry).hashCode());
      return new Color(100 + random.nextInt(156), 100 + random.nextInt(156), 100 + random.nextInt(156), 255);
   }

   @Override
   public void reset() {
      this.colors = new HashMap<>(this.defaults);
      this.fireChanged();
   }
}
