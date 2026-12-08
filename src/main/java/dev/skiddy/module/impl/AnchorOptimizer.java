package dev.skiddy.module.impl;

import dev.skiddy.event.PacketSendEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.attribute.EnvironmentAttributes;

public class AnchorOptimizer extends Module {
   @Override
   public void init() {
      this.setModuleInfo(60, -1, ModuleCategory.COMBAT);
   }

   @Subscribe
   public void onPacketSend(PacketSendEvent event) {
      if (event.packet instanceof PlayerInteractBlockC2SPacket interact) {
         if (this.client.world != null && this.client.player != null && !this.client.isInSingleplayer()) {
            if (interact.getHand() == Hand.MAIN_HAND && !this.client.player.isSpectator()) {
               BlockPos pos = interact.getBlockHitResult().getBlockPos();
               BlockState state = this.client.world.getBlockState(pos);
               if (state.isOf(Blocks.RESPAWN_ANCHOR)) {
                  if (state.get(RespawnAnchorBlock.CHARGES) != 0) {
                     ItemStack mainHand = this.client.player.getMainHandStack();
                     ItemStack offHand = this.client.player.getOffHandStack();
                     boolean sneaking = this.client.player.shouldCancelInteraction();
                     if (!sneaking || mainHand.isEmpty() && offHand.isEmpty()) {
                        if (state.get(RespawnAnchorBlock.CHARGES) >= 4 || !mainHand.isOf(Items.GLOWSTONE) && !offHand.isOf(Items.GLOWSTONE)) {
                           if (!this.client.world.getEnvironmentAttributes().getAttributeValue(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS_GAMEPLAY, pos)) {
                              this.client.world.setBlockState(pos, Blocks.AIR.getDefaultState());
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
