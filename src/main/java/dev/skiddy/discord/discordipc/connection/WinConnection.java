package dev.skiddy.discord.discordipc.connection;

import com.google.gson.JsonParser;
import dev.skiddy.discord.discordipc.Opcode;
import dev.skiddy.discord.discordipc.Packet;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.util.function.Consumer;

public class WinConnection extends Connection {
   private final RandomAccessFile pipe;
   private final Consumer<Packet> callback;

   public WinConnection(String path, Consumer<Packet> callback) throws IOException {
      this.pipe = new RandomAccessFile(path, "rw");
      this.callback = callback;
      Thread thread = new Thread(() -> this.run());
      thread.setName("Discord IPC - Read thread");
      thread.start();
   }

   @Override
   public void write(ByteBuffer buffer) {
      try {
         this.pipe.write(buffer.array());
      } catch (IOException exception) {
         exception.printStackTrace();
      }
   }

   private void run() {
      ByteBuffer header = ByteBuffer.allocate(4);

      try {
         while (true) {
            this.readFully(header);
            Opcode opcode = Opcode.valueOf(Integer.reverseBytes(header.getInt(0)));
            this.readFully(header);
            int length = Integer.reverseBytes(header.getInt(0));
            ByteBuffer body = ByteBuffer.allocate(length);
            this.readFully(body);
            String json = Charset.defaultCharset().decode(body.rewind()).toString();
            this.callback.accept(new Packet(opcode, JsonParser.parseString(json).getAsJsonObject()));
         }
      } catch (Exception exception) {
      }
   }

   private void readFully(ByteBuffer buffer) throws IOException {
      buffer.rewind();

      while (this.pipe.length() < buffer.remaining()) {
         Thread.onSpinWait();

         try {
            Thread.sleep(100L);
         } catch (InterruptedException exception) {
            exception.printStackTrace();
         }
      }

      while (buffer.hasRemaining()) {
         this.pipe.getChannel().read(buffer);
      }
   }

   @Override
   public void close() {
      try {
         this.pipe.close();
      } catch (IOException exception) {
         exception.printStackTrace();
      }
   }
}
