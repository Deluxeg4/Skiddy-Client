package dev.skiddy.mixin;

import dev.skiddy.event.EventBus;
import dev.skiddy.event.PacketReceiveEvent;
import dev.skiddy.event.PacketSendEvent;
import dev.skiddy.module.impl.Proxy;
import dev.skiddy.module.impl.mode.ProxyType;
import dev.skiddy.net.Socks4ProxyHandler;
import dev.skiddy.net.Socks5ProxyHandler;
import io.netty.channel.ChannelPipeline;
import java.net.InetSocketAddress;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.NetworkSide;
import net.minecraft.network.handler.PacketSizeLogger;
import net.minecraft.network.listener.PacketListener;
import net.minecraft.network.packet.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientConnection.class)
public class ClientConnectionMixin {
   @Inject(method = "handlePacket", at = @At("HEAD"), cancellable = true)
   private static void onHandlePacket(Packet<?> packet, PacketListener listener, CallbackInfo ci) {
      PacketReceiveEvent event = new PacketReceiveEvent(packet);
      EventBus.post(event);
      if (event.isCancelled()) {
         ci.cancel();
      }
   }

   @Inject(method = "addHandlers", at = @At("RETURN"), require = 0)
   private static void onAddHandlers(ChannelPipeline pipeline, NetworkSide side, boolean local, PacketSizeLogger packetSizeLogger, CallbackInfo ci) {
      if (side == NetworkSide.CLIENTBOUND && !local) {
         Proxy proxy = Proxy.getInstance();
         if (proxy != null && proxy.isEnabled() && !proxy.host.getValue().isBlank()) {
            int port;
            try {
               port = Integer.parseInt(proxy.port.getValue().trim());
            } catch (NumberFormatException e) {
               return;
            }

            if (port >= 1 && port <= 65535) {
               InetSocketAddress address = new InetSocketAddress(proxy.host.getValue(), port);
               String username = proxy.username.getValue();
               String password = proxy.password.getValue();
               if (proxy.type.is(ProxyType.SOCKS4)) {
                  pipeline.addFirst("socks-proxy", username.isBlank() ? new Socks4ProxyHandler(address) : new Socks4ProxyHandler(address, username));
               } else {
                  pipeline.addFirst("socks-proxy", username.isBlank() ? new Socks5ProxyHandler(address) : new Socks5ProxyHandler(address, username, password));
               }
            }
         }
      }
   }

   @Inject(method = "send(Lnet/minecraft/network/packet/Packet;)V", at = @At("HEAD"), cancellable = true)
   private void onSend(Packet<?> packet, CallbackInfo ci) {
      PacketSendEvent event = new PacketSendEvent(packet);
      EventBus.post(event);
      if (event.isCancelled()) {
         ci.cancel();
      }
   }
}
