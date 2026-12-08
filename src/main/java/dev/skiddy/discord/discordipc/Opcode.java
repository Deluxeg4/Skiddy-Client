package dev.skiddy.discord.discordipc;

public enum Opcode {
   Handshake,
   Frame,
   Close,
   Ping,
   Pong;

   private static final Opcode[] VALUES = values();

   public static Opcode valueOf(int index) {
      return VALUES[index];
   }
}
