package dev.skiddy.setting;

import dev.skiddy.render.color.Color;
import dev.skiddy.render.icon.IconSources;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.entity.EntityType;

public class MobColorMapSetting extends ItemColorMapSetting<EntityType<?>> {
   public MobColorMapSetting(Map<EntityType<?>, Color> map) {
      super(165, IconSources.entities(), map);
   }

   public MobColorMapSetting() {
      this(new HashMap<>());
   }
}
