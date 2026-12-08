package dev.skiddy.module.impl;

import dev.skiddy.SkiddyClient;
import dev.skiddy.discord.DiscordWebhook;
import dev.skiddy.discord.WebhookEmbed;
import dev.skiddy.event.Render3DEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.mixin.MobSpawnerLogicAccessor;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.TunnelDirection;
import dev.skiddy.module.impl.mode.WalkingPattern;
import dev.skiddy.module.impl.support.AttackHolder;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.BlockListSetting;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.setting.StringSetting;
import dev.skiddy.util.ColorUtil;
import dev.skiddy.util.EnchantmentUtils;
import dev.skiddy.util.InventoryUtils;
import dev.skiddy.util.LruCache;
import dev.skiddy.util.WorldUtils;
import dev.skiddy.util.world.ChunkKey;
import dev.skiddy.util.world.PathNode;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Set;
import net.minecraft.block.AirBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.InfestedBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EntityPose;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket.Action;
import net.minecraft.network.packet.s2c.common.DisconnectS2CPacket;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.WorldChunk;

public class TunnelBaseFinder extends Module {
   private final BlockListSetting storageBlocks = new BlockListSetting(
      225,
      new HashSet<>(
         List.of(
            Blocks.CHEST,
            Blocks.ENDER_CHEST,
            Blocks.BARREL,
            Blocks.FURNACE,
            Blocks.BLAST_FURNACE,
            Blocks.SMOKER,
            Blocks.ENCHANTING_TABLE,
            Blocks.OBSERVER,
            Blocks.HOPPER,
            Blocks.PISTON
         )
      )
   );
   private NumberSetting minimumStorage;
   private BooleanSetting spawners;
   private BooleanSetting autoTotemBuy;
   private NumberSetting totemSlot;
   private BooleanSetting autoMend;
   private NumberSetting xpBottleSlot;
   private BooleanSetting discordNotification;
   private StringSetting webhook;
   private BooleanSetting totemCheck;
   private BooleanSetting autoSell;
   private NumberSetting totemCheckTime;
   private final int gridSize = 60;
   private final int cellSize = 3;
   private final Map<ChunkKey, Boolean> walkable = new LruCache<>(this, 0.75F, true);
   private final Random random = new Random();
   private TunnelDirection direction;
   private WalkingPattern walkingPattern = WalkingPattern.ALWAYS_WALK;
   private int delayTicks;
   private int spawnerTicks;
   private Set<ChunkKey> blocked;
   private ChunkKey chunkKey;
   private ArrayList<ChunkKey> path;
   private int pathIndex = 0;
   private BlockPos tunnelOrigin;
   private boolean mending = false;
   private boolean buyingTotems = false;
   private boolean selling = false;
   private int savedHotbarSlot = 0;
   private int totemWaitTicks = 0;
   private int noTotemTicks = 0;
   private int rescanTicks = 0;
   private float yawJitter = 0.0F;
   private float pitchJitter = 0.0F;
   private int jitterTicks = 0;
   private int jitterCooldown = 0;
   private boolean walking = true;
   private int patternTicks = 0;
   private int walkTicks = 0;
   private float yawJitterStep = 0.0F;
   private float pitchJitterStep = 0.0F;
   private AutoEat autoEat;
   private AutoTotem autoTotem;

   @Override
   public void init() {
      this.setModuleInfo(78, -1, ModuleCategory.BASEFINDING);
      this.minimumStorage = new NumberSetting(85, 1.0, 500.0, 100.0, 1.0);
      this.spawners = new BooleanSetting(210, true);
      this.autoTotemBuy = new BooleanSetting(109, true);
      this.totemSlot = new NumberSetting(74, 1.0, 9.0, 8.0, 1.0);
      this.autoMend = new BooleanSetting(90, true);
      this.xpBottleSlot = new NumberSetting(80, 1.0, 9.0, 9.0, 1.0);
      this.discordNotification = new BooleanSetting(51, false);
      this.webhook = new StringSetting(162, "").withoutSharing();
      this.totemCheck = new BooleanSetting(179, true);
      this.autoSell = new BooleanSetting(182, false);
      this.totemCheckTime = new NumberSetting(61, 1.0, 120.0, 20.0, 1.0);
      this.totemSlot.setVisibility(this.autoTotemBuy::isValue);
      this.xpBottleSlot.setVisibility(this.autoMend::isValue);
      this.webhook.setVisibility(this.discordNotification::isValue);
      this.totemCheckTime.setVisibility(this.totemCheck::isValue);
      Setting[] settings = new Setting[]{
         this.storageBlocks,
         this.minimumStorage,
         this.spawners,
         this.autoTotemBuy,
         this.totemSlot,
         this.autoMend,
         this.xpBottleSlot,
         this.discordNotification,
         this.webhook,
         this.totemCheck,
         this.autoSell,
         this.totemCheckTime
      };
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      this.autoTotem = (AutoTotem)SkiddyClient.skiddyClient.moduleManager.getModule(AutoTotem.class);
      this.autoEat = (AutoEat)SkiddyClient.skiddyClient.moduleManager.getModule(AutoEat.class);
      super.onEnable();
      if (this.client.player != null && this.client.world != null) {
         this.reset();
         this.direction = this.currentDirection();
         this.scanWorld();
         this.replan(this.direction);
         AttackHolder.instance.start();
      } else {
         this.disableWithMessage("Join a world before enabling.");
      }
   }

