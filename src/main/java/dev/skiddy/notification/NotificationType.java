package dev.skiddy.notification;

import dev.skiddy.render.color.Color;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

public enum NotificationType {
   INFO("Info", new Color(120, 170, 255, 255), Items.PAPER, SoundEvents.BLOCK_NOTE_BLOCK_HAT.value()),
   SUCCESS("Success", new Color(90, 210, 120, 255), Items.EMERALD, SoundEvents.BLOCK_NOTE_BLOCK_BELL.value()),
   WARN("Warning", new Color(245, 200, 80, 255), Items.GLOWSTONE_DUST, SoundEvents.BLOCK_NOTE_BLOCK_BASS.value()),
   ERROR("Error", new Color(240, 90, 90, 255), Items.BARRIER, SoundEvents.BLOCK_ANVIL_LAND);

   private final String displayName;
   private final Color color;
   private final Item icon;
   private final SoundEvent sound;

   NotificationType(String displayName, Color color, Item icon, SoundEvent sound) {
      this.displayName = displayName;
      this.color = color;
      this.icon = icon;
      this.sound = sound;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public Color getColor() {
      return new Color(this.color.r, this.color.g, this.color.b, this.color.a);
   }

   public ItemStack getIcon() {
      return new ItemStack(this.icon);
   }

   public SoundEvent getSound() {
      return this.sound;
   }
}
