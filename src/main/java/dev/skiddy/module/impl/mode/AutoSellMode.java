package dev.skiddy.module.impl.mode;

public enum AutoSellMode {
   Sell("Sell"),
   Order("Order");

   private final String label;

   AutoSellMode(String label) {
      this.label = label;
   }

   @Override
   public String toString() {
      return this.label;
   }
}
