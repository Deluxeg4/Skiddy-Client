package dev.skiddy.module.impl;

import dev.skiddy.event.BlockStateChangeEvent;
import dev.skiddy.event.ChunkDataEvent;
import dev.skiddy.event.HudRenderEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.gui.PanelRenderer;
import dev.skiddy.hud.HudEditorRegistry;
import dev.skiddy.hud.HudSettingsPanel;
import dev.skiddy.mixin.MobSpawnerLogicAccessor;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.render.Renderer2D;
import dev.skiddy.render.Renderer3D;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.BlockListSetting;
import dev.skiddy.setting.ColorPaletteSetting;
import dev.skiddy.setting.PositionSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.WorldUtils;
import dev.skiddy.util.world.BlockNames;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.block.spawner.MobSpawnerLogic;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

public class BlockNotifier extends Module {
   private ColorPaletteSetting accentColor;
   private BlockListSetting blocks;
   private PositionSetting position;
   private final Set<BlockPos> notified = ConcurrentHashMap.newKeySet();
   private final Queue<BlockPos> pending = new ConcurrentLinkedQueue<>();
   private final Map<Block, Integer> countsByBlock = new ConcurrentHashMap<>();
   private final Color backgroundColor = new Color();
   private final Color titleColor = new Color();
   private final Color subtitleColor = new Color();
   private final Color barBackgroundColor = new Color();
   private final Color barColor = new Color();
   private ExecutorService scanner;
   private boolean showing = false;
   private long shownAt = 0L;
   private String title = "";
   private String subtitle = "";
   private ItemStack itemStack = ItemStack.EMPTY;
   private String layoutTitle;
   private String layoutSubtitle;
   private int layoutScreenWidth = -1;
   private int textWidth;
   private int panelWidth;
   private String trimmedTitle = "";
   private String trimmedSubtitle = "";

   @Override
   public void init() {
      this.setModuleInfo(135, -1, ModuleCategory.RENDER);
      this.accentColor = new ColorPaletteSetting(41, 155, 100, 255);
      this.blocks = new BlockListSetting(20, Set.of(Blocks.SPAWNER));
      this.position = new PositionSetting(224);
      Setting[] settings = new Setting[]{this.blocks, this.position, this.accentColor};
      this.addSettings(settings);
      HudSettingsPanel.register("Block Notifier", this);
      HudEditorRegistry.setListener("Block Notifier", this.position::set);
      this.blocks.onChanged(() -> this.onBlocksChanged());
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.notified.clear();
      this.pending.clear();
      this.countsByBlock.clear();
      this.showing = false;
      if (this.scanner != null && !this.scanner.isShutdown()) {
         this.scanner.shutdownNow();
      }

      this.scanner = Executors.newSingleThreadExecutor();
      if (this.client.world != null) {
         for (WorldChunk element : WorldUtils.loadedChunks()) {
            this.scheduleScan(element);
         }
      }
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.notified.clear();
      this.pending.clear();
      this.countsByBlock.clear();
      this.showing = false;
      if (this.scanner != null) {
         if (!this.scanner.isShutdown()) {
            this.scanner.shutdownNow();
         }
      }
   }

   @Subscribe
   public void onChunkData(ChunkDataEvent event) {
      if (this.client.world != null) {
         WorldChunk chunk = this.client.world.getChunk(event.packet.getChunkX(), event.packet.getChunkZ());
         this.scheduleScan(chunk);
      }
   }

