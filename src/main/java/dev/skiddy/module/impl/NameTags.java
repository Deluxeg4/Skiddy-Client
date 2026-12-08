package dev.skiddy.module.impl;

import dev.skiddy.SkiddyClient;
import dev.skiddy.event.HudRenderEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.PanelRenderer;
import dev.skiddy.mixin.MobSpawnerLogicAccessor;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.support.NameTag;
import dev.skiddy.render.Renderer3D;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.render.text.TextRenderer;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.ColorPaletteSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.world.BlockNames;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.block.spawner.MobSpawnerEntry;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.WorldChunk;
import org.joml.Matrix3x2fStack;
import org.joml.Vector3f;

public class NameTags extends Module {
   private static final ItemStack itemStack = new ItemStack(Items.SPAWNER);
   private BooleanSetting players;
   private BooleanSetting items;
   private BooleanSetting spawners;
   private NumberSetting scale;
   private BooleanSetting distanceScaling;
   private NumberSetting minScale;
   private BooleanSetting ignoreSelf;
   private BooleanSetting ignoreFriends;
   private NumberSetting maxRange;
   private BooleanSetting health;
   private BooleanSetting ping;
   private BooleanSetting showDistance;
   private BooleanSetting showArmor;
   private ColorPaletteSetting nameColor;
   private ColorPaletteSetting friendColor;
   private ColorPaletteSetting spawnerColor;
   private ColorPaletteSetting backgroundColor;
   private final List<NameTag> targets = new ArrayList<>();
   private int targetCount;
   private final List<NameTag> visible = new ArrayList<>();
   private final Color textColor = new Color();
   private final Color armorBackground = new Color();
   private final Vector3f projected = new Vector3f();
   private FriendsModule friendsModule;
   private NameProtect nameProtect;

