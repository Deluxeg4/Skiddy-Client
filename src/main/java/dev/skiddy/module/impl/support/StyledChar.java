package dev.skiddy.module.impl.support;

import net.minecraft.text.Style;

public record StyledChar(char character, Style style) {
   public Style getStyle() {
      return this.style;
   }
}
