package dev.skiddy.module.impl.mode;

public enum AspectRatioPreset {
   STRETCHED_4_3("4:3", 1.3333334F),
   STRETCHED_5_4("5:4", 1.25F),
   SQUARE_1_1("1:1", 1.0F),
   WIDE_16_10("16:10", 1.6F),
   ULTRAWIDE_21_9("21:9", 2.3333333F);

   private final String label;
   public final float ratio;

   AspectRatioPreset(String label, float ratio) {
      this.label = label;
      this.ratio = ratio;
   }

   @Override
   public String toString() {
      return this.label;
   }
}
