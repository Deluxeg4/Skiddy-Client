package dev.skiddy.music;

import dev.skiddy.module.impl.MusicHUD;

public class MusicHudMediaListener implements MediaListener {
   public final MusicHUD musicHud;

   public MusicHudMediaListener(MusicHUD musicHud) {
      this.musicHud = musicHud;
   }

   @Override
   public void onTrack(MediaSnapshot track, long position, long duration) {
      if (this.musicHud.isEnabled()) {
         this.musicHud.onTrack(track, position, duration);
      }
   }

   @Override
   public void onArtwork(MediaArtwork artwork) {
      if (this.musicHud.isEnabled()) {
         this.musicHud.albumArtLoader.onArtwork(artwork);
      }
   }

   @Override
   public void onClear() {
      if (this.musicHud.isEnabled()) {
         this.musicHud.clearTrack();
      }
   }
}
