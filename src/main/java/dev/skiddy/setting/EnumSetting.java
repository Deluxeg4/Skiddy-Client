package dev.skiddy.setting;

import java.util.Arrays;
import java.util.List;

public class EnumSetting<E extends Enum<E>> extends Setting {
   private final List<E> values;
   private final int defaultIndex;
   public int index;

   public EnumSetting(int id, E defaultValue, Class<E> enumType) {
      super(id);
      E[] constants = enumType.getEnumConstants();
      this.values = Arrays.asList(constants);
      this.index = this.values.indexOf(defaultValue);
      this.defaultIndex = this.index;
   }

   public E getValue() {
      if (this.index < 0 || this.index >= this.values.size()) {
         this.index = this.defaultIndex;
      }

      return this.values.get(this.index);
   }

   public void setValue(Object value) {
      this.setIndex(this.values.indexOf(value));
   }

   public int getIndex() {
      return this.index;
   }

   public void setIndex(int newIndex) {
      int limit = this.values.size();
      this.index = newIndex >= 0 && newIndex < limit ? newIndex : this.defaultIndex;
      this.fireChanged();
   }

   public int getDefaultIndex() {
      return this.defaultIndex;
   }

   public void next() {
      if (this.index < this.values.size() - 1) {
         this.index++;
      } else {
         this.index = 0;
      }

      this.fireChanged();
   }

   public void previous() {
      if (this.index > 0) {
         this.index--;
      } else {
         this.index = this.values.size() - 1;
      }

      this.fireChanged();
   }

   public boolean is(E value) {
      return value != null && this.index == value.ordinal();
   }

   public List<E> getValues() {
      return this.values;
   }

   @Override
   public void reset() {
      this.setIndex(this.defaultIndex);
   }
}
