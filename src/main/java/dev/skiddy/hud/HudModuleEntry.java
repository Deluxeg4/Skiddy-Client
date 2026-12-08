package dev.skiddy.hud;

import dev.skiddy.module.ModuleCategory;
import java.util.Objects;

public final class HudModuleEntry {
   public final String name;
   public final boolean enabled;
   public final ModuleCategory moduleCategory;

   public HudModuleEntry(String name, boolean enabled, ModuleCategory moduleCategory) {
      this.name = name;
      this.enabled = enabled;
      this.moduleCategory = moduleCategory;
   }

   @Override
   public String toString() {
      return "HudModuleEntry[name=" + this.name + ", enabled=" + this.enabled + ", moduleCategory=" + this.moduleCategory + "]";
   }

   @Override
   public int hashCode() {
      int result = 0;
      result = 31 * result + Objects.hashCode(this.name);
      result = 31 * result + Boolean.hashCode(this.enabled);
      return 31 * result + Objects.hashCode(this.moduleCategory);
   }

   @Override
   public boolean equals(Object that) {
      if (this == that) {
         return true;
      } else {
         return !(that instanceof HudModuleEntry other)
            ? false
            : Objects.equals(this.name, other.name) && this.enabled == other.enabled && Objects.equals(this.moduleCategory, other.moduleCategory);
      }
   }

   public String name() {
      return this.name;
   }

   public boolean enabled() {
      return this.enabled;
   }

   public ModuleCategory getModuleCategory() {
      return this.moduleCategory;
   }
}