   @Override
   public void onDisable() {
      if (this.client.player != null) {
         super.onDisable();
         this.client.options.forwardKey.setPressed(false);
         AttackHolder.instance.stop();
      }
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.player != null && this.client.world != null) {
         if (this.rescanTicks <= 0) {
            this.scanWorld();
            this.replan(this.direction);
            this.rescanTicks = 50;
         }

         this.rescanTicks--;
         this.tunnelOrigin = new BlockPos(this.chunkKey.x * 3 + 1, (int)this.client.player.getY(), this.chunkKey.z * 3 + 1);
         if (this.direction != null) {
            if (this.autoEat.isEnabled() && this.autoEat.isEating()) {
               this.setWalking(true);
            } else if (this.delayTicks > 0) {
               this.setWalking(true);
               this.delayTicks--;
            } else {
               this.scanChunks();
               if (this.autoTotemBuy.isValue()) {
                  int totemHotbarSlot = this.totemSlot.getInt() - 1;
                  if (!this.client.player.getInventory().getStack(totemHotbarSlot).isOf(Items.TOTEM_OF_UNDYING)) {
                     if (this.totemWaitTicks < 30 && !this.buyingTotems) {
                        this.totemWaitTicks++;
                        return;
                     }

                     this.totemWaitTicks = 0;
                     this.buyingTotems = true;
                     if (this.client.player.getInventory().getSelectedSlot() != totemHotbarSlot) {
                        InventoryUtils.selectSlot(totemHotbarSlot);
                     }

                     ScreenHandler handler = this.client.player.currentScreenHandler;
                     GenericContainerScreenHandler shop;
                     if (handler instanceof GenericContainerScreenHandler && (shop = (GenericContainerScreenHandler)handler).getRows() == 3) {
                        if (shop.getSlot(11).getStack().isOf(Items.END_STONE)) {
                           this.client
                              .interactionManager
                              .clickSlot(this.client.player.currentScreenHandler.syncId, 13, 0, SlotActionType.PICKUP, this.client.player);
                           this.delayTicks = 10;
                           return;
                        }

                        if (shop.getSlot(16).getStack().isOf(Items.EXPERIENCE_BOTTLE)) {
                           this.client
                              .interactionManager
                              .clickSlot(this.client.player.currentScreenHandler.syncId, 13, 0, SlotActionType.PICKUP, this.client.player);
                           this.delayTicks = 10;
                           return;
                        }

                        this.client.player.networkHandler.sendPacket(new PlayerActionC2SPacket(Action.DROP_ALL_ITEMS, BlockPos.ORIGIN, Direction.DOWN));
                        if (shop.getSlot(23).getStack().isOf(Items.LIME_STAINED_GLASS_PANE)) {
                           this.client
                              .interactionManager
                              .clickSlot(this.client.player.currentScreenHandler.syncId, 23, 0, SlotActionType.PICKUP, this.client.player);
                           this.delayTicks = 10;
                           return;
                        }

                        this.client.getNetworkHandler().sendChatCommand("shop");
                        this.delayTicks = 10;
                        return;
                     }

                     this.client.getNetworkHandler().sendChatCommand("shop");
                     this.delayTicks = 10;
                     return;
                  }

                  if (this.buyingTotems) {
                     if (this.client.currentScreen != null) {
                        this.client.player.closeHandledScreen();
                        this.delayTicks = 20;
                     }

                     this.buyingTotems = false;
                     this.totemWaitTicks = 0;
                  }
               }

               if (this.mending) {
                  int xpHotbarSlot = this.xpBottleSlot.getInt() - 1;
                  ItemStack xpStack = this.client.player.getInventory().getStack(xpHotbarSlot);
                  if (this.client.player.getInventory().getSelectedSlot() != xpHotbarSlot) {
                     InventoryUtils.selectSlot(xpHotbarSlot);
                  }

                  if (!xpStack.isOf(Items.EXPERIENCE_BOTTLE)) {
                     ScreenHandler handler = this.client.player.currentScreenHandler;
                     GenericContainerScreenHandler shop;
                     if (!(handler instanceof GenericContainerScreenHandler) || (shop = (GenericContainerScreenHandler)handler).getRows() != 3) {
                        this.client.getNetworkHandler().sendChatCommand("shop");
                        this.delayTicks = 10;
                     } else if (shop.getSlot(11).getStack().isOf(Items.END_STONE)) {
                        this.client
                           .interactionManager
                           .clickSlot(this.client.player.currentScreenHandler.syncId, 13, 0, SlotActionType.PICKUP, this.client.player);
                        this.delayTicks = 10;
                     } else if (shop.getSlot(16).getStack().isOf(Items.EXPERIENCE_BOTTLE)) {
                        this.client
                           .interactionManager
                           .clickSlot(this.client.player.currentScreenHandler.syncId, 16, 0, SlotActionType.PICKUP, this.client.player);
                        this.delayTicks = 10;
                     } else if (shop.getSlot(17).getStack().isOf(Items.LIME_STAINED_GLASS_PANE)) {
                        this.client
                           .interactionManager
                           .clickSlot(this.client.player.currentScreenHandler.syncId, 17, 0, SlotActionType.PICKUP, this.client.player);
                        this.delayTicks = 10;
                     } else {
                        this.client.player.networkHandler.sendPacket(new PlayerActionC2SPacket(Action.DROP_ALL_ITEMS, BlockPos.ORIGIN, Direction.DOWN));
                        if (shop.getSlot(23).getStack().isOf(Items.LIME_STAINED_GLASS_PANE)) {
                           this.client
                              .interactionManager
                              .clickSlot(this.client.player.currentScreenHandler.syncId, 23, 0, SlotActionType.PICKUP, this.client.player);
                           this.delayTicks = 10;
                        } else {
                           this.client.getNetworkHandler().sendChatCommand("shop");
                           this.delayTicks = 10;
                        }
                     }
                  } else if (this.client.currentScreen != null) {
                     this.client.player.closeHandledScreen();
                     this.delayTicks = 20;
                  } else if (!EnchantmentUtils.hasEnchantment(this.client.player.getOffHandStack(), Enchantments.MENDING)) {
                     this.client
                        .interactionManager
                        .clickSlot(this.client.player.currentScreenHandler.syncId, 36 + this.savedHotbarSlot, 40, SlotActionType.SWAP, this.client.player);
                     this.delayTicks = 20;
                  } else if (this.client.player.getOffHandStack().getDamage() > 0) {
                     ActionResult result = this.client.interactionManager.interactItem(this.client.player, Hand.MAIN_HAND);
                     if (result.isAccepted() && result.isAccepted()) {
                        this.client.player.swingHand(Hand.MAIN_HAND);
                     }

                     this.delayTicks = 1;
                  } else {
                     this.client
                        .interactionManager
                        .clickSlot(this.client.player.currentScreenHandler.syncId, 36 + this.savedHotbarSlot, 40, SlotActionType.SWAP, this.client.player);
                     this.mending = false;
                  }
               } else {
                  ItemStack mainHand;
                  if (this.autoMend.isValue()
                     && EnchantmentUtils.hasEnchantment(mainHand = this.client.player.getMainHandStack(), Enchantments.MENDING)
                     && mainHand.getMaxDamage() - mainHand.getDamage() < 100) {
                     this.mending = true;
                     this.savedHotbarSlot = this.client.player.getInventory().getSelectedSlot();
                  }

                  if (this.totemCheck.isValue()) {
                     boolean holdingTotem = this.client.player.getOffHandStack().getItem().equals(Items.TOTEM_OF_UNDYING);
                     if (holdingTotem) {
                        this.noTotemTicks = 0;
                     } else if (this.autoTotem.isEnabled() && this.autoTotem.findSlot(Items.TOTEM_OF_UNDYING) != -1) {
                        this.noTotemTicks = 0;
                     } else {
                        this.noTotemTicks++;
                     }

                     if (this.noTotemTicks > this.totemCheckTime.getValue()) {
                        this.sendWebhook("Your totem exploded", (int)this.client.player.getX(), (int)this.client.player.getY(), (int)this.client.player.getZ());
                        return;
                     }
                  }

                  if (this.selling) {
                     ScreenHandler handler = this.client.player.currentScreenHandler;
                     GenericContainerScreenHandler sellScreen;
                     if (handler instanceof GenericContainerScreenHandler && (sellScreen = (GenericContainerScreenHandler)handler).getRows() == 4) {
                        if (!this.client.player.getInventory().getStack(34).isOf(Items.AIR)) {
                           for (int slot = 36; slot <= 62; slot++) {
                              if (sellScreen.getSlot(slot).getStack().getItem() != Items.AIR) {
                                 this.client
                                    .interactionManager
                                    .clickSlot(this.client.player.currentScreenHandler.syncId, slot, 1, SlotActionType.QUICK_MOVE, this.client.player);
                                 this.delayTicks = 1;
                                 return;
                              }
                           }

                           this.delayTicks = 10;
                        } else {
                           this.client.player.closeHandledScreen();
                           this.selling = false;
                        }
                     } else {
                        this.client.getNetworkHandler().sendChatCommand("sell");
                        this.delayTicks = 20;
                     }
                  } else {
                     if (this.autoSell.isValue()) {
                        Inventory inventory = this.client.player.getInventory();
                        boolean hasEmptySlot = false;

                        for (int slot = 9; slot < 35; slot++) {
                           if (inventory.getStack(slot).isOf(Items.AIR)) {
                              hasEmptySlot = true;
                              break;
                           }
                        }

                        if (!hasEmptySlot) {
                           this.selling = true;
                           return;
                        }
                     }

                     TunnelDirection moveDirection = this.nextDirection();
                     if (moveDirection == null) {
                        this.setWalking(true);
                     } else {
                        this.jitter();
                        float targetYaw = this.aimAt(moveDirection);
                        float newYaw = this.approachAngle(this.client.player.getYaw(), targetYaw + this.yawJitter, 12.0F);
                        float targetPitch = 2.0F;
                        float jitteredPitch = targetPitch + this.pitchJitter;
                        float newPitch = MathHelper.lerp(0.25F, this.client.player.getPitch(), jitteredPitch);
                        this.client.player.setYaw(newYaw);
                        this.client.player.setPitch(newPitch);
                        this.setWalking(false);
                     }
                  }
               }
            }
         }
      }
   }

   @Subscribe
   public void onRender3D(Render3DEvent event) {
      this.renderPath(this.path, event);
      this.renderBlocked(event);
   }

   private void scanWorld() {
      if (this.client.player != null && this.client.world != null) {
         ClientWorld world = this.client.world;
         BlockPos playerPos = this.client.player.getBlockPos();
         int cellX = Math.floorDiv(playerPos.getX(), 3);
         int cellZ = Math.floorDiv(playerPos.getZ(), 3);
         this.chunkKey = new ChunkKey(cellX, cellZ);
         int originX = cellX * 3 + 1;
         int originZ = cellZ * 3 + 1;
         int originY = playerPos.getY();
         this.tunnelOrigin = new BlockPos(originX, originY, originZ);
         int halfSize = 90;
         int startX = originX - halfSize - 1;
         int startZ = originZ - halfSize - 1;
         byte[][] cells = new byte[60][60];

         for (int gridX = 0; gridX < 60; gridX++) {
            for (int gridZ = 0; gridZ < 60; gridZ++) {
               int state = 0;
               int cornerX = startX + gridX * 3;
               int cornerZ = startZ + gridZ * 3;
               BlockState bottom = world.getBlockState(new BlockPos(cornerX, -64, cornerZ));
               if (bottom.getBlock() == Blocks.BEDROCK) {
                  label162:
                  for (int dx = 0; dx < 3; dx++) {
                     int x = startX + gridX * 3 + dx;

                     for (int dz = 0; dz < 3; dz++) {
                        int z = startZ + gridZ * 3 + dz;
                        BlockState below = world.getBlockState(new BlockPos(x, originY - 1, z));
                        if (below.getBlock() instanceof AirBlock) {
                           state = 1;
                           break label162;
                        }

                        if (this.isHazard(below.getBlock())) {
                           state = 2;
                           break label162;
                        }

                        BlockState ceiling = world.getBlockState(new BlockPos(x, originY + 3, z));
                        if (this.isHazard(ceiling.getBlock())) {
                           state = 2;
                           break label162;
                        }

                        if (ceiling.getBlock() == Blocks.GRAVEL) {
                           state = 1;
                           break label162;
                        }

                        BlockState head = world.getBlockState(new BlockPos(x, originY + 1, z));
                        BlockState feet = world.getBlockState(new BlockPos(x, originY, z));
                        if (head.getBlock() instanceof AirBlock && (this.client.player.isInPose(EntityPose.SWIMMING) || !(feet.getBlock() instanceof AirBlock))
                           )
                         {
                           state = 1;
                           break label162;
                        }

                        for (int dy = 0; dy < 3; dy++) {
                           BlockPos pos = new BlockPos(x, originY + dy, z);
                           Block block = world.getBlockState(pos).getBlock();
                           if (this.isHazard(block) || block instanceof InfestedBlock) {
                              state = 2;
                              break label162;
                           }

                           if (this.client.player.isInPose(EntityPose.SWIMMING) && block == Blocks.GRAVEL) {
                              state = 1;
                              break label162;
                           }
                        }
                     }
                  }

                  cells[gridX][gridZ] = (byte)state;
               }
            }
         }

         for (int gridX = 0; gridX < 60; gridX++) {
            for (int gridZ = 0; gridZ < 60; gridZ++) {
               int x = this.chunkKey.x + (gridX - 30);
               int z = this.chunkKey.z + (gridZ - 30);
               this.walkable.put(new ChunkKey(x, z), cells[gridX][gridZ] == 0);
            }
         }

         for (int gridX = 0; gridX < 60; gridX++) {
            for (int gridZ = 0; gridZ < 60; gridZ++) {
               if (cells[gridX][gridZ] == 2) {
                  for (int dx = -1; dx <= 1; dx++) {
                     for (int dz = -1; dz <= 1; dz++) {
                        if (Math.abs(dx) + Math.abs(dz) <= 1) {
                           int neighbourX = gridX + dx;
                           int neighbourZ = gridZ + dz;
                           if (neighbourX >= 0 && neighbourX < 60 && neighbourZ >= 0 && neighbourZ < 60) {
                              int x = this.chunkKey.x + (neighbourX - 30);
                              int z = this.chunkKey.z + (neighbourZ - 30);
                              this.walkable.put(new ChunkKey(x, z), false);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void replan(TunnelDirection direction) {
      ArrayList<ChunkKey> newPath = this.findPath(this.chunkKey, direction);
      if (newPath != null) {
         this.path = newPath;
         this.pathIndex = 0;
      }
   }

   public ArrayList<ChunkKey> findPath(ChunkKey start, TunnelDirection direction) {
      ArrayList<TunnelDirection> directions = new ArrayList<>();
      directions.add(direction);
      directions.add(direction.left());
      directions.add(direction.right());
      this.unblockBehind(start);
      long minimumLength = this.getDataValue(Long.MAX_VALUE);

      for (TunnelDirection candidate : directions) {
         ArrayList<ChunkKey> candidatePath = this.searchPath(start, candidate);
         if (candidatePath.size() > minimumLength) {
            return candidatePath;
         }

         ChunkKey end = !candidatePath.isEmpty() ? candidatePath.getLast() : start;
         this.blockAround(end);
      }

      return null;
   }

   private void blockAround(ChunkKey center) {
      for (int dx = -3; dx <= 3; dx++) {
         for (int dz = -3; dz <= 3; dz++) {
            this.blocked.add(new ChunkKey(center.x + dx, center.z + dz));
         }
      }
   }

   private void unblockBehind(ChunkKey start) {
      this.blocked.removeIf(cell -> this.isBehindStart(start, cell));
   }

   private boolean isBehind(ChunkKey start, ChunkKey cell) {
      int margin = 10;

      return switch (this.direction) {
         case north, northeast, northwest -> start.z < cell.z - margin;
         case south, southeast, southwest -> start.z > cell.z + margin;
         case east -> start.x > cell.x + margin;
         case west -> start.x < cell.x - margin;
      };
   }

   private boolean isBlocked(ChunkKey cell) {
      return this.blocked.contains(cell);
   }

   private ArrayList<ChunkKey> searchPath(ChunkKey start, TunnelDirection direction) {
      PriorityQueue<PathNode> open = new PriorityQueue<>(Comparator.comparingInt(nodex -> totalCost(nodex)));
      HashSet<ChunkKey> visited = new HashSet<>();
      PathNode startNode = new PathNode(start, null, 0, 0);
      open.offer(startNode);
      PathNode bestNode = startNode;
      int bestProgress = 0;
      int[] offsetX = new int[]{0, -1, 1, 0, -1, 1, -1, 1};
      int[] offsetZ = new int[]{-1, 0, 0, 1, -1, -1, 1, 1};

      while (!open.isEmpty()) {
         PathNode node = open.poll();
         if (!visited.contains(node.position)) {
            visited.add(node.position);
            int progress = this.progress(start, node.position, direction);
            if (progress > bestProgress) {
               bestProgress = progress;
               bestNode = node;
            }

            for (int i = 0; i < offsetX.length; i++) {
               ChunkKey neighbour = new ChunkKey(node.position.x + offsetX[i], node.position.z + offsetZ[i]);
               if (this.walkable.getOrDefault(neighbour, false) && !visited.contains(neighbour) && !this.isBlocked(neighbour)) {
                  int cost = node.cost + 1;
                  int estimate = this.heuristic(neighbour, start, direction);
                  open.offer(new PathNode(neighbour, node, cost, estimate));
               }
            }
         }
      }

      return this.tracePath(bestNode);
   }

   private int progress(ChunkKey start, ChunkKey cell, TunnelDirection tunnelDirection) {
      return switch (tunnelDirection) {
         case north -> start.z - cell.z;
         case northeast -> start.z - cell.z + (cell.x - start.x);
         case northwest -> start.z - cell.z + (start.x - cell.x);
         case south -> cell.z - start.z;
         case southeast -> cell.z - start.z + (cell.x - start.x);
         case southwest -> cell.z - start.z + (start.x - cell.x);
         case east -> cell.x - start.x;
         case west -> start.x - cell.x;
      };
   }

   private TunnelDirection directionBetween(ChunkKey from, ChunkKey to) {
      int deltaX = to.x - from.x;
      int deltaZ = to.z - from.z;
      if (deltaX == 0 && deltaZ < 0) {
         return TunnelDirection.north;
      } else if (deltaX == 0 && deltaZ > 0) {
         return TunnelDirection.south;
      } else if (deltaX < 0 && deltaZ == 0) {
         return TunnelDirection.west;
      } else if (deltaX > 0 && deltaZ == 0) {
         return TunnelDirection.east;
      } else if (deltaX > 0 && deltaZ < 0) {
         return TunnelDirection.northeast;
      } else if (deltaX < 0 && deltaZ < 0) {
         return TunnelDirection.northwest;
      } else if (deltaX > 0 && deltaZ > 0) {
         return TunnelDirection.southeast;
      } else {
         return deltaX < 0 && deltaZ > 0 ? TunnelDirection.southwest : TunnelDirection.north;
      }
   }

   private int heuristic(ChunkKey cell, ChunkKey start, TunnelDirection direction) {
      int deltaX = cell.x - start.x;
      int deltaZ = cell.z - start.z;

      return switch (direction) {
         case north -> deltaZ + Math.abs(deltaX) * 2;
         case northeast -> deltaZ - deltaX + Math.abs(deltaZ + deltaX);
         case northwest -> deltaZ + deltaX + Math.abs(deltaZ - deltaX);
         case south -> -deltaZ + Math.abs(deltaX) * 2;
         case southeast -> -deltaZ - deltaX + Math.abs(-deltaZ + deltaX);
         case southwest -> -deltaZ + deltaX + Math.abs(-deltaZ - deltaX);
         case east -> -deltaX + Math.abs(deltaZ) * 2;
         case west -> deltaX + Math.abs(deltaZ) * 2;
      };
   }

   private ArrayList<ChunkKey> tracePath(PathNode end) {
      ArrayList<ChunkKey> cells = new ArrayList<>();

      for (PathNode node = end; node != null; node = node.parent) {
         cells.addFirst(node.position);
      }

      return cells;
   }

   private void renderBlocked(Render3DEvent event) {
      if (this.client.player != null && this.client.world != null && this.chunkKey != null) {
         int radius = 30;
         double y = this.client.player.getY() + 0.03;
         Color color = new Color(255, 0, 0, 160);

         for (int x = this.chunkKey.x - radius; x <= this.chunkKey.x + radius; x++) {
            for (int z = this.chunkKey.z - radius; z <= this.chunkKey.z + radius; z++) {
               ChunkKey cell = new ChunkKey(x, z);
               Boolean walkableCell = this.walkable.get(cell);
               if (walkableCell != null && !walkableCell) {
                  this.renderCell(event, x, z, y, color);
               }
            }
         }
      }
   }

   private void renderCell(Render3DEvent event, int cellX, int cellZ, double y, Color color) {
      double minX = cellX * 3;
      double minZ = cellZ * 3;
      double maxX = minX + 3.0;
      double maxZ = minZ + 3.0;
      event.renderer.line(minX, y, minZ, maxX, y, minZ, color);
      event.renderer.line(maxX, y, minZ, maxX, y, maxZ, color);
      event.renderer.line(maxX, y, maxZ, minX, y, maxZ, color);
      event.renderer.line(minX, y, maxZ, minX, y, minZ, color);
   }

   private void renderPath(ArrayList<ChunkKey> cells, Render3DEvent event) {
      if (this.client.player != null && this.client.world != null) {
         if (cells != null && cells.size() >= 2 && this.tunnelOrigin != null) {
            for (int i = 0; i < cells.size() - 1; i++) {
               ChunkKey from = cells.get(i);
               ChunkKey to = cells.get(i + 1);
               double fromX = from.x * 3 + 1.5;
               double fromY = this.client.player.getY();
               double fromZ = from.z * 3 + 1.5;
               double toX = to.x * 3 + 1.5;
               double toY = this.client.player.getY();
               double toZ = to.z * 3 + 1.5;
               Vec3d start = new Vec3d(fromX, fromY, fromZ);
               Vec3d end = new Vec3d(toX, toY, toZ);
               event.renderer.line(start.x, start.y, start.z, end.x, end.y, end.z, new Color(ColorUtil.accent(255, 1)));
            }
         }
      }
   }

   public TunnelDirection nextDirection() {
      if (this.path != null && !this.path.isEmpty() && this.pathIndex < this.path.size() && this.client.player != null) {
         BlockPos playerPos = this.client.player.getBlockPos();
         int cellX = Math.floorDiv(playerPos.getX(), 3);
         int cellZ = Math.floorDiv(playerPos.getZ(), 3);
         ChunkKey current = new ChunkKey(cellX, cellZ);
         ChunkKey target = this.path.get(this.pathIndex);
         if (current.equals(target)) {
            this.pathIndex++;
            if (this.pathIndex >= this.path.size()) {
               return null;
            }

            target = this.path.get(this.pathIndex);
         }

         return this.directionBetween(current, target);
      } else {
         return null;
      }
   }

   private float aimAt(TunnelDirection fallbackDirection) {
      if (this.path != null && this.pathIndex < this.path.size() && this.client.player != null) {
         ChunkKey target = this.path.get(this.pathIndex);
         double targetX = target.x * 3 + 1.5;
         double targetZ = target.z * 3 + 1.5;
         double playerX = this.client.player.getX();
         double playerZ = this.client.player.getZ();
         double deltaX = targetX - playerX;
         double deltaZ = targetZ - playerZ;
         return Math.abs(deltaX) < 0.1 && Math.abs(deltaZ) < 0.1 ? this.yawFor(fallbackDirection) : (float)Math.toDegrees(Math.atan2(-deltaX, deltaZ));
      } else {
         return this.yawFor(fallbackDirection);
      }
   }

   private float yawFor(TunnelDirection tunnelDirection) {
      return switch (tunnelDirection) {
         case north -> 180.0F;
         case northeast -> -135.0F;
         case northwest -> 135.0F;
         case south -> 0.0F;
         case southeast -> -45.0F;
         case southwest -> 45.0F;
         case east -> -90.0F;
         case west -> 90.0F;
      };
   }

   private float approachAngle(float current, float target, float maxStep) {
      float difference = this.wrapDegrees(target - current);
      float step = MathHelper.clamp(difference, -maxStep, maxStep);
      return current + step;
   }

   private float wrapDegrees(float angle) {
      float wrapped = angle % 360.0F;
      if (wrapped >= 180.0F) {
         wrapped -= 360.0F;
      }

      if (wrapped < -180.0F) {
         wrapped += 360.0F;
      }

      return wrapped;
   }

   private void jitter() {
      if (this.patternTicks-- <= 0) {
         this.walkTicks = 3 + this.random.nextInt(7);
         this.yawJitterStep = (this.random.nextFloat() * 2.0F - 1.0F) * 0.35F;
         this.pitchJitterStep = (this.random.nextFloat() * 2.0F - 1.0F) * 0.25F;
         this.patternTicks = 6 + this.random.nextInt(19);
      }

      if (this.walkTicks > 0) {
         this.walkTicks--;
         float strength = 0.85F + this.random.nextFloat() * 0.3F;
         this.yawJitter = this.yawJitter + this.yawJitterStep * strength;
         this.pitchJitter = this.pitchJitter + this.pitchJitterStep * strength;
         this.yawJitterStep = this.yawJitterStep * (0.65F + this.random.nextFloat() * 0.1F);
         this.pitchJitterStep = this.pitchJitterStep * (0.65F + this.random.nextFloat() * 0.1F);
      } else {
         this.yawJitter *= 0.92F;
         this.pitchJitter *= 0.92F;
         this.yawJitter = this.yawJitter + (this.random.nextFloat() - 0.5F) * 0.02F;
         this.pitchJitter = this.pitchJitter + (this.random.nextFloat() - 0.5F) * 0.015F;
      }

      this.yawJitter = MathHelper.clamp(this.yawJitter, -1.6F, 1.6F);
      this.pitchJitter = MathHelper.clamp(this.pitchJitter, -1.2F, 1.2F);
   }

   private void pickWalkingPattern() {
      if (this.jitterTicks > 0) {
         this.jitterTicks--;
      } else {
         switch (this.random.nextInt(3)) {
            case 0:
               this.walkingPattern = WalkingPattern.OCCASIONAL_LONG_STOP;
               break;
            case 1:
               this.walkingPattern = WalkingPattern.ALWAYS_WALK;
               break;
            case 2:
               this.walkingPattern = WalkingPattern.INTERMITTENT_STOP;
         }

         this.jitterTicks = 100 + this.random.nextInt(50);
      }
   }

   private void stepWalkingPattern() {
      if (this.jitterCooldown > 0) {
         this.jitterCooldown--;
      } else {
         switch (this.walkingPattern) {
            case ALWAYS_WALK:
               this.walking = true;
               this.jitterCooldown = 80 + this.random.nextInt(200);
               break;
            case OCCASIONAL_LONG_STOP:
               if (this.random.nextFloat() < 0.15F) {
                  this.walking = false;
                  this.jitterCooldown = 10 + this.random.nextInt(30);
               } else {
                  this.walking = true;
                  this.jitterCooldown = 10 + this.random.nextInt(30);
               }
               break;
            case INTERMITTENT_STOP:
               this.walking = !this.walking;
               if (this.walking) {
                  this.jitterCooldown = 5 + this.random.nextInt(20);
               } else {
                  this.jitterCooldown = 5 + this.random.nextInt(20);
               }
         }
      }
   }

   public void setWalking(boolean stop) {
      if (stop) {
         this.client.options.forwardKey.setPressed(false);
      } else {
         this.pickWalkingPattern();
         this.stepWalkingPattern();
         this.client.options.forwardKey.setPressed(this.walking);
      }
   }

   private boolean isHazard(Block block) {
      return block == Blocks.LAVA || block == Blocks.WATER;
   }

   private TunnelDirection currentDirection() {
      float yaw = this.client.player.getYaw() % 360.0F;
      if (yaw < 0.0F) {
         yaw += 360.0F;
      }

      if (yaw >= 22.5 && yaw < 67.5) {
         return TunnelDirection.southwest;
      } else if (yaw >= 67.5 && yaw < 112.5) {
         return TunnelDirection.west;
      } else if (yaw >= 112.5 && yaw < 157.5) {
         return TunnelDirection.northwest;
      } else if (yaw >= 157.5 && yaw < 202.5) {
         return TunnelDirection.north;
      } else if (yaw >= 202.5 && yaw < 247.5) {
         return TunnelDirection.northeast;
      } else if (yaw >= 247.5 && yaw < 292.5) {
         return TunnelDirection.east;
      } else {
         return yaw >= 292.5 && yaw < 337.5 ? TunnelDirection.southeast : TunnelDirection.south;
      }
   }

   private void scanChunks() {
      int storageCount = 0;
      int spawnerCount = 0;
      BlockPos spawnerPos = null;
      Set<Block> storageBlockSet = this.storageBlocks.getValues();

      for (WorldChunk chunk : WorldUtils.loadedChunks()) {
         for (BlockPos pos : chunk.getBlockEntityPositions()) {
            BlockEntity blockEntity = this.client.world.getBlockEntity(pos);
            if (this.spawners.isValue() && blockEntity instanceof MobSpawnerBlockEntity) {
               Optional<String> entityId = ((MobSpawnerLogicAccessor)((MobSpawnerBlockEntity)blockEntity).getLogic()).getSpawnEntry().getNbt().getString("id");
               if (entityId.isEmpty()) {
                  continue;
               }

               if (!entityId.get().equals("minecraft:cave_spider") && !entityId.get().equals("minecraft:spider")) {
                  spawnerCount++;
                  spawnerPos = pos;
               }
            }

            Block block = this.client.world.getBlockState(pos).getBlock();
            if (storageBlockSet.contains(block)) {
               storageCount++;
            }
         }
      }

      if (spawnerCount > 0) {
         this.spawnerTicks++;
      } else {
         this.spawnerTicks = 0;
      }

      if (this.spawnerTicks > 10) {
         this.reportFind("YOU FOUND SPAWNER", spawnerPos.getX(), spawnerPos.getY(), spawnerPos.getZ(), false);
         this.spawnerTicks = 0;
      }

      if (storageCount > this.minimumStorage.getInt()) {
         this.reportFind(
            "YOU FOUND BASE",
            (int)this.client.player.getEntityPos().x,
            (int)this.client.player.getEntityPos().y,
            (int)this.client.player.getEntityPos().z,
            true
         );
      }
   }

   private void sendWebhook(String message, int x, int y, int z) {
      if (this.discordNotification.isValue()) {
         DiscordWebhook webhook = new DiscordWebhook(this.webhook.value);
         WebhookEmbed embed = new WebhookEmbed();
         embed.setTitle("Totem Exploded");
         embed.setThumbnail("https://render.crafty.gg/3d/bust/" + MinecraftClient.getInstance().getSession().getUuidOrNull() + "?format=webp");
         embed.setDescription("Your Totem Exploded - " + MinecraftClient.getInstance().getSession().getUsername());
         embed.setColor(Color.WHITE);
         embed.setFooter(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), null);
         embed.addField("Location", "x: " + x + " y: " + y + " z: " + z, true);
         webhook.addEmbed(embed);

         try {
            webhook.execute();
         } catch (Exception exception) {
            exception.printStackTrace();
         }
      }

      this.disconnect(Text.of(message));
   }

   private void reportFind(String message, int x, int y, int z, boolean isBase) {
      String kind = isBase ? "Base" : "Spawner";
      if (this.discordNotification.isValue()) {
         DiscordWebhook webhook = new DiscordWebhook(this.webhook.value);
         WebhookEmbed embed = new WebhookEmbed();
         embed.setTitle(kind);
         embed.setThumbnail("https://render.crafty.gg/3d/bust/" + MinecraftClient.getInstance().getSession().getUuidOrNull() + "?format=webp");
         embed.setDescription(kind + " Found - " + MinecraftClient.getInstance().getSession().getUsername());
         embed.setColor(Color.WHITE);
         embed.setFooter(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), null);
         embed.addField(kind + "Found at", "x: " + x + " y: " + y + " z: " + z, true);
         webhook.addEmbed(embed);

         try {
            webhook.execute();
         } catch (Exception exception) {
            exception.printStackTrace();
         }
      }

      this.disconnect(Text.of(message));
   }

   private void disconnect(Text reason) {
      MutableText message = Text.literal("[TunnelBaseFinder] ");
      message.append(reason);
      this.setEnabled(false);
      this.client.player.networkHandler.onDisconnect(new DisconnectS2CPacket(message));
   }

   private void reset() {
      this.delayTicks = 0;
      this.spawnerTicks = 0;
      this.mending = false;
      this.buyingTotems = false;
      this.selling = false;
      this.savedHotbarSlot = 0;
      this.totemWaitTicks = 0;
      this.noTotemTicks = 0;
      this.path = null;
      this.blocked = new HashSet<>();
   }

   public boolean isMending() {
      return this.mending;
   }

   private static int totalCost(PathNode node) {
      return node.total;
   }

   private boolean isBehindStart(ChunkKey start, ChunkKey cell) {
      return this.isBehind(start, cell);
   }
}
