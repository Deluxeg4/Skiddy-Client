package dev.skiddy.util;

import dev.skiddy.SkiddyClient;
import dev.skiddy.mixin.MinecraftClientAccessor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.WorldChunk;

public class WorldUtils {
   public static List<WorldChunk> loadedChunks() {
      int radius = Math.max(2, SkiddyClient.minecraftClient.options.getClampedViewDistance()) + 3;
      int size = 2 * radius + 1;
      List<WorldChunk> chunks = new ArrayList<>(size * size);
      ChunkPos center = SkiddyClient.minecraftClient.player.getChunkPos();
      int centerX = center.x;
      int centerZ = center.z;
      int minX = centerX - radius;
      int maxX = centerX + radius;
      int minZ = centerZ - radius;
      int maxZ = centerZ + radius;

      for (int x = minX; x <= maxX; x++) {
         for (int z = minZ; z <= maxZ; z++) {
            if (SkiddyClient.minecraftClient.world.isChunkLoaded(x, z)) {
               WorldChunk chunk = SkiddyClient.minecraftClient.world.getChunk(x, z);
               if (chunk != null) {
                  chunks.add(chunk);
               }
            }
         }
      }

      return chunks;
   }

   public static boolean isEnemyNearby() {
      for (PlayerEntity player : SkiddyClient.minecraftClient.world.getPlayers()) {
         if (player != SkiddyClient.minecraftClient.player && player.squaredDistanceTo(SkiddyClient.minecraftClient.player) <= 36.0 && player.isDead()) {
            return true;
         }
      }

      return false;
   }

   public static boolean isBlock(BlockPos pos, Block block) {
      return SkiddyClient.minecraftClient.world.getBlockState(pos).getBlock() == block;
   }

   public static boolean isChargedAnchor(BlockPos pos) {
      return !isBlock(pos, Blocks.RESPAWN_ANCHOR) ? false : SkiddyClient.minecraftClient.world.getBlockState(pos).get(RespawnAnchorBlock.CHARGES) != 0;
   }

   public static boolean isEmptyAnchor(BlockPos pos) {
      return !isBlock(pos, Blocks.RESPAWN_ANCHOR) ? false : SkiddyClient.minecraftClient.world.getBlockState(pos).get(RespawnAnchorBlock.CHARGES) == 0;
   }

   public static void interactBlock(BlockHitResult hit, boolean swing) {
      ActionResult result = SkiddyClient.minecraftClient.interactionManager.interactBlock(SkiddyClient.minecraftClient.player, Hand.MAIN_HAND, hit);
      if (result.isAccepted()) {
         if (result.isAccepted() && swing) {
            SkiddyClient.minecraftClient.player.swingHand(Hand.MAIN_HAND);
         }
      }
   }

   public static void updateBreaking(boolean breaking, boolean ignoreCooldown) {
      if (!breaking) {
         ((MinecraftClientAccessor)SkiddyClient.minecraftClient).setAttackCooldown(0);
      }

      if (ignoreCooldown || ((MinecraftClientAccessor)SkiddyClient.minecraftClient).getAttackCooldown() <= 0) {
         if (!SkiddyClient.minecraftClient.player.isUsingItem()) {
            if (breaking && SkiddyClient.minecraftClient.crosshairTarget != null && SkiddyClient.minecraftClient.crosshairTarget.getType() == Type.BLOCK) {
               BlockHitResult hit = (BlockHitResult)SkiddyClient.minecraftClient.crosshairTarget;
               BlockPos pos = hit.getBlockPos();
               if (!SkiddyClient.minecraftClient.world.getBlockState(pos).isAir()) {
                  Direction side = hit.getSide();
                  if (SkiddyClient.minecraftClient.interactionManager.updateBlockBreakingProgress(pos, side)) {
                     SkiddyClient.minecraftClient.world.spawnBlockBreakingParticle(pos, side);
                     SkiddyClient.minecraftClient.player.swingHand(Hand.MAIN_HAND);
                  }
               }
            } else {
               SkiddyClient.minecraftClient.interactionManager.cancelBlockBreaking();
            }
         }
      }
   }

   public static boolean isFacingAway(PlayerEntity player) {
      if (SkiddyClient.minecraftClient.player != null && player != null) {
         Vec3d ownPos = SkiddyClient.minecraftClient.player.getEntityPos();
         Vec3d otherPos = player.getEntityPos();
         Vec3d toSelf = ownPos.subtract(otherPos).normalize();
         float yaw = player.getYaw();
         float pitch = player.getPitch();
         double dot = new Vec3d(
               -Math.sin(Math.toRadians(yaw)) * Math.cos(Math.toRadians(pitch)),
               -Math.sin(Math.toRadians(pitch)),
               Math.cos(Math.toRadians(yaw)) * Math.cos(Math.toRadians(pitch))
            )
            .normalize()
            .dotProduct(toSelf);
         return dot < 0.0;
      } else {
         return false;
      }
   }

   public static boolean canPlaceCrystal(BlockPos pos) {
      BlockPos above = pos.up();
      if (!SkiddyClient.minecraftClient.world.isAir(above)) {
         return false;
      }

      double x = above.getX();
      double y = above.getY();
      double z = above.getZ();
      List<Entity> entities = SkiddyClient.minecraftClient.world.getOtherEntities(null, new Box(x, y, z, x + 1.0, y + 1.0, z + 1.0));
      entities.removeIf(WorldUtils::isItem);
      return entities.isEmpty();
   }

   public static void attack(Entity entity, boolean swing) {
      SkiddyClient.minecraftClient.interactionManager.attackEntity(SkiddyClient.minecraftClient.player, entity);
      if (swing) {
         SkiddyClient.minecraftClient.player.swingHand(Hand.MAIN_HAND);
      }
   }

   public static Vec2d rotationTo(Entity entity, Vec3d target) {
      double dx = target.x - entity.getX();
      double dy = target.y - entity.getEyeY();
      double dz = target.z - entity.getZ();
      double horizontal = MathHelper.sqrt((float)(dx * dx + dz * dz));
      return new Vec2d(MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(dz, dx)) - 90.0), -MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(dy, horizontal))));
   }

   private static boolean isItem(Entity entity) {
      return entity instanceof ItemEntity;
   }
}
