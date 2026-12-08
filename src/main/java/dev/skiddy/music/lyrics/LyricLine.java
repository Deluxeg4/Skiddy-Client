package dev.skiddy.music.lyrics;

import java.util.Objects;

public final class LyricLine {
   public final long time;
   private final String text;

   public LyricLine(long time, String text) {
      this.time = time;
      this.text = text;
   }

   @Override
   public String toString() {
      return "LyricLine[time=" + this.time + ", text=" + this.text + "]";
   }

   @Override
   public int hashCode() {
      int result = 0;
      result = 31 * result + Long.hashCode(this.time);
      return 31 * result + Objects.hashCode(this.text);
   }

   @Override
   public boolean equals(Object that) {
      if (this == that) {
         return true;
      } else {
         return !(that instanceof LyricLine other) ? false : this.time == other.time && Objects.equals(this.text, other.text);
      }
   }

   public long time() {
      return this.time;
   }

   public String text() {
      return this.text;
   }
}