   @Subscribe
   public void onBlockStateChange(BlockStateChangeEvent event) {
      Set<Block> watched = this.blocks.getValues();
      if (!watched.isEmpty()) {
         Block block = event.newState.getBlock();
         if (watched.contains(block)) {
            BlockPos pos = event.position.toImmutable();
            if (this.notified.add(pos)) {
               this.pending.add(pos);
            }
         }
      }
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.world != null && this.client.player != null) {
         if (this.showing) {
            if (System.currentTimeMillis() - this.shownAt <= 10000L) {
               return;
            }

            this.showing = false;
         }

         BlockPos pos;
         while ((pos = this.pending.poll()) != null) {
            Block block = this.client.world.getBlockState(pos).getBlock();
            if (this.blocks.getValues().contains(block) && this.countsByBlock.getOrDefault(block, 0) < 3) {
               this.countsByBlock.merge(block, 1, Integer::sum);
               this.showToast(pos, block);
               return;
            }
         }
      }
   }

   private void showToast(BlockPos pos, Block block) {
      this.title = block == Blocks.SPAWNER ? this.spawnerName(pos) : block.getName().getString();
      this.subtitle = "at " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
      this.itemStack = new ItemStack(block.asItem());
      this.showing = true;
      this.shownAt = System.currentTimeMillis();
      this.client.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0F, 1.0F);
   }

   @Subscribe
   public void onHudRender(HudRenderEvent event) {
      if (this.showing) {
         long elapsed = System.currentTimeMillis() - this.shownAt;
         if (elapsed > 10000L) {
            this.showing = false;
         } else {
            float fade = elapsed < 250L ? (float)elapsed / 250.0F : (elapsed > 9750L ? 1.0F - (float)(elapsed - 9750L) / 250.0F : 1.0F);
            if (!(fade <= 0.0F)) {
               DrawContext context = event.context;
               int screenWidth = this.client.getWindow().getScaledWidth();
               if (this.layoutTitle != this.title || this.layoutSubtitle != this.subtitle || this.layoutScreenWidth != screenWidth) {
                  this.layoutTitle = this.title;
                  this.layoutSubtitle = this.subtitle;
                  this.layoutScreenWidth = screenWidth;
                  this.textWidth = Math.max(this.client.textRenderer.getWidth(this.title), this.client.textRenderer.getWidth(this.subtitle));
                  this.panelWidth = Math.min(screenWidth - 4, Math.max(170, this.textWidth + 52));
                  this.trimmedTitle = this.client.textRenderer.trimToWidth(this.title, this.panelWidth - 45);
                  this.trimmedSubtitle = this.client.textRenderer.trimToWidth(this.subtitle, this.panelWidth - 45);
               }

               int width = this.panelWidth;
               int height = 48;
               int screenHeight = this.client.getWindow().getScaledHeight();
               int x;
               if (this.position.isSet()) {
                  x = this.position.resolveX(width, screenWidth);
               } else {
                  x = (screenWidth - width) / 2;
               }

               int y;
               if (this.position.isSet()) {
                  y = this.position.resolveY(height, screenHeight);
               } else {
                  y = 8;
               }

               int left = Math.max(0, Math.min(x, screenWidth - width));
               int top = Math.max(0, Math.min(y, screenHeight - height));
               HudEditorRegistry.register("Block Notifier", left, top, width, height);
               int textAlpha = (int)(fade * 255.0F);
               boolean savedFlag = Renderer3D.worldProjectionActive;
               Renderer3D.useFramebufferProjection();
               double scale = this.client.getWindow().getScaleFactor();
               Color accent = this.accentColor.getColor();
               PanelRenderer.drawGlass(left * scale, top * scale, (left + width) * scale, (top + height) * scale, 16.0 * scale, HUD.panelColor(), fade);
               Renderer2D.fillRoundedRect(
                  this.backgroundColor.set(accent).setA((int)(24.0F * fade)),
                  (left + 6) * scale,
                  (top + 8) * scale,
                  (left + 32) * scale,
                  (top + 34) * scale,
                  9.0 * scale
               );
               Renderer3D.useScaledProjection();
               Renderer3D.worldProjectionActive = false;
               int iconX = left + 11;
               int iconY = top + (height - 16) / 2 - 4;
               context.drawItem(this.itemStack, iconX, iconY);
               int textX = iconX + 22;
               int titleColor = this.titleColor.set(240, 240, 245, textAlpha).getPacked();
               context.drawText(this.client.textRenderer, this.trimmedTitle, textX, top + 10, titleColor, false);
               int subtitleColor = this.subtitleColor.set(160, 160, 170, (int)(220.0F * fade)).getPacked();
               context.drawText(this.client.textRenderer, this.trimmedSubtitle, textX, top + 22, subtitleColor, false);
               Renderer3D.useFramebufferProjection();
               int barInset = 12;
               int barHeight = 2;
               int barY = top + height - barInset - barHeight;
               int barStart = left + barInset;
               int barEnd = left + width - barInset;
               Renderer2D.fillRoundedRect(
                  this.barBackgroundColor.set(255, 255, 255, (int)(40.0F * fade)),
                  barStart * scale,
                  barY * scale,
                  barEnd * scale,
                  (barY + barHeight) * scale,
                  scale
               );
               float remaining = Math.max(0.0F, 1.0F - (float)elapsed / 10000.0F);
               int filled = (int)((barEnd - barStart) * remaining);
               if (filled > 0) {
                  Renderer2D.fillRoundedRect(
                     this.barColor.set(accent).setA(textAlpha), barStart * scale, barY * scale, (barStart + filled) * scale, (barY + barHeight) * scale, scale
                  );
               }

               Renderer3D.useScaledProjection();
               Renderer3D.worldProjectionActive = savedFlag;
            }
         }
      }
   }

   private String spawnerName(BlockPos pos) {
      try {
         BlockEntity blockEntity = this.client.world.getBlockEntity(pos);
         if (blockEntity instanceof MobSpawnerBlockEntity) {
            MobSpawnerLogic logic = ((MobSpawnerBlockEntity)blockEntity).getLogic();
            Optional<String> entityId = ((MobSpawnerLogicAccessor)logic).getSpawnEntry().getNbt().getString("id");
            if (entityId.isPresent()) {
               String entityName = BlockNames.displayName(entityId.get());
               if (!entityName.isEmpty()) {
                  return entityName + " Spawner";
               }
            }
         }
      } catch (Exception var6) {
      }

      return "Spawner";
   }

   private void scheduleScan(WorldChunk chunk) {
      if (this.scanner != null && !this.scanner.isShutdown()) {
         this.scanner.submit(() -> this.scanChunk(chunk));
      }
   }

   private void scanChunk(WorldChunk chunk) {
      Set<Block> watched = this.blocks.getValues();
      if (!watched.isEmpty() && this.isEnabled()) {
         ChunkSection[] sections = chunk.getSectionArray();
         int bottomSection = chunk.getBottomSectionCoord();
         int startX = chunk.getPos().getStartX();
         int startZ = chunk.getPos().getStartZ();

         for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
            ChunkSection section = sections[sectionIndex];
            if (section != null && !section.isEmpty()) {
               int baseY = bottomSection + sectionIndex << 4;

               for (int x = 0; x < 16; x++) {
                  for (int y = 0; y < 16; y++) {
                     for (int z = 0; z < 16; z++) {
                        BlockState state = section.getBlockState(x, y, z);
                        if (watched.contains(state.getBlock())) {
                           BlockPos pos = new BlockPos(startX + x, baseY + y, startZ + z);
                           if (this.notified.add(pos)) {
                              this.pending.add(pos);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void onBlocksChanged() {
      if (this.isEnabled()) {
         this.onEnable();
      }
   }
}
