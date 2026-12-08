package dev.skiddy.net;

import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import io.netty.channel.PendingWriteQueue;
import io.netty.util.ReferenceCountUtil;
import io.netty.util.concurrent.DefaultPromise;
import io.netty.util.concurrent.EventExecutor;
import io.netty.util.concurrent.Future;
import io.netty.util.internal.ObjectUtil;
import io.netty.util.internal.logging.InternalLogger;
import io.netty.util.internal.logging.InternalLoggerFactory;
import java.net.SocketAddress;
import java.nio.channels.ConnectionPendingException;
import java.util.concurrent.TimeUnit;

public abstract class ProxyHandler extends ChannelDuplexHandler {
   private static final InternalLogger logger = InternalLoggerFactory.getInstance(ProxyHandler.class);
   private final SocketAddress proxyAddress;
   private volatile SocketAddress remoteAddress;
   private volatile long connectTimeoutMillis = 10000L;
   private volatile ChannelHandlerContext ctx;
   private PendingWriteQueue pendingWrites;
   private boolean finished;
   private boolean suppressChannelReadComplete;
   private boolean flushedPrematurely;
   private final ProxyHandler.LazyChannelPromise lazyChannelPromise = new ProxyHandler.LazyChannelPromise();
   private Future<?> connectTimeoutFuture;
   private final ChannelFutureListener writeListener = future -> {
      if (!future.isSuccess()) {
         this.setConnectFailure(future.cause());
      }
   };

   public ProxyHandler(SocketAddress proxyAddress) {
      this.proxyAddress = ObjectUtil.checkNotNull(proxyAddress, "proxyAddress");
   }

   public abstract String protocol();

   public abstract String authScheme();

   public final SocketAddress proxyAddress() {
      return this.proxyAddress;
   }

   public final SocketAddress getRemoteAddress() {
      return this.remoteAddress;
   }

   public final boolean isConnected() {
      return this.lazyChannelPromise.isSuccess();
   }

   public final Future<Channel> getLazyChannelPromise() {
      return this.lazyChannelPromise;
   }

   public final long getConnectTimeoutMillis() {
      return this.connectTimeoutMillis;
   }

   public final void setConnectTimeoutMillis(long connectTimeoutMillis) {
      if (connectTimeoutMillis <= 0L) {
         connectTimeoutMillis = 0L;
      }

      this.connectTimeoutMillis = connectTimeoutMillis;
   }

   @Override
   public final void handlerAdded(ChannelHandlerContext ctx) throws Exception {
      this.ctx = ctx;
      this.addCodec(ctx);
      if (ctx.channel().isActive()) {
         this.sendInitialMessage(ctx);
      }
   }

   public abstract void addCodec(ChannelHandlerContext var1) throws Exception;

   public abstract void removeEncoder(ChannelHandlerContext var1) throws Exception;

   public abstract void removeDecoder(ChannelHandlerContext var1) throws Exception;

   @Override
   public final void connect(ChannelHandlerContext ctx, SocketAddress remoteAddress, SocketAddress localAddress, ChannelPromise promise) throws Exception {
      if (this.remoteAddress != null) {
         promise.setFailure(new ConnectionPendingException());
      } else {
         this.remoteAddress = remoteAddress;
         ctx.connect(this.proxyAddress, localAddress, promise);
      }
   }

   @Override
   public final void channelActive(ChannelHandlerContext ctx) throws Exception {
      this.sendInitialMessage(ctx);
      ctx.fireChannelActive();
   }

   private void sendInitialMessage(ChannelHandlerContext ctx) throws Exception {
      long connectTimeoutMillis = this.connectTimeoutMillis;
      if (connectTimeoutMillis > 0L) {
         this.connectTimeoutFuture = ctx.executor().schedule(() -> {
            if (!this.lazyChannelPromise.isDone()) {
               this.setConnectFailure(new ProxyConnectException(this.exceptionMessage("timeout")));
            }
         }, connectTimeoutMillis, TimeUnit.MILLISECONDS);
      }

      Object initialMessage = this.newInitialMessage(ctx);
      if (initialMessage != null) {
         this.sendToProxyServer(initialMessage);
      }

      readIfNeeded(ctx);
   }

   public abstract Object newInitialMessage(ChannelHandlerContext var1) throws Exception;

   public final void sendToProxyServer(Object msg) {
      this.ctx.writeAndFlush(msg).addListener(this.writeListener);
   }

   @Override
   public final void channelInactive(ChannelHandlerContext ctx) throws Exception {
      if (this.finished) {
         ctx.fireChannelInactive();
      } else {
         this.setConnectFailure(new ProxyConnectException(this.exceptionMessage("disconnected")));
      }
   }

