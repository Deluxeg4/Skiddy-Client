package dev.skiddy.setting;

import dev.skiddy.render.icon.IconSources;
import java.util.Set;
import net.minecraft.item.Item;

public class SellItemSetSetting extends ItemSetSetting<Item> {
   public SellItemSetSetting(Set<Item> set) {
      super(44, IconSources.items(), set);
   }
}
