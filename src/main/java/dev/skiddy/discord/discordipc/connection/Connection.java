package dev.skiddy.discord.discordipc.connection;

import com.google.gson.JsonObject;
import dev.skiddy.discord.discordipc.Opcode;
import dev.skiddy.discord.discordipc.Packet;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.UUID;
import java.util.function.Consumer;

public abstract class Connection {
   private static final String[] UNIX_TEMP_PATHS = new String[]{"XDG_RUNTIME_DIR", "TMPDIR", "TMP", "TEMP"};

   public static Connection open(Consumer<Packet> callback) {
      boolean windows = System.getProperty("os.name").toLowerCase().contains("win");
      if (windows) {
         for (int index = 0; index < 10; index++) {
            try {
               return new WinConnection("\\\\?\\pipe\\discord-ipc-" + index, callback);
            } catch (IOException var7) {
            }
         }

         return null;
      } else {
         String directory = null;

         for (String variable : UNIX_TEMP_PATHS) {
            directory = System.getenv(variable);
            if (directory != null) {
               break;
            }
         }

         if (directory == null) {
            directory = "/tmp";
         }

         String path = directory + "/discord-ipc-";

         for (int index = 0; index < 10; index++) {
            try {
               return new UnixConnection(path + index, callback);
            } catch (IOException var8) {
            }
         }

         return null;
      }
   }

   public void send(Opcode opcode, JsonObject data) {
      data.addProperty("nonce", UUID.randomUUID().toString());
      byte[] bytes = data.toString().getBytes();
      ByteBuffer buffer = ByteBuffer.allocate(bytes.length + 8);
      buffer.putInt(Integer.reverseBytes(opcode.ordinal()));
      buffer.putInt(Integer.reverseBytes(bytes.length));
      buffer.put(bytes);
      buffer.rewind();
      this.write(buffer);
   }

   public abstract void write(ByteBuffer var1);

   public abstract void close();
}
