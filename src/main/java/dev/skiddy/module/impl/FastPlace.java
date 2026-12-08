package dev.skiddy.module.impl;

import dev.skiddy.event.PostItemUseEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.RangedWeaponItem;

public class FastPlace extends Module {
   private BooleanSetting onlyXp;
   private BooleanSetting blocks;
   private BooleanSetting items;
   private NumberSetting delay;

   @Override
   public void init() {
      this.setModuleInfo(178, -1, ModuleCategory.MISC);
      this.onlyXp = new BooleanSetting(229, false);
      this.blocks = new BooleanSetting(16, true);
      this.items = new BooleanSetting(91, true);
      this.delay = new NumberSetting(217, 0.0, 10.0, 0.0, 1.0);
      this.blocks.setVisibility(this::isNotOnlyXp);
      this.items.setVisibility(this::isNotOnlyXp);
      Setting[] settings = new Setting[]{this.onlyXp, this.blocks, this.items, this.delay};
      this.addSettings(settings);
   }

   @Subscribe
   public void onPostItemUse(PostItemUseEvent event) {
      ItemStack mainStack = this.client.player.getMainHandStack();
      ItemStack offStack = this.client.player.getOffHandStack();
      Item mainItem = mainStack.getItem();
      Item offItem = this.client.player.getOffHandStack().getItem();
      if (mainStack.isOf(Items.EXPERIENCE_BOTTLE) || offStack.isOf(Items.EXPERIENCE_BOTTLE) || !this.onlyXp.isValue()) {
         if (!this.onlyXp.isValue()) {
            if (!(mainItem instanceof BlockItem) && !(offItem instanceof BlockItem)) {
               if (!this.items.isValue()) {
                  return;
               }
            } else if (!this.blocks.isValue()) {
               return;
            }
         }

         if (mainItem.getComponents().get(DataComponentTypes.FOOD) == null) {
            if (offItem.getComponents().get(DataComponentTypes.FOOD) == null) {
               if (!mainStack.isOf(Items.RESPAWN_ANCHOR)
                  && !mainStack.isOf(Items.GLOWSTONE)
                  && !offStack.isOf(Items.RESPAWN_ANCHOR)
                  && !offStack.isOf(Items.GLOWSTONE)) {
                  if (!(mainItem instanceof RangedWeaponItem) && !(offItem instanceof RangedWeaponItem)) {
                     event.cooldown = this.delay.getInt();
                  }
               }
            }
         }
      }
   }

   private boolean isNotOnlyXp() {
      return !this.onlyXp.isValue();
   }
}
