package dev.skiddy.music.radio;

import dev.skiddy.module.impl.Radio;
import dev.skiddy.net.TlsConnection;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.util.concurrent.TimeUnit;

public class ChannelInputStream extends InputStream {
   public final ByteBuffer buffered;
   public final TlsConnection connection;
   public final SelectionKey selectionKey;
   private static final long timeoutInSeconds = 30L;

   public ChannelInputStream(Radio radio, ByteBuffer buffered, TlsConnection connection, SelectionKey selectionKey) {
      this.buffered = buffered;
      this.connection = connection;
      this.selectionKey = selectionKey;
   }

   @Override
   public int read() throws IOException {
      byte[] single = new byte[1];
      return this.read(single, 0, 1) < 0 ? -1 : single[0] & 0xFF;
   }

   @Override
   public int read(byte[] bytes, int offset, int length) throws IOException {
      if (this.buffered.hasRemaining()) {
         int count = Math.min(length, this.buffered.remaining());
         this.buffered.get(bytes, offset, count);
         return count;
      }

      ByteBuffer target = ByteBuffer.wrap(bytes, offset, length);
      long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30L);

      while (true) {
         int read = this.connection.read(target);
         if (read != 0) {
            return read;
         }

         Radio.awaitIo(this.selectionKey, this.connection, deadline);
      }
   }

   @Override
   public void close() throws IOException {
      this.connection.close();
      this.selectionKey.selector().close();
   }
}
