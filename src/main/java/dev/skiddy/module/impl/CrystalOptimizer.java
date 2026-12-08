package dev.skiddy.module.impl;

import dev.skiddy.event.PacketSendEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import net.minecraft.entity.Entity.RemovalReason;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket.Handler;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.Vec3d;

public class CrystalOptimizer extends Module {
   @Override
   public void init() {
      this.setModuleInfo(181, -1, ModuleCategory.COMBAT);
   }

   @Subscribe
   public void onPacketSend(PacketSendEvent event) {
      Packet<?> packet = event.packet;
      if (packet instanceof PlayerInteractEntityC2SPacket) {
         ((PlayerInteractEntityC2SPacket)packet).handle(new CrystalOptimizer.CrystalAttackHandler());
      }
   }

   private class CrystalAttackHandler implements Handler {
      @Override
      public void interact(Hand hand) {
      }

      @Override
      public void interactAt(Hand hand, Vec3d pos) {
      }

      @Override
      public void attack() {
         if (CrystalOptimizer.this.client.crosshairTarget != null) {
            if (CrystalOptimizer.this.client.crosshairTarget.getType() == Type.ENTITY) {
               if (CrystalOptimizer.this.client.crosshairTarget instanceof EntityHitResult entityHit) {
                  if (entityHit.getEntity() instanceof EndCrystalEntity) {
                     entityHit.getEntity().remove(RemovalReason.KILLED);
                     entityHit.getEntity().setRemoved(RemovalReason.KILLED);
                     entityHit.getEntity().onRemoved();
                  }
               }
            }
         }
      }
   }
}
