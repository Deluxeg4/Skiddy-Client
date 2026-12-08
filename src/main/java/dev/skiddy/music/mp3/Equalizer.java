package dev.skiddy.music.mp3;

public class Equalizer {
   public static final float BAND_NOT_PRESENT = Float.NEGATIVE_INFINITY;
   public static final Equalizer equalizer = new Equalizer();
   private final float[] settings = new float[32];

   public Equalizer() {
   }

   public Equalizer(float[] settings) {
      this.setFrom(settings);
   }

   public Equalizer(EqFunction eqFunction) {
      this.setFrom(eqFunction);
   }

   public void setFrom(float[] eq) {
      this.reset();
      int max = eq.length > 32 ? 32 : eq.length;

      for (int i = 0; i < max; i++) {
         this.settings[i] = this.limit(eq[i]);
      }
   }

   public void setFrom(EqFunction eqFunction) {
      this.reset();
      int max = 32;

      for (int i = 0; i < max; i++) {
         this.settings[i] = this.limit(eqFunction.getBand());
      }
   }

   public void setFrom(Equalizer equalizer) {
      if (equalizer != this) {
         this.setFrom(equalizer.settings);
      }
   }

   public void reset() {
      for (int i = 0; i < 32; i++) {
         this.settings[i] = 0.0F;
      }
   }

   public int getBandCount() {
      return this.settings.length;
   }

   public float setBand(int band, float neweq) {
      float eq = 0.0F;
      if (band >= 0 && band < 32) {
         eq = this.settings[band];
         this.settings[band] = this.limit(neweq);
      }

      return eq;
   }

   public float getBand(int band) {
      float eq = 0.0F;
      if (band >= 0 && band < 32) {
         eq = this.settings[band];
      }

      return eq;
   }

   private float limit(float eq) {
      if (eq == Float.NEGATIVE_INFINITY) {
         return eq;
      } else if (eq > 1.0F) {
         return 1.0F;
      } else {
         return eq < -1.0F ? -1.0F : eq;
      }
   }

   public float[] getBandFactors() {
      float[] factors = new float[32];
      int max = 32;

      for (int i = 0; i < max; i++) {
         factors[i] = this.getBandFactor(this.settings[i]);
      }

      return factors;
   }

   public float getBandFactor(float eq) {
      return eq == Float.NEGATIVE_INFINITY ? 0.0F : (float)Math.pow(2.0, eq);
   }
}
