package dev.skiddy.event;

import net.minecraft.network.packet.s2c.play.ChunkDataS2CPacket;

public class ChunkDataEvent implements Event {
   public ChunkDataS2CPacket packet;

   public ChunkDataEvent(ChunkDataS2CPacket chunkDataS2CPacket) {
      this.packet = chunkDataS2CPacket;
   }
}
