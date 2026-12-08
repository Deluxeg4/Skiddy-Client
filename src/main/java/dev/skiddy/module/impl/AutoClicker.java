package dev.skiddy.module.impl;

import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.HorizontalSide;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil.Type;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.item.RangedWeaponItem;
import org.lwjgl.glfw.GLFW;

public class AutoClicker extends Module {
   private BooleanSetting onClick;
   private NumberSetting delay;
   private NumberSetting chance;
   private EnumSetting<HorizontalSide> actions;
   private long lastClickTime = 0L;

   @Override
   public void init() {
      this.setModuleInfo(142, -1, ModuleCategory.MISC);
      this.onClick = new BooleanSetting(24, true);
      this.delay = new NumberSetting(39, 0.0, 1000.0, 0.0, 1.0);
      this.chance = new NumberSetting(75, 0.0, 100.0, 100.0, 1.0);
      this.actions = new EnumSetting<>(10, HorizontalSide.Left, HorizontalSide.class);
      this.addSettings(new Setting[]{this.onClick, this.delay, this.chance, this.actions});
   }

   @Override
   public void onEnable() {
      this.lastClickTime = System.currentTimeMillis();
      super.onEnable();
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.player != null) {
         if (this.client.currentScreen == null) {
            if (this.client.crosshairTarget != null) {
               long now = System.currentTimeMillis();
               if (!((float)(now - this.lastClickTime) < this.delay.getFloat())) {
                  if (this.chance.getInt() >= this.randomInt()) {
                     if (this.actions.is(HorizontalSide.Left)) {
                        this.clickLeft();
                     }

                     if (this.actions.is(HorizontalSide.Right)) {
                        this.clickRight();
                     }
                  }
               }
            }
         }
      }
   }

   private void clickRight() {
      Item mainHand = this.client.player.getMainHandStack().getItem();
      Item offHand = this.client.player.getOffHandStack().getItem();
      if (!mainHand.getComponents().contains(DataComponentTypes.FOOD)) {
         if (!offHand.getComponents().contains(DataComponentTypes.FOOD)) {
            if (!(mainHand instanceof RangedWeaponItem)) {
               if (!(offHand instanceof RangedWeaponItem)) {
                  if (!this.onClick.isValue() || GLFW.glfwGetMouseButton(this.client.getWindow().getHandle(), 1) == 1) {
                     KeyBinding.onKeyPressed(Type.MOUSE.createFromCode(1));
                     this.lastClickTime = System.currentTimeMillis();
                  }
               }
            }
         }
      }
   }

   private void clickLeft() {
      if (this.client.crosshairTarget.getType() != net.minecraft.util.hit.HitResult.Type.BLOCK) {
         if (!this.client.player.isUsingItem()) {
            if (!this.onClick.isValue() || GLFW.glfwGetMouseButton(this.client.getWindow().getHandle(), 0) == 1) {
               KeyBinding.onKeyPressed(Type.MOUSE.createFromCode(0));
            }
         }
      }
   }

   private int randomInt() {
      int min = 1;
      int max = 100;
      return min + (int)(Math.random() * (max - min + 1));
   }
}
