package dev.skiddy.module.impl.mode;

import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public enum WeatherState {
   CLEAR("Clear Skies", "Rain stopped", new ItemStack(Items.SUNFLOWER)),
   RAIN("Rain", "Started raining", new ItemStack(Items.WATER_BUCKET)),
   THUNDER("Thunderstorm", "Storm incoming", new ItemStack(Items.LIGHTNING_ROD));

   public final String displayName;
   public final String description;
   public final ItemStack icon;

   WeatherState(String displayName, String description, ItemStack icon) {
      this.displayName = displayName;
      this.description = description;
      this.icon = icon;
   }
}
