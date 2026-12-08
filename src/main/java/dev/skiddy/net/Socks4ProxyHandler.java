package dev.skiddy.net;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPipeline;
import io.netty.handler.codec.socksx.v4.DefaultSocks4CommandRequest;
import io.netty.handler.codec.socksx.v4.Socks4ClientDecoder;
import io.netty.handler.codec.socksx.v4.Socks4ClientEncoder;
import io.netty.handler.codec.socksx.v4.Socks4CommandResponse;
import io.netty.handler.codec.socksx.v4.Socks4CommandStatus;
import io.netty.handler.codec.socksx.v4.Socks4CommandType;
import java.net.InetSocketAddress;
import java.net.SocketAddress;

public class Socks4ProxyHandler extends ProxyHandler {
   private final String username;
   private String decoderName;
   private String encoderName;

   public Socks4ProxyHandler(SocketAddress socketAddress) {
      this(socketAddress, null);
   }

   public Socks4ProxyHandler(SocketAddress socketAddress, String username) {
      super(socketAddress);
      if (username != null && username.isEmpty()) {
         username = null;
      }

      this.username = username;
   }

   @Override
   public String protocol() {
      return "socks4";
   }

   @Override
   public String authScheme() {
      return this.username != null ? "username" : "none";
   }

   public String username() {
      return this.username;
   }

   @Override
   public void addCodec(ChannelHandlerContext channelHandlerContext) throws Exception {
      ChannelPipeline channelPipeline = channelHandlerContext.pipeline();
      String name = channelHandlerContext.name();
      Socks4ClientDecoder socks4ClientDecoder = new Socks4ClientDecoder();
      channelPipeline.addBefore(name, null, socks4ClientDecoder);
      this.decoderName = channelPipeline.context(socks4ClientDecoder).name();
      this.encoderName = this.decoderName + ".encoder";
      channelPipeline.addBefore(name, this.encoderName, Socks4ClientEncoder.INSTANCE);
   }

   @Override
   public void removeEncoder(ChannelHandlerContext channelHandlerContext) throws Exception {
      channelHandlerContext.pipeline().remove(this.encoderName);
   }

   @Override
   public void removeDecoder(ChannelHandlerContext channelHandlerContext) throws Exception {
      channelHandlerContext.pipeline().remove(this.decoderName);
   }

   @Override
   public Object newInitialMessage(ChannelHandlerContext ctx) throws Exception {
      InetSocketAddress address = (InetSocketAddress)this.getRemoteAddress();
      String host = address.isUnresolved() ? address.getHostString() : address.getAddress().getHostAddress();
      return new DefaultSocks4CommandRequest(Socks4CommandType.CONNECT, host, address.getPort(), this.username != null ? this.username : "");
   }

   @Override
   public boolean handleResponse(ChannelHandlerContext channelHandlerContext, Object response) throws Exception {
      Socks4CommandStatus socks4CommandStatus = ((Socks4CommandResponse)response).status();
      if (socks4CommandStatus == Socks4CommandStatus.SUCCESS) {
         return true;
      } else {
         throw new ProxyConnectException(this.exceptionMessage("status: " + socks4CommandStatus));
      }
   }
}
