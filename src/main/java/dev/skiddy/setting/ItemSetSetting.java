package dev.skiddy.setting;

import dev.skiddy.render.icon.IconSource;
import java.util.HashSet;
import java.util.Set;

public class ItemSetSetting<T> extends Setting {
   private final IconSource<T> iconSource;
   private final Set<T> defaults;
   private Set<T> values;

   public ItemSetSetting(int id, IconSource<T> iconSource, Set<T> defaults) {
      super(id);
      this.iconSource = iconSource;
      this.values = new HashSet<>(defaults);
      this.defaults = new HashSet<>(defaults);
   }

   public IconSource<T> getIconSource() {
      return this.iconSource;
   }

   public Set<T> getValues() {
      return this.values;
   }

   public void setValues(Set<T> values) {
      this.values = new HashSet<>(values);
      this.fireChanged();
   }

   public Set<T> getDefaults() {
      return this.defaults;
   }

   @Override
   public void reset() {
      this.values = new HashSet<>(this.defaults);
      this.fireChanged();
   }
}
