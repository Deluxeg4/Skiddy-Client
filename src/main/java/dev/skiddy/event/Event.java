package dev.skiddy.event;

public interface Event {
   default boolean isCancelled() {
      return false;
   }
}
