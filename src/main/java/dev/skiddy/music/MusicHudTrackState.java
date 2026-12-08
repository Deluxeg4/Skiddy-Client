package dev.skiddy.music;

import dev.skiddy.module.impl.MusicHUD;
import dev.skiddy.render.text.FontManager;

public class MusicHudTrackState {
   private String text;
   private long fontGeneration;
   private int textWidth;
   public final MusicHUD musicHud;

   public MusicHudTrackState(MusicHUD musicHud) {
      this.musicHud = musicHud;
      this.fontGeneration = -1L;
   }

   public int width(String text) {
      long fontGeneration = FontManager.getGeneration();
      if (text != this.text || fontGeneration != this.fontGeneration) {
         this.text = text;
         this.fontGeneration = fontGeneration;
         this.textWidth = this.musicHud.textWidth(text);
      }

      return this.textWidth;
   }
}
