package dev.skiddy.module.impl;

import dev.skiddy.event.Render3DEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.render.BoxRenderMode;
import dev.skiddy.render.Renderer3D;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.setting.StorageColorMapSetting;
import dev.skiddy.util.WorldUtils;
import dev.skiddy.util.world.BlockPosMath;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.PistonBlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.WorldChunk;

public class StorageESP extends Module {
   private static final Set<Block> COPPER_CHESTS = Set.of(
      Blocks.COPPER_CHEST,
      Blocks.EXPOSED_COPPER_CHEST,
      Blocks.WEATHERED_COPPER_CHEST,
      Blocks.OXIDIZED_COPPER_CHEST,
      Blocks.WAXED_COPPER_CHEST,
      Blocks.WAXED_EXPOSED_COPPER_CHEST,
      Blocks.WAXED_WEATHERED_COPPER_CHEST,
      Blocks.WAXED_OXIDIZED_COPPER_CHEST
   );
   private static final List<Block> STORAGE_BLOCKS = List.of(
      Blocks.CHEST,
      Blocks.TRAPPED_CHEST,
      Blocks.ENDER_CHEST,
      Blocks.COPPER_CHEST,
      Blocks.EXPOSED_COPPER_CHEST,
      Blocks.WEATHERED_COPPER_CHEST,
      Blocks.OXIDIZED_COPPER_CHEST,
      Blocks.WAXED_COPPER_CHEST,
      Blocks.WAXED_EXPOSED_COPPER_CHEST,
      Blocks.WAXED_WEATHERED_COPPER_CHEST,
      Blocks.WAXED_OXIDIZED_COPPER_CHEST,
      Blocks.SHULKER_BOX,
      Blocks.WHITE_SHULKER_BOX,
      Blocks.ORANGE_SHULKER_BOX,
      Blocks.MAGENTA_SHULKER_BOX,
      Blocks.LIGHT_BLUE_SHULKER_BOX,
      Blocks.YELLOW_SHULKER_BOX,
      Blocks.LIME_SHULKER_BOX,
      Blocks.PINK_SHULKER_BOX,
      Blocks.GRAY_SHULKER_BOX,
      Blocks.LIGHT_GRAY_SHULKER_BOX,
      Blocks.CYAN_SHULKER_BOX,
      Blocks.PURPLE_SHULKER_BOX,
      Blocks.BLUE_SHULKER_BOX,
      Blocks.BROWN_SHULKER_BOX,
      Blocks.GREEN_SHULKER_BOX,
      Blocks.RED_SHULKER_BOX,
      Blocks.BLACK_SHULKER_BOX,
      Blocks.BARREL,
      Blocks.FURNACE,
      Blocks.BLAST_FURNACE,
      Blocks.SMOKER,
      Blocks.SPAWNER,
      Blocks.ENCHANTING_TABLE,
      Blocks.PISTON,
      Blocks.STICKY_PISTON,
      Blocks.HOPPER,
      Blocks.DROPPER,
      Blocks.DISPENSER,
      Blocks.BREWING_STAND
   );
   private NumberSetting alpha;
   private BooleanSetting tracers;
   private NumberSetting renderDistance;
   private StorageColorMapSetting colors;
   private final Color color = new Color();

   @Override
   public void init() {
      this.setModuleInfo(103, -1, ModuleCategory.RENDER);
      this.alpha = new NumberSetting(212, 1.0, 255.0, 125.0, 1.0);
      this.tracers = new BooleanSetting(88, false);
      this.renderDistance = new NumberSetting(131, 1.0, 32.0, 8.0, 1.0);
      this.colors = new StorageColorMapSetting(167, defaults(), STORAGE_BLOCKS);
      Setting[] settings = new Setting[]{this.renderDistance, this.alpha, this.tracers, this.colors};
      this.addSettings(settings);
   }

   private static Map<Block, Color> defaults() {
      Map<Block, Color> colors = new HashMap<>();
      colors.put(Blocks.CHEST, new Color(156, 91, 0));
      colors.put(Blocks.TRAPPED_CHEST, new Color(200, 91, 0));
      colors.put(Blocks.ENDER_CHEST, new Color(117, 0, 255));
      colors.put(Blocks.COPPER_CHEST, new Color(216, 127, 51));
      colors.put(Blocks.SPAWNER, new Color(138, 126, 166));
      colors.put(Blocks.SHULKER_BOX, new Color(134, 0, 158));
      colors.put(Blocks.FURNACE, new Color(125, 125, 125));
      colors.put(Blocks.BARREL, new Color(255, 140, 140));
      colors.put(Blocks.ENCHANTING_TABLE, new Color(80, 80, 255));
      colors.put(Blocks.PISTON, new Color(35, 226, 0));
      return colors;
   }

   @Subscribe
   public void onRender3D(Render3DEvent event) {
      this.renderStorages(event);
   }

   private Color colorOf(BlockEntity blockEntity, int alpha) {
      Block block = blockEntity.getCachedState().getBlock();
      Color color;
      if (blockEntity instanceof ShulkerBoxBlockEntity) {
         color = this.colors.getColor(block);
         if (color == null) {
            color = this.colors.getColor(Blocks.SHULKER_BOX);
         }
      } else if (COPPER_CHESTS.contains(block)) {
         color = this.colors.getColor(block);
         if (color == null) {
            color = this.colors.getColor(Blocks.COPPER_CHEST);
         }
      } else if (blockEntity instanceof PistonBlockEntity) {
         color = this.colors.getColor(block);
         if (color == null) {
            color = this.colors.getColor(Blocks.PISTON);
         }
      } else {
         color = this.colors.getColor(block);
      }

      return color == null ? null : this.color.set(color).setA(alpha);
   }

   private void renderStorages(Render3DEvent event) {
      for (WorldChunk chunk : WorldUtils.loadedChunks()) {
         if (BlockPosMath.isChunkInRange(this.renderDistance, chunk.getPos().x, chunk.getPos().z)) {
            for (BlockPos pos : chunk.getBlockEntityPositions()) {
               BlockEntity blockEntity = this.client.world.getBlockEntity(pos);
               if (blockEntity != null) {
                  int alphaValue = this.alpha.getInt();
                  Color color = this.colorOf(blockEntity, alphaValue);
                  if (color != null) {
                     double minX = pos.getX() + 0.1;
                     double minY = pos.getY() + 0.05;
                     double minZ = pos.getZ() + 0.1;
                     double maxX = pos.getX() + 0.9;
                     double maxY = pos.getY() + 0.85;
                     double maxZ = pos.getZ() + 0.9;
                     event.renderer.box(minX, minY, minZ, maxX, maxY, maxZ, color, color, BoxRenderMode.Sides, 0);
                     if (this.tracers.isValue() && this.client.crosshairTarget != null) {
                        Color tracerColor = this.colorOf(blockEntity, 255);
                        if (tracerColor != null) {
                           event.renderer
                              .line(
                                 minX + 0.4,
                                 minY + 0.4,
                                 minZ + 0.4,
                                 Renderer3D.cameraOrigin.x,
                                 Renderer3D.cameraOrigin.y,
                                 Renderer3D.cameraOrigin.z,
                                 tracerColor
                              );
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
