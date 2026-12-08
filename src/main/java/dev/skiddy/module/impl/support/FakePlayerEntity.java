package dev.skiddy.module.impl.support;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.Entity.RemovalReason;
import net.minecraft.entity.player.PlayerEntity;
import org.jetbrains.annotations.Nullable;

public class FakePlayerEntity extends OtherClientPlayerEntity {
   private final UUID copiedUuid;
   @Nullable
   private PlayerListEntry playerListEntry;

   public FakePlayerEntity(PlayerEntity original, float health, boolean copyInventory) {
      super(MinecraftClient.getInstance().world, new GameProfile(UUID.randomUUID(), original.getName().getString()));
      this.copiedUuid = original.getUuid();
      this.setPosition(original.getX(), original.getY(), original.getZ());
      this.setYaw(original.getYaw());
      this.setPitch(original.getPitch());
      this.lastYaw = original.getYaw();
      this.lastPitch = original.getPitch();
      this.setHeadYaw(original.getHeadYaw());
      this.lastHeadYaw = original.getHeadYaw();
      this.setBodyYaw(original.getBodyYaw());
      this.lastBodyYaw = original.getBodyYaw();
      this.setPose(original.getPose());
      this.setHealth(health);
      this.setNoGravity(true);
      if (copyInventory) {
         for (EquipmentSlot slot : EquipmentSlot.values()) {
            this.equipStack(slot, original.getEquippedStack(slot).copy());
         }
      }
   }

   public void spawn() {
      this.unsetRemoved();
      MinecraftClient.getInstance().world.addEntity(this);
   }

   public void despawn() {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.world != null) {
         RemovalReason reason = RemovalReason.DISCARDED;
         int id = this.getId();
         client.world.removeEntity(id, reason);
      }

      this.setRemoved(RemovalReason.DISCARDED);
   }

   @Nullable
   @Override
   public PlayerListEntry getPlayerListEntry() {
      FakePlayerEntity fakePlayerEntity = this;
      MinecraftClient minecraftClient;
      if (fakePlayerEntity.playerListEntry == null && (minecraftClient = MinecraftClient.getInstance()).getNetworkHandler() != null) {
         this.playerListEntry = minecraftClient.getNetworkHandler().getPlayerListEntry(this.copiedUuid);
      }

      fakePlayerEntity = this;
      return fakePlayerEntity.playerListEntry;
   }
}
