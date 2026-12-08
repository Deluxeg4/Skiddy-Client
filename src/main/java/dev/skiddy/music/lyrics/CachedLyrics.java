package dev.skiddy.music.lyrics;

import java.util.Objects;

public final class CachedLyrics {
   public final Lyrics lyrics;
   public final long validUntil;

   public CachedLyrics(Lyrics lyrics, long validUntil) {
      this.lyrics = lyrics;
      this.validUntil = validUntil;
   }

   @Override
   public String toString() {
      return "CachedLyrics[lyrics=" + this.lyrics + ", validUntil=" + this.validUntil + "]";
   }

   @Override
   public int hashCode() {
      int result = 0;
      result = 31 * result + Objects.hashCode(this.lyrics);
      return 31 * result + Long.hashCode(this.validUntil);
   }

   @Override
   public boolean equals(Object that) {
      if (this == that) {
         return true;
      } else {
         return !(that instanceof CachedLyrics other) ? false : Objects.equals(this.lyrics, other.lyrics) && this.validUntil == other.validUntil;
      }
   }

   public Lyrics getLyrics() {
      return this.lyrics;
   }

   public long validUntil() {
      return this.validUntil;
   }
}
