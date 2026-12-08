package dev.skiddy.discord.discordipc.connection;

import com.google.gson.JsonParser;
import dev.skiddy.discord.discordipc.Opcode;
import dev.skiddy.discord.discordipc.Packet;
import java.io.IOException;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.Selector;
import java.nio.channels.SocketChannel;
import java.nio.charset.Charset;
import java.util.function.Consumer;

public class UnixConnection extends Connection {
   private final Selector selector = Selector.open();
   private final SocketChannel channel;
   private final Consumer<Packet> callback;
   private static final String THREAD_NAME = "Discord IPC - Read thread";

   public UnixConnection(String path, Consumer<Packet> callback) throws IOException {
      this.channel = SocketChannel.open(UnixDomainSocketAddress.of(path));
      this.callback = callback;
      this.channel.configureBlocking(false);
      this.channel.register(this.selector, 1);
      Thread thread = new Thread(() -> this.run());
      thread.setName("Discord IPC - Read thread");
      thread.start();
   }

   private void run() {
      UnixConnectionState state = UnixConnectionState.Opcode;
      ByteBuffer header = ByteBuffer.allocate(4);
      ByteBuffer body = null;
      Opcode opcode = null;

      try {
         while (true) {
            this.selector.select();
            switch (state) {
               case Opcode:
                  this.channel.read(header);
                  if (!header.hasRemaining()) {
                     opcode = Opcode.valueOf(Integer.reverseBytes(header.getInt(0)));
                     state = UnixConnectionState.Length;
                     header.rewind();
                  }
                  break;
               case Length:
                  this.channel.read(header);
                  if (!header.hasRemaining()) {
                     body = ByteBuffer.allocate(Integer.reverseBytes(header.getInt(0)));
                     state = UnixConnectionState.Data;
                     header.rewind();
                  }
                  break;
               case Data:
                  this.channel.read(body);
                  if (!body.hasRemaining()) {
                     String json = Charset.defaultCharset().decode(body.rewind()).toString();
                     this.callback.accept(new Packet(opcode, JsonParser.parseString(json).getAsJsonObject()));
                     body = null;
                     state = UnixConnectionState.Opcode;
                  }
            }
         }
      } catch (Exception exception) {
      }
   }

   @Override
   public void write(ByteBuffer buffer) {
      try {
         this.channel.write(buffer);
      } catch (IOException exception) {
         exception.printStackTrace();
      }
   }

   @Override
   public void close() {
      try {
         this.selector.close();
         this.channel.close();
      } catch (IOException exception) {
         exception.printStackTrace();
      }
   }
}
