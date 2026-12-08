package dev.skiddy.event;

import java.util.function.Consumer;

public record EventListener(Object listener, Class<?> eventType, Consumer<Event> consumer, int priority) {
   public void invoke(Event event) {
      this.consumer.accept(event);
   }
}
