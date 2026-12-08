package dev.skiddy.music.mp3;

public class SideInfo {
   public int main_data_begin = 0;
   public int private_bits = 0;
   public ChannelSideInfo[] ch = new ChannelSideInfo[2];

   public SideInfo() {
      this.ch[0] = new ChannelSideInfo();
      this.ch[1] = new ChannelSideInfo();
   }
}
