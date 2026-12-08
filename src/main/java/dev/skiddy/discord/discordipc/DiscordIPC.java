package dev.skiddy.discord.discordipc;

import com.google.gson.JsonObject;
import dev.skiddy.discord.discordipc.connection.Connection;
import java.lang.management.ManagementFactory;
import java.util.function.BiConsumer;

public class DiscordIPC {
   private static final long CLIENT_ID = 1579379214652801036L;
   private static BiConsumer<Integer, String> onError = (code, message) -> onError(code, message);
   private static Connection connection;
   private static Runnable onReady;
   private static boolean receivedDispatch;
   private static JsonObject queuedActivity;

   public static void setOnError(BiConsumer<Integer, String> errorHandler) {
      onError = errorHandler;
   }

   public static boolean start(Runnable readyCallback) {
      connection = Connection.open(packet -> onPacket(packet));
      if (connection == null) {
         return false;
      }

      onReady = readyCallback;
      JsonObject handshake = new JsonObject();
      handshake.addProperty("v", 1);
      handshake.addProperty("client_id", Long.toString(1579379214652801036L));
      connection.send(Opcode.Handshake, handshake);
      return true;
   }

   public static boolean isConnected() {
      return connection != null;
   }

   public static void setActivity(RichPresence presence) {
      if (connection != null) {
         queuedActivity = presence.toJson();
         if (receivedDispatch) {
            sendActivity();
         }
      }
   }

   public static void stop() {
      if (connection != null) {
         connection.close();
         connection = null;
         onReady = null;
         receivedDispatch = false;
         queuedActivity = null;
      }
   }

   private static void sendActivity() {
      JsonObject args = new JsonObject();
      args.addProperty("pid", getPID());
      args.add("activity", queuedActivity);
      JsonObject command = new JsonObject();
      command.addProperty("cmd", "SET_ACTIVITY");
      command.add("args", args);
      connection.send(Opcode.Frame, command);
      queuedActivity = null;
   }

   private static void onPacket(Packet packet) {
      if (packet.opcode() == Opcode.Close) {
         if (onError != null) {
            onError.accept(packet.data().get("code").getAsInt(), packet.data().get("message").getAsString());
         }

         stop();
      } else if (packet.opcode() == Opcode.Frame) {
         JsonObject data = packet.data();
         if (data.has("evt")) {
            if (packet.data().get("evt").getAsString().equals("ERROR")) {
               JsonObject error = packet.data().getAsJsonObject("data");
               if (onError != null) {
                  onError.accept(error.get("code").getAsInt(), error.get("message").getAsString());
               }

               return;
            }

            data = packet.data();
         }

         if (data.has("cmd")) {
            if (packet.data().get("cmd").getAsString().equals("DISPATCH")) {
               receivedDispatch = true;
               if (onReady != null) {
                  onReady.run();
               }

               if (queuedActivity != null) {
                  sendActivity();
               }
            }
         }
      }
   }

   private static int getPID() {
      String name = ManagementFactory.getRuntimeMXBean().getName();
      return Integer.parseInt(name.substring(0, name.indexOf(64)));
   }

   private static void onError(int code, String message) {
      System.err.println("Discord IPC error " + code + " with message: " + message);
   }
}
