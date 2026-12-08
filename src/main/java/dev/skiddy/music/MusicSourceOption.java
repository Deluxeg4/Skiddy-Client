package dev.skiddy.music;

import java.util.Objects;

public final class MusicSourceOption {
   public final String text;
   public final boolean active;

   public MusicSourceOption(String text, boolean active) {
      this.text = text;
      this.active = active;
   }

   @Override
   public String toString() {
      return "MusicSourceOption[text=" + this.text + ", active=" + this.active + "]";
   }

   @Override
   public int hashCode() {
      int result = 0;
      result = 31 * result + Objects.hashCode(this.text);
      return 31 * result + Boolean.hashCode(this.active);
   }

   @Override
   public boolean equals(Object that) {
      if (this == that) {
         return true;
      } else {
         return !(that instanceof MusicSourceOption other) ? false : Objects.equals(this.text, other.text) && this.active == other.active;
      }
   }

   public String text() {
      return this.text;
   }

   public boolean active() {
      return this.active;
   }
}
