package dev.skiddy.net;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.security.GeneralSecurityException;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLEngine;
import javax.net.ssl.SSLEngineResult;
import javax.net.ssl.TrustManager;
import javax.net.ssl.SSLEngineResult.HandshakeStatus;
import javax.net.ssl.SSLEngineResult.Status;

public class TlsConnection {
   private static final ByteBuffer EMPTY = ByteBuffer.allocate(0);
   private SocketChannel channel;
   private SSLEngine engine;
   private ByteBuffer netIn;
   private ByteBuffer appIn;
   private ByteBuffer netOut;
   private boolean handshakeComplete;
   private boolean inboundClosed;

   public static SSLEngine createClientSSLEngine(String expectedFingerprint) throws GeneralSecurityException {
      PinnedTrustManager trustManager = new PinnedTrustManager(expectedFingerprint);
      SSLContext context = SSLContext.getInstance("TLSv1.3");
      context.init(null, new TrustManager[]{trustManager}, null);
      SSLEngine engine = context.createSSLEngine();
      engine.setUseClientMode(true);
      engine.setEnabledProtocols(new String[]{"TLSv1.3"});
      return engine;
   }

   public static SSLEngine createEngine(SSLContext context) {
      SSLEngine engine = context.createSSLEngine();
      engine.setUseClientMode(false);
      engine.setEnabledProtocols(new String[]{"TLSv1.3"});
      return engine;
   }

   public void init(SocketChannel channel, SSLEngine engine) throws IOException {
      this.channel = channel;
      this.engine = engine;
      channel.configureBlocking(false);
      this.netIn = ByteBuffer.allocate(engine.getSession().getPacketBufferSize());
      this.appIn = ByteBuffer.allocate(engine.getSession().getApplicationBufferSize());
      this.netOut = ByteBuffer.allocate(engine.getSession().getPacketBufferSize());
      engine.beginHandshake();
   }

   public boolean handshake() throws IOException {
      while (!this.handshakeComplete) {
         HandshakeStatus status = this.engine.getHandshakeStatus();
         if (status != HandshakeStatus.NEED_UNWRAP && status != HandshakeStatus.NEED_UNWRAP_AGAIN) {
            if (status == HandshakeStatus.NEED_TASK) {
               this.runDelegatedTasks();
            } else if (status == HandshakeStatus.NEED_WRAP) {
               if (!this.flush()) {
                  return false;
               }

               this.wrap(EMPTY);
            } else {
               this.handshakeComplete = true;
               this.flush();
            }
         } else {
            if (!this.flush()) {
               return false;
            }

            if (!this.readAndUnwrap()) {
               return false;
            }
         }
      }

      return true;
   }

   public int read(ByteBuffer dst) throws IOException {
      boolean handshakeDone = this.handshake();
      long count = handshakeDone ? 1L : 0L;
      if (!handshakeDone) {
         return 0;
      }

      count = 0L;

      while (true) {
         while (this.appIn.position() <= 0) {
            SSLEngineResult result = this.unwrap();
            if (result == null) {
               if (this.inboundClosed) {
                  return this.readResult(count);
               }

               int read = this.channel.read(this.netIn);
               if (read < 0) {
                  this.inboundClosed = true;
               }

               if (read == 0) {
                  return this.readResult(count);
               }
            } else if (result.getStatus() == Status.CLOSED) {
               this.inboundClosed = true;
               return this.readResult(count);
            }
         }

         if (!dst.hasRemaining()) {
            return this.readResult(count);
         }

         count += this.drain(dst);
      }
   }

   private int readResult(long count) {
      int read = (int)count;
      if (read != 0) {
         return read;
      } else {
         return this.inboundClosed ? -1 : 0;
      }
   }

   public int write(ByteBuffer src) throws IOException {
      boolean handshakeDone = this.handshake();
      int written = handshakeDone ? 1 : 0;
      if (!handshakeDone) {
         return 0;
      }

      written = 0;

      while (src.hasRemaining() && this.flush()) {
         written += this.wrap(src).bytesConsumed();
      }

      this.flush();
      return written;
   }

   public boolean flush() throws IOException {
      ByteBuffer out = this.netOut;
      if (out.position() > 0) {
         this.netOut.flip();
         this.channel.write(this.netOut);
         this.netOut.compact();
      }

      out = this.netOut;
      int pending = out.position();
      return pending == 0;
   }

   public boolean hasPendingWrites() {
      int pending = this.netOut.position();
      return pending > 0;
   }

   public SocketChannel getChannel() {
      return this.channel;
   }

   public void close() throws IOException {
      this.channel.close();
   }

   public boolean isOpen() {
      SocketChannel channel = this.channel;
      return channel.isOpen();
   }

   private void runDelegatedTasks() {
      for (Runnable task = this.engine.getDelegatedTask(); task != null; task = this.engine.getDelegatedTask()) {
         task.run();
      }
   }

   private SSLEngineResult wrap(ByteBuffer src) throws IOException {
      while (true) {
         SSLEngine engine = this.engine;
         SSLEngineResult result = engine.wrap(src, this.netOut);
         if (result.getStatus() != Status.BUFFER_OVERFLOW) {
            if (result.getStatus() == Status.CLOSED) {
               throw new IOException("TLS closed");
            }

            return result;
         }

         this.netOut = grow(this.netOut, this.engine.getSession().getPacketBufferSize());
      }
   }

   private SSLEngineResult unwrap() throws IOException {
      while (true) {
         this.netIn.flip();
         SSLEngineResult result = this.engine.unwrap(this.netIn, this.appIn);
         this.netIn.compact();
         if (result.getStatus() == Status.BUFFER_UNDERFLOW) {
            return null;
         }

         if (result.getStatus() != Status.BUFFER_OVERFLOW) {
            return result;
         }

         this.appIn = grow(this.appIn, this.engine.getSession().getApplicationBufferSize());
      }
   }

   private boolean readAndUnwrap() throws IOException {
      boolean unwrapped = this.unwrapOnce();
      if (unwrapped) {
         return unwrapped;
      } else {
         int read = this.channel.read(this.netIn);
         if (read < 0) {
            throw new IOException("connection closed during handshake");
         } else {
            return read == 0 ? false : this.unwrapOnce();
         }
      }
   }

   private boolean unwrapOnce() throws IOException {
      SSLEngineResult result = this.unwrap();
      if (result != null && result.getStatus() == Status.CLOSED) {
         throw new IOException("TLS closed during handshake");
      } else {
         return result != null;
      }
   }

   private int drain(ByteBuffer dst) {
      this.appIn.flip();
      int count = Math.min(this.appIn.remaining(), dst.remaining());
      dst.put(this.appIn.slice(0, count));
      this.appIn.position(count);
      this.appIn.compact();
      return count;
   }

   private static ByteBuffer grow(ByteBuffer old, int capacity) {
      old.flip();
      return ByteBuffer.allocate(capacity).put(old);
   }
}
