package dev.skiddy.music.mp3;

public class ChannelSideInfo {
   public int[] scfsi = new int[4];
   public GranuleInfo[] gr = new GranuleInfo[2];

   public ChannelSideInfo() {
      this.gr[0] = new GranuleInfo();
      this.gr[1] = new GranuleInfo();
   }
}
