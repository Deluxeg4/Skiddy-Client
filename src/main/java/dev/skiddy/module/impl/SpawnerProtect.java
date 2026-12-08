package dev.skiddy.module.impl;

import dev.skiddy.SkiddyClient;
import dev.skiddy.discord.DiscordWebhook;
import dev.skiddy.discord.WebhookEmbed;
import dev.skiddy.event.PacketReceiveEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.SpawnerProtectState;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.setting.StringSetting;
import dev.skiddy.util.EnchantmentUtils;
import dev.skiddy.util.InventoryUtils;
import dev.skiddy.util.KeyUtils;
import dev.skiddy.util.Vec2d;
import dev.skiddy.util.WorldUtils;
import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.common.DisconnectS2CPacket;
import net.minecraft.network.packet.s2c.play.WorldEventS2CPacket;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;

public class SpawnerProtect extends Module {
   private NumberSetting criticalDistance;
   private NumberSetting emergencyDistance;
   private NumberSetting confirmationDelay;
   private NumberSetting worldLoadDelay;
   private BooleanSetting ignoreFriends;
   private BooleanSetting clearInventory;
   private BooleanSetting storeInEchest;
   private BooleanSetting blockBreakDetection;
   private NumberSetting breakThreshold;
   private StringSetting webhook;
   private int cooldown;
   private int breaks;
   private int confirmTicks;
   private int minedCount;
   private SpawnerProtectState state = SpawnerProtectState.IDLE;
   private boolean triggered;
   private String triggeredBy;
   private BlockPos spawnerPos;
   private BlockPos echestPos;
   private int sinceStore;
   private boolean inventoryCleared;
   private int worldLoadTicks;
   private boolean reported;
   private boolean emergency;
   private boolean critical;
   private int sneakTicks;
   private double lastX;
   private double lastY;
   private double lastZ;
   private boolean hasLastPos;
   private boolean waitingForWorld;
   private int loadDelayTicks;
   private boolean hasEchest;
   private boolean lookedForEchest;
   private FriendsModule friendsModule;

   @Override
   public void init() {
      this.setModuleInfo(204, -1, ModuleCategory.DONUT);
      this.criticalDistance = new NumberSetting(140, 4.0, 20.0, 8.0, 1.0);
      this.emergencyDistance = new NumberSetting(81, 2.0, 10.0, 4.0, 1.0);
      this.confirmationDelay = new NumberSetting(10, 20.0, 100.0, 30.0, 1.0);
      this.worldLoadDelay = new NumberSetting(210, 20.0, 200.0, 60.0, 10.0);
      this.ignoreFriends = new BooleanSetting(65, true);
      this.clearInventory = new BooleanSetting(222, false);
      this.storeInEchest = new BooleanSetting(191, true);
      this.blockBreakDetection = new BooleanSetting(46, false);
      this.breakThreshold = new NumberSetting(102, 1.0, 20.0, 5.0, 1.0);
      StringSetting webhookSetting = new StringSetting(206, "");
      this.webhook = webhookSetting.withoutSharing();
      this.breakThreshold.setVisibility(this.blockBreakDetection::isValue);
      Setting[] settings = new Setting[]{
         this.ignoreFriends,
         this.criticalDistance,
         this.emergencyDistance,
         this.confirmationDelay,
         this.worldLoadDelay,
         this.clearInventory,
         this.storeInEchest,
         this.blockBreakDetection,
         this.breakThreshold,
         this.webhook
      };
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      this.friendsModule = (FriendsModule)SkiddyClient.skiddyClient.moduleManager.getModule(FriendsModule.class);
      super.onEnable();
      if (this.client.player != null && this.client.world != null) {
         this.resetState();
         if (!this.selectSilkTouch()) {
            this.client.player.sendMessage(Text.of("§c[SpawnerProtect] You need a Silk Touch pickaxe in your hotbar!"), true);
            this.disableWithMessage("Put a Silk Touch pickaxe in your hotbar.");
         }
      } else {
         this.disableWithMessage("Join a world before enabling.");
      }
   }

