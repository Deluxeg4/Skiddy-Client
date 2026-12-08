package dev.skiddy.module.impl;

import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.KeybindSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.InventoryUtils;
import dev.skiddy.util.KeyUtils;
import dev.skiddy.util.WorldUtils;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.BlockHitResult;

public class DoubleAnchor extends Module {
   private KeybindSetting activateKey;
   private NumberSetting switchDelay;
   private NumberSetting totemSlot;
   private int waited = 0;
   private int step = 0;
   private boolean running = false;

   @Override
   public void init() {
      this.setModuleInfo(38, -1, ModuleCategory.COMBAT);
      this.activateKey = new KeybindSetting(17, 71, false);
      this.switchDelay = new NumberSetting(116, 0.0, 20.0, 0.0, 1.0);
      this.totemSlot = new NumberSetting(177, 1.0, 9.0, 1.0, 1.0);
      Setting[] settings = new Setting[]{this.switchDelay, this.totemSlot, this.activateKey};
      this.addSettings(settings);
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.currentScreen == null) {
         if (this.client.player != null) {
            if (this.hasMaterials()) {
               if (this.running || this.isActivated()) {
                  if (!(this.client.crosshairTarget instanceof BlockHitResult blockHit && !WorldUtils.isBlock(blockHit.getBlockPos(), Blocks.AIR))) {
                     this.running = false;
                     this.resetDelay();
                  } else if (this.waited < this.switchDelay.getInt()) {
                     this.waited++;
                  } else {
                     if (this.step == 0) {
                        InventoryUtils.selectItem(Items.RESPAWN_ANCHOR);
                     } else if (this.step == 1) {
                        WorldUtils.interactBlock(blockHit, true);
                     } else if (this.step == 2) {
                        InventoryUtils.selectItem(Items.GLOWSTONE);
                     } else if (this.step == 3) {
                        WorldUtils.interactBlock(blockHit, true);
                     } else if (this.step == 4) {
                        InventoryUtils.selectItem(Items.RESPAWN_ANCHOR);
                     } else if (this.step == 5) {
                        WorldUtils.interactBlock(blockHit, true);
                        WorldUtils.interactBlock(blockHit, true);
                     } else if (this.step == 6) {
                        InventoryUtils.selectItem(Items.GLOWSTONE);
                     } else if (this.step == 7) {
                        WorldUtils.interactBlock(blockHit, true);
                     } else if (this.step == 8) {
                        InventoryUtils.selectSlot(this.totemSlot.getInt() - 1);
                     } else if (this.step == 9) {
                        WorldUtils.interactBlock(blockHit, true);
                     } else if (this.step == 10) {
                        this.running = false;
                        this.step = 0;
                        this.resetDelay();
                        return;
                     }

                     this.step++;
                  }
               }
            }
         }
      }
   }

   private boolean hasMaterials() {
      PlayerInventory inventory = this.client.player.getInventory();
      boolean hasAnchor = false;
      boolean hasGlowstone = false;
      int slotCount = (int)this.getDataValue(0L);

      for (int slot = 0; slot < slotCount; slot++) {
         ItemStack stack = inventory.getStack(slot);
         Item item = stack.getItem();
         if (item.equals(Items.RESPAWN_ANCHOR)) {
            hasAnchor = true;
         }

         if (stack.getItem().equals(Items.GLOWSTONE)) {
            hasGlowstone = true;
         }
      }

      return hasAnchor && hasGlowstone;
   }

   private boolean isActivated() {
      int keyCode = this.activateKey.getKey();
      if (keyCode != -1 && KeyUtils.isKeyDown(keyCode)) {
         this.running = true;
         return true;
      } else {
         this.resetDelay();
         return false;
      }
   }

   private void resetDelay() {
      this.waited = 0;
   }
}
