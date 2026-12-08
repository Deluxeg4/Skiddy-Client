package dev.skiddy.event;

public class MouseScrollEvent extends CancellableEvent {
   public double amount;

   public MouseScrollEvent(double amount) {
      this.amount = amount;
   }
}
