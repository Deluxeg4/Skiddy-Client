package dev.skiddy.module.impl;

import dev.skiddy.event.HudRenderEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.InventoryUtils;
import net.minecraft.item.Items;

public class AutoDoubleHand extends Module {
   private BooleanSetting checkShield;
   private BooleanSetting onPop;
   private BooleanSetting onHealth;
   private BooleanSetting doubleHandOnAir;
   private NumberSetting health;
   private boolean healthSwitched;
   private boolean offhandSwitched;
   private boolean airSwitched;

   @Override
   public void init() {
      this.setModuleInfo(120, -1, ModuleCategory.COMBAT);
      this.checkShield = new BooleanSetting(243, false);
      this.onPop = new BooleanSetting(115, false);
      this.onHealth = new BooleanSetting(216, false);
      this.doubleHandOnAir = new BooleanSetting(92, false);
      this.health = new NumberSetting(34, 1.0, 20.0, 2.0, 1.0);
      this.health.setVisibility(this.onHealth::isValue);
      Setting[] settings = new Setting[]{this.checkShield, this.onPop, this.onHealth, this.health, this.doubleHandOnAir};
      this.addSettings(settings);
      this.healthSwitched = false;
      this.offhandSwitched = false;
      this.airSwitched = false;
   }

   @Subscribe
   public void onHudRender(HudRenderEvent event) {
      if (this.client.player != null) {
         this.client.player.getInventory();
         if (!this.checkShield.isValue() || !this.client.player.isBlocking()) {
            if (this.client.player.getOffHandStack().getItem() != Items.TOTEM_OF_UNDYING && this.onPop.isValue() && !this.offhandSwitched) {
               this.offhandSwitched = true;
               InventoryUtils.selectItem(Items.TOTEM_OF_UNDYING);
            }

            if (this.client.player.getOffHandStack().getItem() == Items.TOTEM_OF_UNDYING) {
               this.offhandSwitched = false;
            }

            if (this.client.player.getHealth() <= this.health.getValue() && this.onHealth.isValue() && !this.healthSwitched) {
               this.healthSwitched = true;
               InventoryUtils.selectItem(Items.TOTEM_OF_UNDYING);
            }

            if (this.client.player.getHealth() > this.health.getValue()) {
               this.healthSwitched = false;
            }

            if (!this.client.player.isOnGround() && this.doubleHandOnAir.isValue() && !this.airSwitched) {
               this.airSwitched = true;
               InventoryUtils.selectItem(Items.TOTEM_OF_UNDYING);
            }

            if (this.client.player.isOnGround()) {
               this.airSwitched = false;
            }
         }
      }
   }
}
