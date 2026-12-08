package dev.skiddy.setting;

import dev.skiddy.render.icon.IconSources;
import dev.skiddy.util.OreEntry;
import java.util.Set;

public class OreListSetting extends ItemSetSetting<OreEntry> {
   public OreListSetting(Set<OreEntry> set) {
      super(76, IconSources.ores(), set);
   }
}
