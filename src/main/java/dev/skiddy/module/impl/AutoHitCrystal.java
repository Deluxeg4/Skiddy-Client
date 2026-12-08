package dev.skiddy.module.impl;

import dev.skiddy.SkiddyClient;
import dev.skiddy.event.AttackEvent;
import dev.skiddy.event.ItemUseEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.KeybindSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.InventoryUtils;
import dev.skiddy.util.KeyUtils;
import dev.skiddy.util.WorldUtils;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;

public class AutoHitCrystal extends Module {
   private KeybindSetting activateKey;
   private BooleanSetting checkPlace;
   private NumberSetting switchDelay;
   private NumberSetting placeDelay;
   private BooleanSetting workWithTotem;
   private BooleanSetting workWithCrystal;
   private BooleanSetting swordSwap;
   private int placeCooldown = 0;
   private int switchCooldown = 0;
   private boolean armed;
   private boolean obsidianReady;
   private boolean switchedToCrystal;
   private AutoCrystal autoCrystal;

   @Override
   public void init() {
      this.setModuleInfo(20, -1, ModuleCategory.COMBAT);
      this.activateKey = new KeybindSetting(83, 1, false);
      this.checkPlace = new BooleanSetting(221, false);
      this.switchDelay = new NumberSetting(211, 0.0, 20.0, 0.0, 1.0);
      this.placeDelay = new NumberSetting(152, 0.0, 20.0, 0.0, 1.0);
      this.workWithTotem = new BooleanSetting(236, false);
      this.workWithCrystal = new BooleanSetting(82, false);
      this.swordSwap = new BooleanSetting(39, true);
      Setting[] settings = new Setting[]{
         this.activateKey, this.checkPlace, this.switchDelay, this.placeDelay, this.workWithTotem, this.workWithCrystal, this.swordSwap
      };
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      this.autoCrystal = (AutoCrystal)SkiddyClient.skiddyClient.moduleManager.getModule(AutoCrystal.class);
      super.onEnable();
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.currentScreen == null) {
         if (!KeyUtils.isKeyDown(this.activateKey.getKey())) {
            this.resetState();
         } else if (!(
            this.client.crosshairTarget instanceof BlockHitResult blockHit
               && this.client.crosshairTarget.getType() == Type.BLOCK
               && !this.armed
               && !WorldUtils.canPlaceCrystal(blockHit.getBlockPos())
               && this.checkPlace.isValue()
         )) {
            ItemStack mainHand = this.client.player.getMainHandStack();
            if (mainHand.isIn(ItemTags.SWORDS)
               || this.workWithTotem.isValue() && mainHand.isOf(Items.TOTEM_OF_UNDYING)
               || this.workWithCrystal.isValue() && mainHand.isOf(Items.END_CRYSTAL)
               || this.armed) {
               if (this.client.crosshairTarget instanceof BlockHitResult blockHit
                  && !this.armed
                  && this.swordSwap.isValue()
                  && this.client.crosshairTarget.getType() == Type.BLOCK) {
                  Block block = this.client.world.getBlockState(blockHit.getBlockPos()).getBlock();
                  this.obsidianReady = block == Blocks.OBSIDIAN || block == Blocks.BEDROCK;
               }

               this.armed = true;
               if (!this.obsidianReady && this.client.crosshairTarget instanceof BlockHitResult blockHit) {
                  if (blockHit.getType() == Type.MISS) {
                     return;
                  }

                  if (WorldUtils.isBlock(blockHit.getBlockPos(), Blocks.OBSIDIAN)) {
                     this.obsidianReady = true;
                  } else {
                     if (WorldUtils.isBlock(blockHit.getBlockPos(), Blocks.RESPAWN_ANCHOR) && WorldUtils.isChargedAnchor(blockHit.getBlockPos())) {
                        return;
                     }

                     if (!this.client.player.isHolding(Items.OBSIDIAN)) {
                        if (this.switchCooldown > 0) {
                           this.switchCooldown--;
                           return;
                        }

                        this.switchCooldown = this.switchDelay.getInt();
                        InventoryUtils.selectItem(Items.OBSIDIAN);
                        return;
                     }

                     if (this.client.player.isHolding(Items.OBSIDIAN)) {
                        if (this.placeCooldown > 0) {
                           this.placeCooldown--;
                           return;
                        }

                        WorldUtils.interactBlock(blockHit, true);
                        this.placeCooldown = this.placeDelay.getInt();
                        this.obsidianReady = true;
                     }
                  }
               }

               if (this.obsidianReady) {
                  if (!this.client.player.isHolding(Items.END_CRYSTAL) && !this.switchedToCrystal) {
                     if (this.switchCooldown > 0) {
                        this.switchCooldown--;
                        return;
                     }

                     this.switchedToCrystal = InventoryUtils.selectItem(Items.END_CRYSTAL);
                     this.switchCooldown = this.switchDelay.getInt();
                     return;
                  }

                  if (this.client.player.isHolding(Items.END_CRYSTAL) && !this.autoCrystal.isEnabled()) {
                     this.autoCrystal.onWorldTick((WorldTickEvent)null);
                  }
               }
            }
         }
      }
   }

   @Subscribe
   public void onItemUse(ItemUseEvent event) {
      if (this.armed) {
         ItemStack mainHand = this.client.player.getMainHandStack();
         if ((mainHand.isOf(Items.END_CRYSTAL) || mainHand.isOf(Items.OBSIDIAN)) && !KeyUtils.isKeyDown(this.activateKey.getKey())) {
            event.cancel();
         }
      }
   }

   public void resetState() {
      this.placeCooldown = this.placeDelay.getInt();
      this.switchCooldown = this.switchDelay.getInt();
      this.armed = false;
      this.obsidianReady = false;
      this.switchedToCrystal = false;
   }

   @Subscribe
   public void onAttack(AttackEvent event) {
      if (this.armed) {
         if (this.client.player.getMainHandStack().isOf(Items.END_CRYSTAL) && !KeyUtils.isKeyDown(this.activateKey.getKey())) {
            event.cancel();
         }
      }
   }
}