   @Override
   public void init() {
      this.setModuleInfo(74, -1, ModuleCategory.RENDER);
      this.players = new BooleanSetting(243, true);
      this.items = new BooleanSetting(151, false);
      this.spawners = new BooleanSetting(210, false);
      this.scale = new NumberSetting(101, 0.25, 3.0, 1.0, 0.05);
      this.distanceScaling = new BooleanSetting(57, false);
      this.minScale = new NumberSetting(189, 0.25, 1.0, 0.6, 0.05);
      this.ignoreSelf = new BooleanSetting(216, true);
      this.ignoreFriends = new BooleanSetting(35, false);
      this.maxRange = new NumberSetting(75, 10.0, 500.0, 200.0, 10.0);
      this.health = new BooleanSetting(20, true);
      this.ping = new BooleanSetting(61, true);
      this.showDistance = new BooleanSetting(71, false);
      this.showArmor = new BooleanSetting(228, true);
      this.nameColor = new ColorPaletteSetting(100, 232, 232, 232);
      this.friendColor = new ColorPaletteSetting(118, 0, 200, 255);
      this.spawnerColor = new ColorPaletteSetting(41, 184, 127, 219);
      this.backgroundColor = new ColorPaletteSetting(143, 8, 12, 10, 235);
      this.minScale.setVisibility(this.distanceScaling::isValue);
      Setting[] settings = new Setting[]{
         this.players,
         this.items,
         this.spawners,
         this.scale,
         this.distanceScaling,
         this.minScale,
         this.ignoreSelf,
         this.ignoreFriends,
         this.maxRange,
         this.health,
         this.ping,
         this.showDistance,
         this.showArmor,
         this.nameColor,
         this.friendColor,
         this.spawnerColor,
         this.backgroundColor
      };
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      this.nameProtect = (NameProtect)SkiddyClient.skiddyClient.moduleManager.getModule(NameProtect.class);
      this.friendsModule = (FriendsModule)SkiddyClient.skiddyClient.moduleManager.getModule(FriendsModule.class);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.targetCount = 0;
      this.visible.clear();
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.world != null && this.client.player != null) {
         this.targetCount = 0;
         Vec3d cameraPos = this.client.gameRenderer.getCamera().getCameraPos();
         double rangeSq = this.maxRange.getValue() * this.maxRange.getValue();
         if (this.players.isValue() || this.items.isValue()) {
            for (Entity entity : this.client.world.getEntities()) {
               if (!(entity.squaredDistanceTo(cameraPos) > rangeSq)) {
                  if (entity instanceof PlayerEntity player) {
                     if (this.players.isValue()
                        && (!this.ignoreSelf.isValue() || !player.getUuid().equals(this.client.player.getUuid()))
                        && (!this.ignoreFriends.isValue() || this.friendsModule == null || !this.friendsModule.isFriend(player))) {
                        this.fillPlayer(this.nextTarget(), player);
                     }
                  } else if (entity instanceof ItemEntity item && this.items.isValue() && !this.fillItem(this.nextTarget(), item)) {
                     this.targetCount--;
                  }
               }
            }
         }

         if (this.spawners.isValue()) {
            this.collectSpawners(cameraPos, rangeSq);
         }

         for (int i = 0; i < this.targetCount; i++) {
            this.targets.get(i).distanceSq = this.targets.get(i).squaredDistanceTo(cameraPos);
         }

         for (int i = 1; i < this.targetCount; i++) {
            NameTag current = this.targets.get(i);

            int j;
            for (j = i - 1; j >= 0 && this.targets.get(j).distanceSq < current.distanceSq; j--) {
               this.targets.set(j + 1, this.targets.get(j));
            }

            this.targets.set(j + 1, current);
         }
      }
   }

   private void collectSpawners(Vec3d cameraPos, double rangeSq) {
      int chunkRadius = (int)Math.ceil(this.maxRange.getValue() / 16.0);
      int centerChunkX = MathHelper.floor(cameraPos.x) >> 4;
      int centerChunkZ = MathHelper.floor(cameraPos.z) >> 4;

      for (int chunkX = centerChunkX - chunkRadius; chunkX <= centerChunkX + chunkRadius; chunkX++) {
         for (int chunkZ = centerChunkZ - chunkRadius; chunkZ <= centerChunkZ + chunkRadius; chunkZ++) {
            if (this.client.world.isChunkLoaded(chunkX, chunkZ)) {
               WorldChunk chunk = this.client.world.getChunk(chunkX, chunkZ);
               if (chunk != null) {
                  Map<BlockPos, BlockEntity> blockEntities = chunk.getBlockEntities();
                  if (!blockEntities.isEmpty()) {
                     for (BlockEntity blockEntity : blockEntities.values()) {
                        if (blockEntity instanceof MobSpawnerBlockEntity spawner) {
                           BlockPos pos = spawner.getPos();
                           if (!(pos.getSquaredDistance(cameraPos) > rangeSq)) {
                              this.fillSpawner(this.nextTarget(), spawner, pos);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private NameTag nextTarget() {
      if (this.targetCount == this.targets.size()) {
         this.targets.add(new NameTag());
      }

      int index = this.targetCount++;
      NameTag target = this.targets.get(index);
      target.entity = null;
      target.blockPos = null;
      target.equipment = null;
      target.healthText = "";
      target.pingText = "";
      target.distanceText = "";
      target.countText = "";
      target.showHealthBar = false;
      return target;
   }

   @Subscribe
   public void onHudRender(HudRenderEvent event) {
      if (this.client.world != null && this.client.player != null && this.targetCount != 0) {
         DrawContext context = event.context;
         float tickProgress = this.client.gameRenderer.getCamera().getLastTickProgress();
         Vec3d cameraPos = this.client.gameRenderer.getCamera().getCameraPos();
         double scaleFactor = this.client.getWindow().getScaleFactor();
         float screenWidth = (float)(this.client.getWindow().getFramebufferWidth() / scaleFactor);
         float screenHeight = (float)(this.client.getWindow().getFramebufferHeight() / scaleFactor);
         this.visible.clear();

         for (int i = 0; i < this.targetCount; i++) {
            NameTag target = this.targets.get(i);
            Entity entity = target.entity;
            if (entity == null) {
               BlockPos pos = target.blockPos;
               if (pos != null && this.place(target, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, cameraPos, scaleFactor, screenWidth, screenHeight)) {
                  this.visible.add(target);
               }
            } else if (!entity.isRemoved()) {
               double x = MathHelper.lerp(tickProgress, entity.lastRenderX, entity.getX());
               double lerpY = MathHelper.lerp(tickProgress, entity.lastRenderY, entity.getY());
               double z = MathHelper.lerp(tickProgress, entity.lastRenderZ, entity.getZ());
               double y = lerpY + entity.getHeight() + (entity instanceof ItemEntity ? 0.25 : 0.5);
               if (this.place(target, x, y, z, cameraPos, scaleFactor, screenWidth, screenHeight)) {
                  this.visible.add(target);
               }
            }
         }

         if (!this.visible.isEmpty()) {
            GuiRenderer renderer = GuiRenderer.INSTANCE;
            renderer.begin(context);

            try {
               for (int i = 0; i < this.visible.size(); i++) {
                  this.renderTag(renderer, this.visible.get(i), scaleFactor);
               }
            } finally {
               renderer.end();
            }

            this.renderIcons(context);
            this.renderItems(context);
         }
      }
   }

   private void renderTag(GuiRenderer renderer, NameTag target, double scale) {
      Color background = this.backgroundColor.getColor();
      double left = screenX(target, target.panelX, scale);
      double top = screenY(target, target.panelY, scale);
      double right = screenX(target, target.panelX + target.panelWidth, scale);
      double bottom = screenY(target, target.panelY + target.panelHeight, scale);
      PanelRenderer.drawGlass(left, top, right, bottom, 10.0 * target.scale * scale, background);
      if (target.equipment != null) {
         int red = background.r;
         int alpha = Math.min(220, background.a);
         this.armorBackground.set(red, background.g, background.b, alpha);
         double armorLeft = screenX(target, target.armorX, scale);
         double armorTop = screenY(target, target.armorY, scale);
         double armorRight = screenX(target, target.armorX + target.armorWidth, scale);
         double armorBottom = screenY(target, target.armorY + target.armorHeight, scale);
         PanelRenderer.drawGlass(armorLeft, armorTop, armorRight, armorBottom, 8.0 * target.scale * scale, this.armorBackground);

         for (int i = 0; i < target.equipment.size(); i++) {
            double slotX = screenX(target, target.armorX + 3 + i * 18, scale);
            double slotY = screenY(target, target.armorY + 3, scale);
            renderer.fillRoundedRect(
               536870911, slotX, slotY, slotX + 16.0F * target.scale * scale, slotY + 16.0F * target.scale * scale, 4.0F * target.scale * scale
            );
         }
      }

      this.drawText(renderer, target.name, target, target.nameX, target.textY, target.nameColor, scale);
      this.renderPill(renderer, target, target.healthText, target.healthX, target.healthWidth, target.healthColor, scale);
      this.renderPill(renderer, target, target.pingText, target.pingX, target.pingWidth, target.pingColor, scale);
      this.renderPill(renderer, target, target.distanceText, target.distanceX, target.distanceWidth, -4735548, scale);
      this.renderPill(renderer, target, target.countText, target.countX, target.countWidth, target.countColor, scale);
      if (target.showHealthBar) {
         double barX = screenX(target, target.barX, scale);
         double barY = screenY(target, target.barY, scale);
         double barWidth = target.barWidth * target.scale * scale;
         double barHeight = 3.0F * target.scale * scale;
         renderer.fillRoundedRect(1040187391, barX, barY, barX + barWidth, barY + barHeight, barHeight / 2.0);
         float healthFraction = MathHelper.clamp(target.healthFraction, 0.0F, 1.0F);
         if (healthFraction > 0.0F) {
            double filled = Math.max(Math.min(barHeight, barWidth), barWidth * healthFraction);
            int color = healthFraction <= 0.33F ? -38037 : (healthFraction <= 0.66F ? -14249 : -10103669);
            renderer.fillRoundedRect(color, barX, barY, Math.min(barX + barWidth, barX + filled), barY + barHeight, Math.min(barHeight / 2.0, filled / 2.0));
         }
      }
   }

   private void renderPill(GuiRenderer renderer, NameTag target, String text, int x, int width, int color, double scale) {
      if (!text.isEmpty()) {
         double left = screenX(target, x, scale);
         double top = screenY(target, target.pillY, scale);
         double height = target.pillHeight * target.scale * scale;
         renderer.fillRoundedRect(withAlpha(color, 42), left, top, left + width * target.scale * scale, top + height, height / 2.0);
         this.drawText(renderer, text, target, x + 4, target.textY, color, scale);
      }
   }

   private void drawText(GuiRenderer renderer, String text, NameTag target, double x, double y, int color, double scale) {
      double screenX = screenX(target, x, scale);
      double screenY = screenY(target, y, scale);
      Color textColor = this.textColor.setPacked(color);
      renderer.drawText(text, screenX, screenY, textColor, false, target.scale * scale / 2.0);
   }

   private void renderItems(DrawContext context) {
      Matrix3x2fStack matrices = context.getMatrices();

      for (int i = 0; i < this.visible.size(); i++) {
         NameTag target = this.visible.get(i);
         if (target.equipment != null) {
            matrices.pushMatrix();

            try {
               matrices.translate(target.screenX + (target.armorX + 3) * target.scale, target.screenY + (target.armorY + 3) * target.scale);
               matrices.scale(target.scale, target.scale);

               for (int j = 0; j < target.equipment.size(); j++) {
                  int itemX = j * 18;
                  ItemStack stack = target.equipment.get(j);
                  context.drawItem(stack, itemX, 0);
                  context.drawStackOverlay(this.client.textRenderer, stack, itemX, 0);
               }
            } finally {
               matrices.popMatrix();
            }
         }
      }
   }

   private void renderIcons(DrawContext context) {
      Matrix3x2fStack matrices = context.getMatrices();

      for (int i = 0; i < this.visible.size(); i++) {
         NameTag target = this.visible.get(i);
         matrices.pushMatrix();

         try {
            matrices.translate(target.screenX + target.iconX * target.scale, target.screenY + target.iconY * target.scale);
            matrices.scale(target.scale, target.scale);
            Entity entity = target.entity;
            if (entity instanceof PlayerEntity) {
               this.drawFace(context, (PlayerEntity)entity);
            } else {
               Entity entityAgain = target.entity;
               if (entityAgain instanceof ItemEntity) {
                  context.drawItem(((ItemEntity)entityAgain).getStack(), 0, 0);
               } else {
                  context.drawItem(itemStack, 0, 0);
               }
            }
         } finally {
            matrices.popMatrix();
         }
      }
   }

   private void drawFace(DrawContext context, PlayerEntity player) {
      PlayerListEntry entry = this.client.getNetworkHandler() == null ? null : this.client.getNetworkHandler().getPlayerListEntry(player.getUuid());
      Identifier skin = entry == null ? DefaultSkinHelper.getSkinTextures(player.getUuid()).body().texturePath() : entry.getSkinTextures().body().texturePath();
      context.drawTexture(RenderPipelines.GUI_TEXTURED, skin, 0, 0, 8.0F, 8.0F, 16, 16, 8, 8, 64, 64);
      context.drawTexture(RenderPipelines.GUI_TEXTURED, skin, 0, 0, 40.0F, 8.0F, 16, 16, 8, 8, 64, 64);
   }

   private boolean place(NameTag target, double x, double y, double z, Vec3d cameraPos, double scaleFactor, float screenWidth, float screenHeight) {
      Vector3f projected = this.projected;
      if (!Renderer3D.project(x, y, z, projected)) {
         return false;
      } else {
         double dx = x - cameraPos.x;
         double dy = y - cameraPos.y;
         double dz = z - cameraPos.z;
         target.scale = this.scaleFor(dx * dx + dy * dy + dz * dz);
         float width = target.width * target.scale;
         float height = target.height * target.scale;
         float left = this.projected.x - width / 2.0F;
         float top = this.projected.y - height;
         float margin = 20.0F * target.scale;
         if (!(left + width < -margin) && !(left > screenWidth + margin) && !(top + height < -margin) && !(top > screenHeight + margin)) {
            target.screenX = (float)(Math.round(left * scaleFactor) / scaleFactor);
            target.screenY = (float)(Math.round(top * scaleFactor) / scaleFactor);
            return true;
         } else {
            return false;
         }
      }
   }

   private float scaleFor(double distanceSq) {
      float baseScale = (float)this.scale.getValue();
      if (!this.distanceScaling.isValue()) {
         return baseScale;
      }

      double distance = Math.sqrt(distanceSq);
      double progress = MathHelper.clamp(distance / Math.max(1.0, this.maxRange.getValue()), 0.0, 1.0);
      double factor = MathHelper.lerp(progress, 1.0, this.minScale.getValue());
      double rounded = Math.round(factor * 16.0) / 16.0;
      return (float)(baseScale * rounded);
   }

   private void fillPlayer(NameTag target, PlayerEntity player) {
      target.entity = player;
      if (this.nameProtect != null && this.nameProtect.isEnabled() && player == this.client.player) {
         target.name = this.nameProtect.getFakeName();
      } else {
         target.name = player.getGameProfile().name();
      }

      target.nameColor = this.friendsModule != null && this.friendsModule.isFriend(player) ? this.friendColor.getPacked() : this.nameColor.getPacked();
      float absorption = player.getAbsorptionAmount();
      float health = player.getHealth() + absorption;
      float maxHealth = player.getMaxHealth() + absorption;
      target.healthFraction = maxHealth > 0.0F ? health / maxHealth : 0.0F;
      target.showHealthBar = this.health.isValue();
      if (this.health.isValue()) {
         int roundedHealth = Math.round(health);
         if (roundedHealth != target.cachedHealth) {
            target.cachedHealth = roundedHealth;
            target.cachedHealthText = String.valueOf(roundedHealth);
         }

         target.healthText = target.cachedHealthText;
         target.healthColor = target.healthFraction <= 0.33F ? -38037 : (target.healthFraction <= 0.66F ? -14249 : -10103669);
      }

      if (this.ping.isValue()) {
         PlayerListEntry entry = this.client.getNetworkHandler() == null ? null : this.client.getNetworkHandler().getPlayerListEntry(player.getUuid());
         int latency = entry == null ? 0 : entry.getLatency();
         if (latency != target.cachedLatency) {
            target.cachedLatency = latency;
            target.cachedPingText = latency + "ms";
         }

         target.pingText = target.cachedPingText;
         target.pingColor = latency < 100 ? -10103669 : (latency < 200 ? -14249 : -38037);
      }

      if (this.showDistance.isValue()) {
         long distanceTenths = Math.round(player.distanceTo(this.client.player) * 10.0);
         if (distanceTenths != target.cachedDistance) {
            target.cachedDistance = distanceTenths;
            target.cachedDistanceText = distanceTenths / 10.0 + "m";
         }

         target.distanceText = target.cachedDistanceText;
      }

      if (this.showArmor.isValue()) {
         List<ItemStack> equipment = target.equipmentBuffer;
         equipment.clear();
         addIfPresent(equipment, player.getOffHandStack());
         addIfPresent(equipment, player.getEquippedStack(EquipmentSlot.FEET));
         addIfPresent(equipment, player.getEquippedStack(EquipmentSlot.LEGS));
         addIfPresent(equipment, player.getEquippedStack(EquipmentSlot.CHEST));
         addIfPresent(equipment, player.getEquippedStack(EquipmentSlot.HEAD));
         addIfPresent(equipment, player.getMainHandStack());
         if (!equipment.isEmpty()) {
            target.equipment = equipment;
         }
      }

      this.layout(target);
   }

   private boolean fillItem(NameTag target, ItemEntity item) {
      ItemStack stack = item.getStack();
      if (stack.isEmpty()) {
         return false;
      }

      target.entity = item;
      if (target.itemStack != stack) {
         target.itemStack = stack;
         target.name = stack.getName().getString();
      }

      target.nameColor = this.nameColor.getPacked();
      if (stack.getCount() > 1) {
         int count = stack.getCount();
         if (count != target.cachedCount) {
            target.cachedCount = count;
            target.cachedCountText = "x" + count;
         }

         target.countText = target.cachedCountText;
         target.countColor = -1525469;
      }

      this.layout(target);
      return true;
   }

   private void fillSpawner(NameTag target, MobSpawnerBlockEntity mobSpawnerBlockEntity, BlockPos blockPos) {
      MobSpawnerEntry spawnEntry = ((MobSpawnerLogicAccessor)mobSpawnerBlockEntity.getLogic()).getSpawnEntry();
      if (spawnEntry != target.mobSpawnerEntry) {
         target.mobSpawnerEntry = spawnEntry;
         Optional<String> entityId = spawnEntry.getNbt().getString("id");
         target.spawnerName = "Spawner: " + entityId.<String>map(id -> BlockNames.displayName(id)).orElse("Empty");
      }

      target.name = target.spawnerName;
      target.nameColor = this.spawnerColor.getPacked();
      target.blockPos = blockPos;
      this.layout(target);
   }

   private void layout(NameTag target) {
      target.textHeight = Math.max(8, (int)Math.ceil(TextRenderer.get().getHeight(false, 0.5)));
      target.pillHeight = target.textHeight + 4;
      target.rowHeight = Math.max(Math.max(target.textHeight + 10, target.pillHeight + 8), 22);
      long fontVersion = FontManager.getGeneration();
      boolean fontChanged = fontVersion != target.fontGeneration;
      target.fontGeneration = fontVersion;
      if (fontChanged || target.measuredHealth != target.healthText) {
         target.measuredHealth = target.healthText;
         target.healthWidth = this.pillWidth(target.healthText);
      }

      if (fontChanged || target.measuredPing != target.pingText) {
         target.measuredPing = target.pingText;
         target.pingWidth = this.pillWidth(target.pingText);
      }

      if (fontChanged || target.measuredDistance != target.distanceText) {
         target.measuredDistance = target.distanceText;
         target.distanceWidth = this.pillWidth(target.distanceText);
      }

      if (fontChanged || target.measuredCount != target.countText) {
         target.measuredCount = target.countText;
         target.countWidth = this.pillWidth(target.countText);
      }

      if (fontChanged || target.measuredName != target.name) {
         target.measuredName = target.name;
         target.nameWidth = this.textWidth(target.name);
      }

      int infoWidth = infoWidth(target.healthWidth, target.pingWidth, target.distanceWidth, target.countWidth);
      int nameWidth = target.nameWidth;
      target.panelWidth = 28 + nameWidth + (infoWidth > 0 ? 6 + infoWidth : 0) + 7;
      target.panelHeight = target.rowHeight + (target.showHealthBar ? 9 : 0);
      if (target.equipment != null) {
         int itemCount = target.equipment.size();
         target.armorWidth = 6 + itemCount * 16 + (itemCount - 1) * 2;
         target.armorHeight = 22;
         target.width = Math.max(target.panelWidth, target.armorWidth);
         target.armorX = (target.width - target.armorWidth) / 2;
         target.armorY = 0;
         target.panelX = (target.width - target.panelWidth) / 2;
         target.panelY = target.armorHeight + 3;
         target.height = target.panelY + target.panelHeight;
      } else {
         target.width = target.panelWidth;
         target.height = target.panelHeight;
         target.panelX = 0;
         target.panelY = 0;
      }

      target.iconX = target.panelX + 7;
      target.iconY = target.panelY + (target.rowHeight - 16) / 2;
      target.nameX = target.iconX + 16 + 5;
      target.textY = target.panelY + (target.rowHeight - target.textHeight) / 2;
      target.pillY = target.panelY + (target.rowHeight - target.pillHeight) / 2;
      int x = target.nameX + nameWidth;
      if (infoWidth > 0) {
         x += 6;
      }

      if (target.healthWidth > 0) {
         target.healthX = x;
         x += target.healthWidth + 3;
      }

      if (target.pingWidth > 0) {
         target.pingX = x;
         x += target.pingWidth + 3;
      }

      if (target.distanceWidth > 0) {
         target.distanceX = x;
         x += target.distanceWidth + 3;
      }

      if (target.countWidth > 0) {
         target.countX = x;
      }

      target.barX = target.panelX + 7;
      target.barY = target.panelY + target.rowHeight + 2;
      target.barWidth = target.panelWidth - 14;
   }

   private int pillWidth(String text) {
      return text.isEmpty() ? 0 : this.textWidth(text) + 8;
   }

   private static int infoWidth(int first, int second, int third, int fourth) {
      int total = 0;
      if (first > 0) {
         total += first;
      }

      if (second > 0) {
         total += (total > 0 ? 3 : 0) + second;
      }

      if (third > 0) {
         total += (total > 0 ? 3 : 0) + third;
      }

      if (fourth > 0) {
         total += (total > 0 ? 3 : 0) + fourth;
      }

      return total;
   }

   private int textWidth(String text) {
      return (int)Math.ceil(TextRenderer.get().getWidth(text, false, 0.5));
   }

   private static double screenX(NameTag target, double x, double scale) {
      return (target.screenX + x * target.scale) * scale;
   }

   private static double screenY(NameTag target, double y, double scale) {
      return (target.screenY + y * target.scale) * scale;
   }

   private static int withAlpha(int color, int alpha) {
      return color & 16777215 | MathHelper.clamp(alpha, 0, 255) << 24;
   }

   private static void addIfPresent(List<ItemStack> stacks, ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         stacks.add(stack);
      }
   }
}
