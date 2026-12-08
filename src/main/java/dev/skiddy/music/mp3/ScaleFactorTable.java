package dev.skiddy.music.mp3;

public class ScaleFactorTable {
   public int[] l;
   public int[] s;
   public final LayerIIIDecoder decoder;

   public ScaleFactorTable(LayerIIIDecoder decoder) {
      this.decoder = decoder;
      this.l = new int[5];
      this.s = new int[3];
   }

   public ScaleFactorTable(LayerIIIDecoder decoder, int[] thel, int[] thes) {
      this.decoder = decoder;
      this.l = thel;
      this.s = thes;
   }
}
