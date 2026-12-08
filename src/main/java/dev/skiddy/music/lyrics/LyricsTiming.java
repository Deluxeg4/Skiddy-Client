package dev.skiddy.music.lyrics;

public class LyricsTiming {
   private LyricsTiming() {
   }

   public static double lineProgress(Lyrics lyrics, int lineIndex, long positionMs) {
      if (lineIndex >= 0 && lineIndex < lyrics.lines().size()) {
         double progress = Math.clamp((positionMs - lyrics.lines().get(lineIndex).time()) / 200.0, 0.0, 1.0);
         return Math.pow(1.0 - progress, 3.0);
      } else {
         return 0.0;
      }
   }

   public static boolean isInterlude(Lyrics lyrics, int lineIndex) {
      return lineIndex < 0 || lineIndex >= lyrics.lines().size() || lyrics.lines().get(lineIndex).text().isBlank();
   }
}
