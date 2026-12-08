package dev.skiddy.net;

import java.net.ConnectException;

public class ProxyConnectException extends ConnectException {
   public ProxyConnectException() {
   }

   public ProxyConnectException(String message) {
      super(message);
   }

   public ProxyConnectException(Throwable throwable) {
      this.initCause(throwable);
   }

   public ProxyConnectException(String message, Throwable throwable) {
      super(message);
      this.initCause(throwable);
   }
}
