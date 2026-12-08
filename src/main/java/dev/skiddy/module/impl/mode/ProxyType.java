package dev.skiddy.module.impl.mode;

public enum ProxyType {
   SOCKS4("SOCKS4"),
   SOCKS5("SOCKS5");

   private final String label;

   ProxyType(String label) {
      this.label = label;
   }

   @Override
   public String toString() {
      return this.label;
   }
}
