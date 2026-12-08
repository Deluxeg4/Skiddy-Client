package dev.skiddy.module.impl.support;

import dev.skiddy.setting.ColorPaletteSetting;
import java.util.Set;
import net.minecraft.util.math.ChunkPos;

public record BlockGroup(Set<ChunkPos> chunks, ColorPaletteSetting colorPaletteSetting, double offset) {
   public ColorPaletteSetting getColorPaletteSetting() {
      return this.colorPaletteSetting;
   }
}
