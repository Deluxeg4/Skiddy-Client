package dev.skiddy.gui;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

public class SilentInventoryScreen extends InventoryScreen {
   public SilentInventoryScreen(PlayerEntity player) {
      super(player);
   }

   @Override
   public void onMouseClick(Slot slot, int slotId, int button, SlotActionType actionType) {
   }

   @Override
   public boolean mouseClicked(Click click, boolean doubled) {
      return false;
   }
}
