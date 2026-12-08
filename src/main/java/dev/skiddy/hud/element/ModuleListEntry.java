package dev.skiddy.hud.element;

import dev.skiddy.module.Module;
import java.util.Objects;

public final class ModuleListEntry {
   public final Module module;
   public final String name;
   public final String text;
   private final float sortWidth;
   public final float width;

   public ModuleListEntry(Module module, String name, String text, float sortWidth, float width) {
      this.module = module;
      this.name = name;
      this.text = text;
      this.sortWidth = sortWidth;
      this.width = width;
   }

   @Override
   public String toString() {
      return "ModuleListEntry[module="
         + this.module
         + ", name="
         + this.name
         + ", text="
         + this.text
         + ", sortWidth="
         + this.sortWidth
         + ", width="
         + this.width
         + "]";
   }

   @Override
   public int hashCode() {
      int result = 0;
      result = 31 * result + Objects.hashCode(this.module);
      result = 31 * result + Objects.hashCode(this.name);
      result = 31 * result + Objects.hashCode(this.text);
      result = 31 * result + Float.hashCode(this.sortWidth);
      return 31 * result + Float.hashCode(this.width);
   }

   @Override
   public boolean equals(Object that) {
      if (this == that) {
         return true;
      } else {
         return !(that instanceof ModuleListEntry other)
            ? false
            : Objects.equals(this.module, other.module)
               && Objects.equals(this.name, other.name)
               && Objects.equals(this.text, other.text)
               && Float.compare(this.sortWidth, other.sortWidth) == 0
               && Float.compare(this.width, other.width) == 0;
      }
   }

   public Module getModule() {
      return this.module;
   }

   public String name() {
      return this.name;
   }

   public String text() {
      return this.text;
   }

   public float sortWidth() {
      return this.sortWidth;
   }

   public float width() {
      return this.width;
   }
}
