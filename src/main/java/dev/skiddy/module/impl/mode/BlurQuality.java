package dev.skiddy.module.impl.mode;

public enum BlurQuality {
   Low(1),
   Balanced(2),
   High(3);

   public final int level;

   BlurQuality(int level) {
      this.level = level;
   }
}