   @Override
   public void onDisable() {
      super.onDisable();
      if (this.client.player != null) {
         KeyUtils.setSneaking(false);
         WorldUtils.updateBreaking(false, true);
      }
   }

   @Subscribe
   public void onPacketReceive(PacketReceiveEvent event) {
      if (this.blockBreakDetection.isValue()) {
         if (this.client.player != null && this.client.world != null) {
            if (event.packet instanceof WorldEventS2CPacket worldEvent) {
               if (worldEvent.getEventId() != 2001) {
                  return;
               }

               if (this.triggered) {
                  return;
               }

               BlockPos pos = worldEvent.getPos();
               int x = pos.getX();
               int y = pos.getY();
               int z = pos.getZ();
               this.client.player.sendMessage(Text.literal("§e[SpawnerProtect] Block broken at " + x + ", " + y + ", " + z), false);
               this.breaks++;
               if (this.breaks >= this.breakThreshold.getInt()) {
                  this.client
                     .player
                     .sendMessage(Text.literal("§c[SpawnerProtect] Block break threshold reached (" + this.breaks + ")! Securing spawners..."), false);
                  this.triggerByBlockBreak();
               }
            }
         }
      }
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.player != null && this.client.world != null) {
         double x = this.client.player.getX();
         double y = this.client.player.getY();
         double z = this.client.player.getZ();
         if (this.hasLastPos) {
            double movedSq = (x - this.lastX) * (x - this.lastX) + (y - this.lastY) * (y - this.lastY) + (z - this.lastZ) * (z - this.lastZ);
            if (movedSq > 2500.0) {
               this.client.player.sendMessage(Text.of("§e[SpawnerProtect] Teleport detected, waiting for world to load..."), false);
               this.waitingForWorld = true;
               this.loadDelayTicks = this.worldLoadDelay.getInt();
               KeyUtils.setSneaking(false);
               WorldUtils.updateBreaking(false, true);
               this.spawnerPos = null;
               this.echestPos = null;
               this.sinceStore = 0;
               if (!this.triggered) {
                  this.state = SpawnerProtectState.IDLE;
               }
            }
         }

         this.lastX = x;
         this.lastY = y;
         this.lastZ = z;
         this.hasLastPos = true;
         if (this.waitingForWorld) {
            this.loadDelayTicks--;
            boolean chunkLoaded = this.client.world.isChunkLoaded((int)x >> 4, (int)z >> 4);
            if (this.loadDelayTicks <= 0 && chunkLoaded) {
               this.client.player.sendMessage(Text.of("§a[SpawnerProtect] World loaded, resuming..."), false);
               this.waitingForWorld = false;
            } else if (this.loadDelayTicks <= -100) {
               this.client.player.sendMessage(Text.of("§e[SpawnerProtect] World load timeout, resuming anyway..."), false);
               this.waitingForWorld = false;
            }
         } else if (!this.isAtSpawn()) {
            if (this.cooldown > 0) {
               this.cooldown--;
            } else if (!this.triggered) {
               PlayerEntity intruder = this.nearestPlayer();
               if (intruder != null) {
                  this.trigger(intruder);
               }
            } else {
               double distance = this.nearestPlayerDistance();
               if (distance < 2.0) {
                  this.disconnect("§c[SpawnerProtect] Player " + this.triggeredBy + " got INSANELY close! Aborting!", true);
               } else {
                  if (distance < this.emergencyDistance.getInt() && !this.emergency && this.state == SpawnerProtectState.MINING_SPAWNERS) {
                     this.emergency = true;
                     this.critical = false;
                     if (this.hasEchest && this.hasFreeSlot() && this.storeInEchest.isValue()) {
                        this.client.player.sendMessage(Text.of("§c[SpawnerProtect] EMERGENCY! Mining and echesting 1 by 1!"), false);
                        this.state = SpawnerProtectState.EMERGENCY_STORE;
                        WorldUtils.updateBreaking(false, true);
                        this.spawnerPos = null;
                     } else {
                        this.client.player.sendMessage(Text.of("§c[SpawnerProtect] EMERGENCY! No echest, mining and logging out!"), false);
                     }
                  }

                  if (distance < this.criticalDistance.getInt() && !this.emergency && !this.critical && this.state == SpawnerProtectState.MINING_SPAWNERS) {
                     this.critical = true;
                     if (this.hasEchest && this.hasFreeSlot() && this.storeInEchest.isValue()) {
                        this.client.player.sendMessage(Text.of("§e[SpawnerProtect] Critical distance! Echesting and mining all..."), false);
                        this.state = SpawnerProtectState.EMERGENCY_STORE;
                        WorldUtils.updateBreaking(false, true);
                        this.spawnerPos = null;
                     } else {
                        this.client.player.sendMessage(Text.of("§e[SpawnerProtect] Critical distance! No echest, mining and logging out!"), false);
                     }
                  }

                  switch (this.state) {
                     case IDLE:
                        this.state = this.clearInventory.isValue() ? SpawnerProtectState.CLEARING_INVENTORY : SpawnerProtectState.MINING_SPAWNERS;
                        break;
                     case CLEARING_INVENTORY:
                        this.clearSellMenu();
                        break;
                     case MINING_SPAWNERS:
                        if (!this.confirmMined()) {
                           this.handleEchest();
                        }
                        break;
                     case OPENING_ECHEST:
                        this.closeContainer();
                        break;
                     case STORING_SPAWNERS:
                        this.storeSpawners();
                        break;
                     case EMERGENCY_STORE:
                        this.emergencyStore();
                        break;
                     case LOGGING_OUT:
                        this.disconnect("§e[SpawnerProtect] Spawners secured. Logging out...", true);
                  }
               }
            }
         }
      }
   }

   private boolean confirmMined() {
      if (this.emergency || this.critical) {
         this.confirmTicks = 0;
         this.minedCount = 0;
         return false;
      }

      if (this.minedCount > 0) {
         this.minedCount--;
         WorldUtils.updateBreaking(false, true);
         if (this.minedCount == 0) {
            this.client.player.sendMessage(Text.of("§a[SpawnerProtect] Pause over, resuming mining..."), false);
         }

         return true;
      } else {
         int ticks = this.confirmTicks + 1;
         this.confirmTicks = ticks;
         if (ticks >= 200) {
            this.confirmTicks = 0;
            this.minedCount = 40 + ThreadLocalRandom.current().nextInt(21);
            WorldUtils.updateBreaking(false, true);
            this.client.player.sendMessage(Text.of(String.format("§e[SpawnerProtect] Pausing mining for %.1fs...", this.minedCount / 20.0)), false);
            return true;
         } else {
            return false;
         }
      }
   }

   private void clearSellMenu() {
      ScreenHandler handler = this.client.player.currentScreenHandler;
      if (handler instanceof GenericContainerScreenHandler && ((GenericContainerScreenHandler)handler).getRows() == 4) {
         if (!this.inventoryCleared) {
            for (int slot = 45; slot <= 80; slot++) {
               ItemStack stack = this.client.player.currentScreenHandler.getStacks().get(slot);
               if (stack.getItem() != Items.AIR && stack.getItem() != Items.SPAWNER && !stack.isIn(ItemTags.PICKAXES)) {
                  this.client
                     .interactionManager
                     .clickSlot(this.client.player.currentScreenHandler.syncId, slot, 0, SlotActionType.QUICK_MOVE, this.client.player);
               }
            }

            this.inventoryCleared = true;
            this.cooldown = 5;
         } else {
            this.client.player.closeHandledScreen();
            this.state = SpawnerProtectState.MINING_SPAWNERS;
            this.cooldown = 5;
         }
      } else {
         this.client.getNetworkHandler().sendChatCommand("sell");
         this.cooldown = 10;
      }
   }

   private void handleEchest() {
      if (!this.lookedForEchest) {
         this.lookedForEchest = true;
         if (this.storeInEchest.isValue()) {
            this.echestPos = this.findNearest(6, Blocks.ENDER_CHEST);
            this.hasEchest = this.echestPos != null;
         }

         if (this.storeInEchest.isValue() && !this.hasEchest) {
            this.client.player.sendMessage(Text.of("§c[SpawnerProtect] No echest nearby, will mine and log out."), false);
         }
      }

      if (this.client.player.currentScreenHandler instanceof GenericContainerScreenHandler) {
         this.client.player.closeHandledScreen();
         this.cooldown = 5;
      } else {
         KeyUtils.setSneaking(true);
         if (!this.holdingSilkTouch()) {
            if (!this.hasSilkTouchInHotbar()) {
               this.disconnect("§c[SpawnerProtect] Lost silk touch pickaxe!", true);
            } else {
               this.cooldown = 5;
            }
         } else {
            if (this.spawnerPos == null) {
               int radius = (int)this.getDataValue(0L);
               this.spawnerPos = this.findNearest(radius, Blocks.SPAWNER);
               if (this.spawnerPos == null) {
                  KeyUtils.setSneaking(false);
                  WorldUtils.updateBreaking(false, true);
                  if (!this.reported) {
                     this.notifyFinished();
                     this.reported = true;
                  }

                  if (!this.critical && !this.emergency && this.hasEchest) {
                     if (this.storeInEchest.isValue() && this.hasFreeSlot()) {
                        this.state = SpawnerProtectState.OPENING_ECHEST;
                        return;
                     }

                     this.state = SpawnerProtectState.LOGGING_OUT;
                     return;
                  }

                  this.state = SpawnerProtectState.LOGGING_OUT;
                  return;
               }

               this.sinceStore = 0;
            }

            Block block = this.client.world.getBlockState(this.spawnerPos).getBlock();
            if (!block.equals(Blocks.SPAWNER)) {
               WorldUtils.updateBreaking(false, true);
               this.sinceStore++;
               if (this.sinceStore > this.confirmationDelay.getInt()) {
                  this.worldLoadTicks++;
                  this.sneakTicks++;
                  this.spawnerPos = null;
                  this.sinceStore = 0;
                  if (this.emergency) {
                     if (this.sneakTicks >= 1) {
                        if (this.hasFreeSlot()) {
                           this.sneakTicks = 0;
                           this.state = SpawnerProtectState.EMERGENCY_STORE;
                        }
                     }
                  }
               }
            } else {
               this.sinceStore = 0;
               Vec2d rotation = WorldUtils.rotationTo(this.client.player, this.spawnerPos.toCenterPos());
               this.client.player.setYaw((float)rotation.yaw());
               this.client.player.setPitch((float)rotation.pitch());
               WorldUtils.updateBreaking(true, true);
            }
         }
      }
   }

   private void closeContainer() {
      WorldUtils.updateBreaking(false, true);
      KeyUtils.setSneaking(false);
      ScreenHandler handler = this.client.player.currentScreenHandler;
      if (handler instanceof GenericContainerScreenHandler) {
         if (((GenericContainerScreenHandler)handler).getRows() == 6) {
            this.state = SpawnerProtectState.STORING_SPAWNERS;
         } else {
            this.client.player.closeHandledScreen();
            this.cooldown = 5;
         }
      } else if (this.echestPos != null && this.client.world.getBlockState(this.echestPos).getBlock() == Blocks.ENDER_CHEST) {
         Vec2d rotation = WorldUtils.rotationTo(this.client.player, this.echestPos.toCenterPos());
         this.client.player.setYaw((float)rotation.yaw());
         this.client.player.setPitch((float)rotation.pitch());
         if (this.client.crosshairTarget instanceof BlockHitResult blockHit
            && this.client.world.getBlockState(blockHit.getBlockPos()).getBlock() == Blocks.ENDER_CHEST) {
            WorldUtils.interactBlock(blockHit, true);
            this.cooldown = 10;
         }
      } else {
         this.client.player.sendMessage(Text.of("§c[SpawnerProtect] Echest gone! Logging out with spawners."), false);
         this.state = SpawnerProtectState.LOGGING_OUT;
      }
   }

   private void storeSpawners() {
      ScreenHandler handler = this.client.player.currentScreenHandler;
      if (handler instanceof GenericContainerScreenHandler && ((GenericContainerScreenHandler)handler).getRows() == 6) {
         int emptySlots = 0;

         for (int slot = 0; slot < 54; slot++) {
            if (this.client.player.currentScreenHandler.getStacks().get(slot).getItem() == Items.AIR) {
               emptySlots++;
            }
         }

         if (emptySlots == 0) {
            this.client.player.closeHandledScreen();
            this.disconnect("§c[SpawnerProtect] Echest full! Leaving with spawners.", true);
         } else {
            for (int slot = 54; slot < 90; slot++) {
               Item item = this.client.player.currentScreenHandler.getStacks().get(slot).getItem();
               if (item == Items.SPAWNER) {
                  this.client
                     .interactionManager
                     .clickSlot(this.client.player.currentScreenHandler.syncId, slot, 0, SlotActionType.QUICK_MOVE, this.client.player);
                  this.cooldown = 2;
                  return;
               }
            }

            this.client.player.closeHandledScreen();
            this.cooldown = 5;
            this.state = SpawnerProtectState.LOGGING_OUT;
         }
      } else {
         this.client.player.closeHandledScreen();
         this.state = SpawnerProtectState.OPENING_ECHEST;
         this.cooldown = 5;
      }
   }

   private void emergencyStore() {
      WorldUtils.updateBreaking(false, true);
      KeyUtils.setSneaking(false);
      ScreenHandler handler = this.client.player.currentScreenHandler;
      if (handler instanceof GenericContainerScreenHandler) {
         if (((GenericContainerScreenHandler)handler).getRows() != 6) {
            this.client.player.closeHandledScreen();
            this.cooldown = 5;
         } else {
            int emptySlots = 0;

            for (int slot = 0; slot < 54; slot++) {
               if (this.client.player.currentScreenHandler.getStacks().get(slot).getItem() == Items.AIR) {
                  emptySlots++;
               }
            }

            if (emptySlots == 0) {
               this.client.player.closeHandledScreen();
               this.disconnect("§c[SpawnerProtect] Echest full! Leaving with spawners.", true);
            } else {
               for (int slot = 54; slot < 90; slot++) {
                  Item item = this.client.player.currentScreenHandler.getStacks().get(slot).getItem();
                  if (item == Items.SPAWNER) {
                     this.client
                        .interactionManager
                        .clickSlot(this.client.player.currentScreenHandler.syncId, slot, 0, SlotActionType.QUICK_MOVE, this.client.player);
                     this.cooldown = 1;
                     return;
                  }
               }

               this.client.player.closeHandledScreen();
               this.cooldown = 3;
               BlockPos nextSpawner = this.findNearest(5, Blocks.SPAWNER);
               if (nextSpawner != null) {
                  if (this.emergency) {
                     this.client.player.sendMessage(Text.of("§c[SpawnerProtect] Echested! Mining next spawner..."), false);
                  } else if (this.critical) {
                     this.client.player.sendMessage(Text.of("§e[SpawnerProtect] Echested! Mining all remaining spawners..."), false);
                  }

                  this.state = SpawnerProtectState.MINING_SPAWNERS;
               } else {
                  if (!this.reported) {
                     this.notifyFinished();
                     this.reported = true;
                  }

                  this.client.player.sendMessage(Text.of("§a[SpawnerProtect] All spawners secured!"), false);
                  this.state = SpawnerProtectState.LOGGING_OUT;
               }
            }
         }
      } else if (this.echestPos != null && this.client.world.getBlockState(this.echestPos).getBlock() == Blocks.ENDER_CHEST) {
         Vec2d rotation = WorldUtils.rotationTo(this.client.player, this.echestPos.toCenterPos());
         this.client.player.setYaw((float)rotation.yaw());
         this.client.player.setPitch((float)rotation.pitch());
         if (this.client.crosshairTarget instanceof BlockHitResult blockHit
            && this.client.world.getBlockState(blockHit.getBlockPos()).getBlock() == Blocks.ENDER_CHEST) {
            WorldUtils.interactBlock(blockHit, true);
            this.cooldown = 10;
         }
      } else {
         this.disconnect("§c[SpawnerProtect] Echest gone! Logging out with spawners.", true);
      }
   }

   private void trigger(PlayerEntity player) {
      this.triggered = true;
      this.triggeredBy = player.getName().getString();
      this.hasEchest = false;
      this.lookedForEchest = false;
      this.state = SpawnerProtectState.IDLE;
      this.client.player.sendMessage(Text.of("§e[SpawnerProtect] Player detected: " + this.triggeredBy), false);
      this.notifyDetected(player);
   }

   private void triggerByBlockBreak() {
      this.triggered = true;
      this.triggeredBy = "Block-Break Detection";
      this.hasEchest = false;
      this.lookedForEchest = false;
      this.state = SpawnerProtectState.IDLE;
   }

   private PlayerEntity nearestPlayer() {
      PlayerEntity nearest = null;
      double nearestDistanceSq = Double.MAX_VALUE;

      for (AbstractClientPlayerEntity other : this.client.world.getPlayers()) {
         if (other != this.client.player && (!this.ignoreFriends.isValue() || !this.friendsModule.isFriend(other))) {
            double distanceSq = this.client.player.squaredDistanceTo(other);
            if (distanceSq < nearestDistanceSq) {
               nearestDistanceSq = distanceSq;
               nearest = other;
            }
         }
      }

      return nearest;
   }

   private double nearestPlayerDistance() {
      double nearestDistance = Double.MAX_VALUE;

      for (AbstractClientPlayerEntity other : this.client.world.getPlayers()) {
         if (other != this.client.player && (!this.ignoreFriends.isValue() || !this.friendsModule.isFriend(other))) {
            double distance = this.client.player.getEntityPos().distanceTo(other.getEntityPos());
            if (distance < nearestDistance) {
               nearestDistance = distance;
            }
         }
      }

      return nearestDistance;
   }

   private boolean isAtSpawn() {
      double x = this.client.player.getX();
      double z = this.client.player.getZ();
      return x < 2.0 && x > -2.0 && z < 2.0 && z > -2.0;
   }

   private boolean selectSilkTouch() {
      PlayerInventory inventory = this.client.player.getInventory();

      for (int slot = 0; slot < 9; slot++) {
         ItemStack stack = inventory.getStack(slot);
         if (stack.isIn(ItemTags.PICKAXES) && EnchantmentUtils.hasEnchantment(stack, Enchantments.SILK_TOUCH)) {
            return true;
         }
      }

      return false;
   }

   private boolean holdingSilkTouch() {
      ItemStack stack = this.client.player.getInventory().getSelectedStack();
      return stack.isIn(ItemTags.PICKAXES) && EnchantmentUtils.hasEnchantment(stack, Enchantments.SILK_TOUCH);
   }

   private boolean hasSilkTouchInHotbar() {
      PlayerInventory inventory = this.client.player.getInventory();

      for (int slot = 0; slot < 9; slot++) {
         ItemStack stack = inventory.getStack(slot);
         if (stack.isIn(ItemTags.PICKAXES) && EnchantmentUtils.hasEnchantment(stack, Enchantments.SILK_TOUCH)) {
            InventoryUtils.selectSlot(slot);
            return true;
         }
      }

      return false;
   }

   private boolean hasFreeSlot() {
      PlayerInventory inventory = this.client.player.getInventory();

      for (int slot = 0; slot < inventory.size(); slot++) {
         if (inventory.getStack(slot).getItem() == Items.SPAWNER) {
            return true;
         }
      }

      return false;
   }

   private BlockPos findNearest(int radius, Block block) {
      ClientWorld world = this.client.world;
      BlockPos origin = this.client.player.getBlockPos();
      BlockPos nearest = null;
      double nearestDistanceSq = Double.MAX_VALUE;

      for (int dx = -radius; dx <= radius; dx++) {
         for (int dy = -radius; dy <= radius; dy++) {
            for (int dz = -radius; dz <= radius; dz++) {
               BlockPos pos = origin.add(dx, dy, dz);
               if (world.getBlockState(pos).getBlock() == block) {
                  double distanceSq = origin.getSquaredDistance(pos);
                  if (distanceSq < nearestDistanceSq) {
                     nearestDistanceSq = distanceSq;
                     nearest = pos;
                  }
               }
            }
         }
      }

      return nearest;
   }

   private void notifyDetected(PlayerEntity player) {
      String url = this.webhook.getValue();
      if (!url.isEmpty()) {
         BlockPos pos = player.getBlockPos();
         DiscordWebhook hook = new DiscordWebhook(url);
         hook.setUsername("SpawnerProtect");
         double distance = this.client.player.getEntityPos().distanceTo(player.getEntityPos());
         WebhookEmbed embed = new WebhookEmbed();
         embed.setTitle("Someone pulled up");
         embed.setColor(Color.RED);
         embed.setThumbnail("https://cdn.discordapp.com/attachments/1491410141189509280/1492261582632390848/crap.png");
         embed.addField("Who", player.getName().getString(), true);
         embed.addField("Distance", String.format("%.1f blocks away", distance), true);
         embed.addField("Coords", pos.getX() + " " + pos.getY() + " " + pos.getZ(), false);
         embed.addField("Action", "Mining spawners now", false);
         hook.addEmbed(embed);
         CompletableFuture.runAsync(() -> sendWebhook(hook));
      }
   }

   private void notifyFinished() {
      String url = this.webhook.getValue();
      if (!url.isEmpty()) {
         DiscordWebhook hook = new DiscordWebhook(url);
         hook.setUsername("SpawnerProtect");
         WebhookEmbed embed = new WebhookEmbed();
         embed.setTitle("Spawners are gone");
         embed.setColor(Color.GREEN);
         embed.setThumbnail("https://cdn.discordapp.com/attachments/1491410141189509280/1492261582632390848/crap.png");
         embed.addField("Raider", this.triggeredBy, true);
         embed.addField("Mined", this.worldLoadTicks + " spawners", true);
         embed.addField("What now", this.hasEchest ? "Stored in echest, logging off" : "No echest, logging off with them", false);
         hook.addEmbed(embed);
         CompletableFuture.runAsync(() -> sendWebhook(hook));
      }
   }

   private void disconnect(String reason, boolean disableModule) {
      KeyUtils.setSneaking(false);
      WorldUtils.updateBreaking(false, true);
      AutoReconnect autoReconnect = (AutoReconnect)SkiddyClient.skiddyClient.moduleManager.getModule(AutoReconnect.class);
      if (autoReconnect != null && autoReconnect.isEnabled()) {
         autoReconnect.setEnabled(false);
      }

      this.client.player.networkHandler.onDisconnect(new DisconnectS2CPacket(Text.literal(reason)));
      if (disableModule) {
         this.setEnabled(false);
      }
   }

   private void resetState() {
      this.cooldown = 0;
      this.breaks = 0;
      this.confirmTicks = 0;
      this.minedCount = 0;
      this.state = SpawnerProtectState.IDLE;
      this.triggered = false;
      this.triggeredBy = null;
      this.spawnerPos = null;
      this.echestPos = null;
      this.sinceStore = 0;
      this.inventoryCleared = false;
      this.worldLoadTicks = 0;
      this.reported = false;
      this.emergency = false;
      this.critical = false;
      this.sneakTicks = 0;
      this.lastX = 0.0;
      this.lastY = 0.0;
      this.lastZ = 0.0;
      this.waitingForWorld = false;
      this.loadDelayTicks = 0;
      this.hasEchest = false;
      this.lookedForEchest = false;
      this.hasLastPos = false;
   }

   private static void sendWebhook(DiscordWebhook hook) {
      try {
         hook.execute();
      } catch (IOException var2) {
      }
   }
}
