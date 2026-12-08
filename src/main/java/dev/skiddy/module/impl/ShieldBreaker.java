package dev.skiddy.module.impl;

import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.ShieldBreakerMode;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.KeybindSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.InventoryUtils;
import dev.skiddy.util.KeyUtils;
import dev.skiddy.util.WorldUtils;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Item;
import net.minecraft.util.Hand;

public class ShieldBreaker extends Module {
   private EnumSetting<ShieldBreakerMode> mode;
   private KeybindSetting activateKey;
   private BooleanSetting switchBack;
   private NumberSetting switchDelay;
   private int waited;
   private int previousSlot = -1;
   private boolean swappingBack = false;

   @Override
   public void init() {
      this.setModuleInfo(164, -1, ModuleCategory.COMBAT);
      this.mode = new EnumSetting<>(178, ShieldBreakerMode.Automatic, ShieldBreakerMode.class);
      this.activateKey = new KeybindSetting(237, -1, false);
      this.switchBack = new BooleanSetting(177, true);
      this.switchDelay = new NumberSetting(61, 0.0, 3.0, 0.0, 1.0);
      this.activateKey.setVisibility(this::isManual);
      this.switchDelay.setVisibility(this.switchBack::isValue);
      Setting[] settings = new Setting[]{this.mode, this.activateKey, this.switchBack, this.switchDelay};
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.reset();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.reset();
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.swappingBack && this.switchBack.isValue()) {
         this.tick();
      } else {
         boolean active = false;
         if (this.mode.getValue() == ShieldBreakerMode.Automatic) {
            active = true;
         } else if (this.mode.getValue() == ShieldBreakerMode.Manual) {
            int keyCode = this.activateKey.getKey();
            active = KeyUtils.isKeyDown(keyCode);
         }

         if (active) {
            if (this.client.targetedEntity != null) {
               if (this.client.targetedEntity instanceof PlayerEntity target) {
                  if (target.isBlocking() && !WorldUtils.isFacingAway(target)) {
                     if (this.switchBack.isValue() && this.previousSlot == -1) {
                        this.previousSlot = this.client.player.getInventory().getSelectedSlot();
                     }

                     if (InventoryUtils.selectItem(ShieldBreaker::isAxe)) {
                        this.client.interactionManager.attackEntity(this.client.player, this.client.targetedEntity);
                        this.client.player.swingHand(Hand.MAIN_HAND);
                        if (this.switchBack.isValue() && this.previousSlot != -1) {
                           this.swappingBack = true;
                           this.waited = 0;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void tick() {
      if (this.waited < this.switchDelay.getInt()) {
         this.waited++;
      } else {
         if (this.previousSlot != -1) {
            InventoryUtils.selectSlot(this.previousSlot);
         }

         this.reset();
      }
   }

   private void reset() {
      this.previousSlot = -1;
      this.waited = 0;
      this.swappingBack = false;
   }

   private static boolean isAxe(Item item) {
      return item instanceof AxeItem;
   }

   private boolean isManual() {
      return this.mode.is(ShieldBreakerMode.Manual);
   }
}
