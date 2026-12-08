package dev.skiddy.hud.element;

import dev.skiddy.module.Module;
import java.util.Objects;

public final class HotkeyRow {
   public final Module module;
   public final String name;
   public final String keyName;
   public final float nameWidth;
   public final float keyWidth;
   public final float smallKeyWidth;

   public HotkeyRow(Module module, String name, String keyName, float nameWidth, float keyWidth, float smallKeyWidth) {
      this.module = module;
      this.name = name;
      this.keyName = keyName;
      this.nameWidth = nameWidth;
      this.keyWidth = keyWidth;
      this.smallKeyWidth = smallKeyWidth;
   }

   @Override
   public String toString() {
      return "ToggleToast[module="
         + this.module
         + ", name="
         + this.name
         + ", keyName="
         + this.keyName
         + ", nameWidth="
         + this.nameWidth
         + ", keyWidth="
         + this.keyWidth
         + ", smallKeyWidth="
         + this.smallKeyWidth
         + "]";
   }

   @Override
   public int hashCode() {
      int result = 0;
      result = 31 * result + Objects.hashCode(this.module);
      result = 31 * result + Objects.hashCode(this.name);
      result = 31 * result + Objects.hashCode(this.keyName);
      result = 31 * result + Float.hashCode(this.nameWidth);
      result = 31 * result + Float.hashCode(this.keyWidth);
      return 31 * result + Float.hashCode(this.smallKeyWidth);
   }

   @Override
   public boolean equals(Object that) {
      if (this == that) {
         return true;
      } else {
         return !(that instanceof HotkeyRow other)
            ? false
            : Objects.equals(this.module, other.module)
               && Objects.equals(this.name, other.name)
               && Objects.equals(this.keyName, other.keyName)
               && Float.compare(this.nameWidth, other.nameWidth) == 0
               && Float.compare(this.keyWidth, other.keyWidth) == 0
               && Float.compare(this.smallKeyWidth, other.smallKeyWidth) == 0;
      }
   }

   public Module getModule() {
      return this.module;
   }

   public String name() {
      return this.name;
   }

   public String keyName() {
      return this.keyName;
   }

   public float nameWidth() {
      return this.nameWidth;
   }

   public float keyWidth() {
      return this.keyWidth;
   }

   public float smallKeyWidth() {
      return this.smallKeyWidth;
   }
}
