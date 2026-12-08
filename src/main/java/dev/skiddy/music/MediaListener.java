package dev.skiddy.music;

public interface MediaListener {
   void onTrack(MediaSnapshot var1, long var2, long var4);

   void onArtwork(MediaArtwork var1);

   void onClear();
}
