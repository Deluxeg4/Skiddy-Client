package dev.skiddy.notification;

import net.minecraft.client.sound.SoundInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class ToastBuilder {
   @NotNull
   public final Text title;
   @Nullable
   public Text description;
   @Nullable
   public ItemStack icon;
   @Nullable
   public SoundInstance sound = Toast.DEFAULT_SOUND;
   public long duration = 6000L;
   private static final long DEFAULT_DURATION_MS = 6000L;

   public ToastBuilder(@NotNull String title) {
      this.title = Text.literal(title).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(Toast.TITLE_COLOR)));
   }

   public ToastBuilder description(@Nullable String text) {
      this.description = text != null && !text.trim().isEmpty()
         ? Text.literal(text).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(Toast.TEXT_COLOR)))
         : null;
      return this;
   }

   public ToastBuilder icon(@Nullable Item item) {
      this.icon = item != null ? item.getDefaultStack() : null;
      return this;
   }

   public ToastBuilder sound(@Nullable SoundInstance sound) {
      this.sound = sound;
      return this;
   }

   public ToastBuilder duration(long durationMs) {
      this.duration = Math.max(0L, durationMs);
      return this;
   }

   public Toast build() {
      return new Toast(this);
   }
}
