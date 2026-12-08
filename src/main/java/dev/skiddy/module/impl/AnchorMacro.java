package dev.skiddy.module.impl;

import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.InventoryUtils;
import dev.skiddy.util.KeyUtils;
import dev.skiddy.util.WorldUtils;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Items;
import net.minecraft.item.ShieldItem;
import net.minecraft.util.hit.BlockHitResult;
import org.lwjgl.glfw.GLFW;

public class AnchorMacro extends Module {
   private NumberSetting switchDelay;
   private NumberSetting glowstoneDelay;
   private NumberSetting explodeDelay;
   private NumberSetting totemSlot;
   private int switchWaited = 0;
   private int glowstoneWaited = 0;
   private int explodeWaited = 0;

   @Override
   public void init() {
      this.setModuleInfo(225, -1, ModuleCategory.COMBAT);
      this.switchDelay = new NumberSetting(63, 0.0, 20.0, 0.0, 1.0);
      this.glowstoneDelay = new NumberSetting(221, 0.0, 20.0, 0.0, 1.0);
      this.explodeDelay = new NumberSetting(22, 0.0, 20.0, 0.0, 1.0);
      this.totemSlot = new NumberSetting(131, 1.0, 9.0, 1.0, 1.0);
      this.addSettings(new Setting[]{this.switchDelay, this.glowstoneDelay, this.explodeDelay, this.totemSlot});
   }

   @Override
   public void onEnable() {
      this.resetDelays();
      super.onEnable();
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.currentScreen == null) {
         if (!this.isBusy()) {
            if (KeyUtils.isKeyDown(1)) {
               this.step();
            }
         }
      }
   }

   private boolean isBusy() {
      boolean holdingFood = this.client.player.getMainHandStack().getItem().getComponents().contains(DataComponentTypes.FOOD)
         || this.client.player.getOffHandStack().getItem().getComponents().contains(DataComponentTypes.FOOD);
      boolean holdingShield = this.client.player.getMainHandStack().getItem() instanceof ShieldItem
         || this.client.player.getOffHandStack().getItem() instanceof ShieldItem;
      boolean rightMouseDown = GLFW.glfwGetMouseButton(this.client.getWindow().getHandle(), 1) == 1;
      return (holdingFood || holdingShield) && rightMouseDown;
   }

   private void step() {
      if (this.client.crosshairTarget instanceof BlockHitResult target) {
         if (WorldUtils.isBlock(target.getBlockPos(), Blocks.RESPAWN_ANCHOR)) {
            this.client.options.useKey.setPressed(false);
            if (WorldUtils.isEmptyAnchor(target.getBlockPos())) {
               this.placeGlowstone(target);
            } else {
               if (WorldUtils.isChargedAnchor(target.getBlockPos())) {
                  this.explode(target);
               }
            }
         }
      }
   }

   private void placeGlowstone(BlockHitResult target) {
      if (!this.client.player.getMainHandStack().isOf(Items.GLOWSTONE)) {
         if (this.switchWaited < this.switchDelay.getInt()) {
            this.switchWaited++;
            return;
         }

         this.switchWaited = 0;
         InventoryUtils.selectItem(Items.GLOWSTONE);
      }

      if (this.client.player.getMainHandStack().isOf(Items.GLOWSTONE)) {
         if (this.glowstoneWaited < this.glowstoneDelay.getInt()) {
            this.glowstoneWaited++;
         } else {
            this.glowstoneWaited = 0;
            WorldUtils.interactBlock(target, true);
         }
      }
   }

   private void explode(BlockHitResult target) {
      int slot = this.totemSlot.getInt() - 1;
      if (this.client.player.getInventory().getSelectedSlot() != slot) {
         if (this.switchWaited < this.switchDelay.getInt()) {
            this.switchWaited++;
            return;
         }

         this.switchWaited = 0;
         this.client.player.getInventory().setSelectedSlot(slot);
      }

      if (this.client.player.getInventory().getSelectedSlot() == slot) {
         if (this.explodeWaited < this.explodeDelay.getInt()) {
            this.explodeWaited++;
         } else {
            this.explodeWaited = 0;
            WorldUtils.interactBlock(target, true);
         }
      }
   }

   private void resetDelays() {
      this.switchWaited = 0;
      this.glowstoneWaited = 0;
      this.explodeWaited = 0;
   }
}
