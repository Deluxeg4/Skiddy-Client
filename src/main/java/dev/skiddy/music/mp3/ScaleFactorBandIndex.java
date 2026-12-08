package dev.skiddy.music.mp3;

public class ScaleFactorBandIndex {
   public int[] l;
   public int[] s;

   public ScaleFactorBandIndex() {
      this.l = new int[23];
      this.s = new int[14];
   }

   public ScaleFactorBandIndex(int[] thel, int[] thes) {
      this.l = thel;
      this.s = thes;
   }
}
