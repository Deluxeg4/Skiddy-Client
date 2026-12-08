package dev.skiddy.setting;

import java.util.List;
import net.minecraft.item.Item;

public class ItemSetting extends Setting {
   private final Item defaultValue;
   private final List<Item> allowedValues;
   private Item value;

   public ItemSetting(int id, Item item) {
      this(id, item, null);
   }

   public ItemSetting(int id, Item item, List<Item> list) {
      super(id);
      this.value = item;
      this.defaultValue = item;
      this.allowedValues = list;
   }

   public List<Item> getAllowedValues() {
      return this.allowedValues;
   }

   public Item getValue() {
      return this.value;
   }

   public void setValue(Item item) {
      this.value = item;
      this.fireChanged();
   }

   public Item getDefaultValue() {
      return this.defaultValue;
   }

   @Override
   public void reset() {
      this.setValue(this.defaultValue);
   }
}
