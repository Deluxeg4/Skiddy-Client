package dev.skiddy.event;

import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;

public class EntitySpawnEvent extends CancellableEvent {
   public EntitySpawnS2CPacket packet;

   public EntitySpawnEvent(EntitySpawnS2CPacket entitySpawnS2CPacket) {
      this.packet = entitySpawnS2CPacket;
   }
}