   @Override
   public final void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
      if (this.finished) {
         ctx.fireExceptionCaught(cause);
      } else {
         this.setConnectFailure(cause);
      }
   }

   @Override
   public final void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
      if (this.finished) {
         this.suppressChannelReadComplete = false;
         ctx.fireChannelRead(msg);
      } else {
         this.suppressChannelReadComplete = true;
         Throwable cause = null;

         try {
            boolean done = this.handleResponse(ctx, msg);
            if (done) {
               this.setConnectSuccess();
            }
         } catch (Throwable t) {
            cause = t;
         } finally {
            ReferenceCountUtil.release(msg);
            if (cause != null) {
               this.setConnectFailure(cause);
            }
         }
      }
   }

   public abstract boolean handleResponse(ChannelHandlerContext var1, Object var2) throws Exception;

   private void setConnectSuccess() {
      this.finished = true;
      this.cancelConnectTimeoutFuture();
      if (!this.lazyChannelPromise.isDone()) {
         boolean removedCodec = true;
         removedCodec &= this.safeRemoveEncoder();
         this.ctx.fireUserEventTriggered(new ProxyConnectionEvent(this.protocol(), this.authScheme(), this.proxyAddress, this.remoteAddress));
         removedCodec &= this.safeRemoveDecoder();
         if (removedCodec) {
            this.writePendingWrites();
            if (this.flushedPrematurely) {
               this.ctx.flush();
            }

            this.lazyChannelPromise.trySuccess(this.ctx.channel());
         } else {
            ProxyConnectException cause = new ProxyConnectException("failed to remove all codec handlers added by the proxy handler; bug?");
            this.failPendingWritesAndClose(cause);
         }
      }
   }

   private boolean safeRemoveDecoder() {
      try {
         this.removeDecoder(this.ctx);
         return true;
      } catch (Exception e) {
         logger.warn("Failed to remove proxy decoders:", e);
         return false;
      }
   }

   private boolean safeRemoveEncoder() {
      try {
         this.removeEncoder(this.ctx);
         return true;
      } catch (Exception e) {
         logger.warn("Failed to remove proxy encoders:", e);
         return false;
      }
   }

   private void setConnectFailure(Throwable cause) {
      this.finished = true;
      this.cancelConnectTimeoutFuture();
      if (!this.lazyChannelPromise.isDone()) {
         if (!(cause instanceof ProxyConnectException)) {
            cause = new ProxyConnectException(this.exceptionMessage(cause.toString()), cause);
         }

         this.safeRemoveDecoder();
         this.safeRemoveEncoder();
         this.failPendingWritesAndClose(cause);
      }
   }

   private void failPendingWritesAndClose(Throwable cause) {
      this.failPendingWrites(cause);
      this.lazyChannelPromise.tryFailure(cause);
      this.ctx.fireExceptionCaught(cause);
      this.ctx.close();
   }

   private void cancelConnectTimeoutFuture() {
      if (this.connectTimeoutFuture != null) {
         this.connectTimeoutFuture.cancel(false);
         this.connectTimeoutFuture = null;
      }
   }

   public final String exceptionMessage(String msg) {
      if (msg == null) {
         msg = "";
      }

      StringBuilder buf = new StringBuilder(128 + msg.length())
         .append(this.protocol())
         .append(", ")
         .append(this.authScheme())
         .append(", ")
         .append(this.proxyAddress)
         .append(" => ")
         .append(this.remoteAddress);
      if (!msg.isEmpty()) {
         buf.append(", ").append(msg);
      }

      return buf.toString();
   }

   @Override
   public final void channelReadComplete(ChannelHandlerContext ctx) throws Exception {
      if (this.suppressChannelReadComplete) {
         this.suppressChannelReadComplete = false;
         readIfNeeded(ctx);
      } else {
         ctx.fireChannelReadComplete();
      }
   }

   @Override
   public final void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
      if (this.finished) {
         this.writePendingWrites();
         ctx.write(msg, promise);
      } else {
         this.addPendingWrite(ctx, msg, promise);
      }
   }

   @Override
   public final void flush(ChannelHandlerContext ctx) throws Exception {
      if (this.finished) {
         this.writePendingWrites();
         ctx.flush();
      } else {
         this.flushedPrematurely = true;
      }
   }

   private static void readIfNeeded(ChannelHandlerContext ctx) {
      if (!ctx.channel().config().isAutoRead()) {
         ctx.read();
      }
   }

   private void writePendingWrites() {
      if (this.pendingWrites != null) {
         this.pendingWrites.removeAndWriteAll();
         this.pendingWrites = null;
      }
   }

   private void failPendingWrites(Throwable cause) {
      if (this.pendingWrites != null) {
         this.pendingWrites.removeAndFailAll(cause);
         this.pendingWrites = null;
      }
   }

   private void addPendingWrite(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) {
      PendingWriteQueue pendingWrites = this.pendingWrites;
      if (pendingWrites == null) {
         this.pendingWrites = pendingWrites = new PendingWriteQueue(ctx);
      }

      pendingWrites.add(msg, promise);
   }

   private final class LazyChannelPromise extends DefaultPromise<Channel> {
      @Override
      protected EventExecutor executor() {
         if (ProxyHandler.this.ctx == null) {
            throw new IllegalStateException();
         } else {
            return ProxyHandler.this.ctx.executor();
         }
      }
   }
}
