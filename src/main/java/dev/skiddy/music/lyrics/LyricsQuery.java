package dev.skiddy.music.lyrics;

import java.util.Objects;

public final class LyricsQuery {
   public final String title;
   public final String artist;
   public final String album;
   public final double duration;

   public LyricsQuery(String title, String artist, String album, double duration) {
      this.title = title;
      this.artist = artist;
      this.album = album;
      this.duration = duration;
   }

   @Override
   public String toString() {
      return "LyricsQuery[title=" + this.title + ", artist=" + this.artist + ", album=" + this.album + ", duration=" + this.duration + "]";
   }

   @Override
   public int hashCode() {
      int result = 0;
      result = 31 * result + Objects.hashCode(this.title);
      result = 31 * result + Objects.hashCode(this.artist);
      result = 31 * result + Objects.hashCode(this.album);
      return 31 * result + Double.hashCode(this.duration);
   }

   @Override
   public boolean equals(Object that) {
      if (this == that) {
         return true;
      } else {
         return !(that instanceof LyricsQuery other)
            ? false
            : Objects.equals(this.title, other.title)
               && Objects.equals(this.artist, other.artist)
               && Objects.equals(this.album, other.album)
               && Double.compare(this.duration, other.duration) == 0;
      }
   }

   public String title() {
      return this.title;
   }

   public String artist() {
      return this.artist;
   }

   public String album() {
      return this.album;
   }

   public double duration() {
      return this.duration;
   }
}
