package dev.skiddy.net;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPipeline;
import io.netty.handler.codec.socksx.v5.DefaultSocks5CommandRequest;
import io.netty.handler.codec.socksx.v5.DefaultSocks5InitialRequest;
import io.netty.handler.codec.socksx.v5.DefaultSocks5PasswordAuthRequest;
import io.netty.handler.codec.socksx.v5.Socks5AddressType;
import io.netty.handler.codec.socksx.v5.Socks5AuthMethod;
import io.netty.handler.codec.socksx.v5.Socks5ClientEncoder;
import io.netty.handler.codec.socksx.v5.Socks5CommandResponse;
import io.netty.handler.codec.socksx.v5.Socks5CommandResponseDecoder;
import io.netty.handler.codec.socksx.v5.Socks5CommandStatus;
import io.netty.handler.codec.socksx.v5.Socks5CommandType;
import io.netty.handler.codec.socksx.v5.Socks5InitialRequest;
import io.netty.handler.codec.socksx.v5.Socks5InitialResponse;
import io.netty.handler.codec.socksx.v5.Socks5InitialResponseDecoder;
import io.netty.handler.codec.socksx.v5.Socks5PasswordAuthResponse;
import io.netty.handler.codec.socksx.v5.Socks5PasswordAuthResponseDecoder;
import io.netty.handler.codec.socksx.v5.Socks5PasswordAuthStatus;
import io.netty.util.NetUtil;
import io.netty.util.internal.StringUtil;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.Arrays;
import java.util.Collections;

public class Socks5ProxyHandler extends ProxyHandler {
   private static final Socks5InitialRequest INIT_REQUEST_NO_AUTH_ONLY = new DefaultSocks5InitialRequest(Collections.singletonList(Socks5AuthMethod.NO_AUTH));
   private static final Socks5InitialRequest INIT_REQUEST_NO_AUTH_OR_PASSWORD = new DefaultSocks5InitialRequest(
      Arrays.asList(Socks5AuthMethod.NO_AUTH, Socks5AuthMethod.PASSWORD)
   );
   private final String username;
   private final String password;
   private String decoderName;
   private String encoderName;

   public Socks5ProxyHandler(SocketAddress socketAddress) {
      this(socketAddress, null, null);
   }

   public Socks5ProxyHandler(SocketAddress socketAddress, String username, String password) {
      super(socketAddress);
      if (username != null && username.isEmpty()) {
         username = null;
      }

      if (password != null && password.isEmpty()) {
         password = null;
      }

      this.username = username;
      this.password = password;
   }

   @Override
   public String protocol() {
      return "socks5";
   }

   @Override
   public String authScheme() {
      return this.socksAuthMethod() == Socks5AuthMethod.PASSWORD ? "password" : "none";
   }

   public String username() {
      return this.username;
   }

   public String password() {
      return this.password;
   }

   @Override
   public void addCodec(ChannelHandlerContext channelHandlerContext) throws Exception {
      ChannelPipeline channelPipeline = channelHandlerContext.pipeline();
      String name = channelHandlerContext.name();
      Socks5InitialResponseDecoder socks5InitialResponseDecoder = new Socks5InitialResponseDecoder();
      channelPipeline.addBefore(name, null, socks5InitialResponseDecoder);
      this.decoderName = channelPipeline.context(socks5InitialResponseDecoder).name();
      this.encoderName = this.decoderName + ".encoder";
      channelPipeline.addBefore(name, this.encoderName, Socks5ClientEncoder.DEFAULT);
   }

   @Override
   public void removeEncoder(ChannelHandlerContext channelHandlerContext) throws Exception {
      channelHandlerContext.pipeline().remove(this.encoderName);
   }

   @Override
   public void removeDecoder(ChannelHandlerContext channelHandlerContext) throws Exception {
      ChannelPipeline channelPipeline = channelHandlerContext.pipeline();
      if (channelPipeline.context(this.decoderName) != null) {
         channelPipeline.remove(this.decoderName);
      }
   }

   @Override
   public Object newInitialMessage(ChannelHandlerContext channelHandlerContext) throws Exception {
      return this.socksAuthMethod() == Socks5AuthMethod.PASSWORD ? INIT_REQUEST_NO_AUTH_OR_PASSWORD : INIT_REQUEST_NO_AUTH_ONLY;
   }

   @Override
   public boolean handleResponse(ChannelHandlerContext channelHandlerContext, Object response) throws Exception {
      if (response instanceof Socks5InitialResponse socks5InitialResponse) {
         Socks5AuthMethod socks5AuthMethod = this.socksAuthMethod();
         Socks5AuthMethod chosenMethod = socks5InitialResponse.authMethod();
         if (chosenMethod != Socks5AuthMethod.NO_AUTH && chosenMethod != socks5AuthMethod) {
            throw new ProxyConnectException(this.exceptionMessage("unexpected authMethod: " + socks5InitialResponse.authMethod()));
         }

         if (chosenMethod == Socks5AuthMethod.NO_AUTH) {
            this.sendConnectCommand(channelHandlerContext);
         } else {
            if (chosenMethod != Socks5AuthMethod.PASSWORD) {
               throw new Error();
            }

            channelHandlerContext.pipeline().replace(this.decoderName, this.decoderName, new Socks5PasswordAuthResponseDecoder());
            this.sendToProxyServer(new DefaultSocks5PasswordAuthRequest(this.username != null ? this.username : "", this.password != null ? this.password : ""));
         }

         return false;
      } else if (response instanceof Socks5PasswordAuthResponse socks5PasswordAuthResponse) {
         if (socks5PasswordAuthResponse.status() != Socks5PasswordAuthStatus.SUCCESS) {
            throw new ProxyConnectException(this.exceptionMessage("authStatus: " + socks5PasswordAuthResponse.status()));
         }

         this.sendConnectCommand(channelHandlerContext);
         return false;
      } else {
         Socks5CommandResponse socks5CommandResponse = (Socks5CommandResponse)response;
         if (socks5CommandResponse.status() != Socks5CommandStatus.SUCCESS) {
            throw new ProxyConnectException(this.exceptionMessage("status: " + socks5CommandResponse.status()));
         } else {
            return true;
         }
      }
   }

   private Socks5AuthMethod socksAuthMethod() {
      return this.username == null && this.password == null ? Socks5AuthMethod.NO_AUTH : Socks5AuthMethod.PASSWORD;
   }

   private void sendConnectCommand(ChannelHandlerContext channelHandlerContext) throws Exception {
      InetSocketAddress inetSocketAddress = (InetSocketAddress)this.getRemoteAddress();
      String hostString;
      Socks5AddressType socks5AddressType;
      if (inetSocketAddress.isUnresolved()) {
         socks5AddressType = Socks5AddressType.DOMAIN;
         hostString = inetSocketAddress.getHostString();
      } else {
         hostString = inetSocketAddress.getAddress().getHostAddress();
         if (NetUtil.isValidIpV4Address(hostString)) {
            socks5AddressType = Socks5AddressType.IPv4;
         } else {
            if (!NetUtil.isValidIpV6Address(hostString)) {
               throw new ProxyConnectException(this.exceptionMessage("unknown address type: " + StringUtil.simpleClassName(hostString)));
            }

            socks5AddressType = Socks5AddressType.IPv6;
         }
      }

      channelHandlerContext.pipeline().replace(this.decoderName, this.decoderName, new Socks5CommandResponseDecoder());
      this.sendToProxyServer(new DefaultSocks5CommandRequest(Socks5CommandType.CONNECT, socks5AddressType, hostString, inetSocketAddress.getPort()));
   }
}
