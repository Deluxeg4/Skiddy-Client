package dev.skiddy.net;

import io.netty.util.internal.ObjectUtil;
import io.netty.util.internal.StringUtil;
import java.net.SocketAddress;

public class ProxyConnectionEvent {
   private final String protocol;
   private final String authScheme;
   private final SocketAddress proxyAddress;
   private final SocketAddress destinationAddress;
   private String strVal;

   public ProxyConnectionEvent(String protocol, String authScheme, SocketAddress proxyAddress, SocketAddress destinationAddress) {
      this.protocol = ObjectUtil.checkNotNull(protocol, "protocol");
      this.authScheme = ObjectUtil.checkNotNull(authScheme, "authScheme");
      this.proxyAddress = ObjectUtil.checkNotNull(proxyAddress, "proxyAddress");
      this.destinationAddress = ObjectUtil.checkNotNull(destinationAddress, "destinationAddress");
   }

   public String protocol() {
      return this.protocol;
   }

   public String authScheme() {
      return this.authScheme;
   }

   public SocketAddress proxyAddress() {
      return this.proxyAddress;
   }

   public SocketAddress destinationAddress() {
      return this.destinationAddress;
   }

   @Override
   public String toString() {
      if (this.strVal != null) {
         return this.strVal;
      }

      StringBuilder stringBuilder = new StringBuilder(128)
         .append(StringUtil.simpleClassName(this))
         .append('(')
         .append(this.protocol)
         .append(", ")
         .append(this.authScheme)
         .append(", ")
         .append(this.proxyAddress)
         .append(" => ")
         .append(this.destinationAddress)
         .append(')');
      this.strVal = stringBuilder.toString();
      return this.strVal;
   }
}
