package dev.skiddy.notification;

import dev.skiddy.SkiddyClient;
import dev.skiddy.render.color.Color;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.toast.ToastManager;
import net.minecraft.client.toast.Toast.Visibility;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class Toast implements net.minecraft.client.toast.Toast {
   public static final int TITLE_COLOR = Color.fromRGBA(145, 61, 226, 255);
   public static final int TEXT_COLOR = Color.fromRGBA(220, 220, 220, 255);
   private static final Identifier BACKGROUND = Identifier.of("toast/advancement");
   @NotNull
   private final Text title;
   @Nullable
   private final Text description;
   @Nullable
   private final ItemStack icon;
   @Nullable
   public static final SoundInstance DEFAULT_SOUND = PositionedSoundInstance.ui(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), 1.2F, 1.0F);
   private final SoundInstance sound;
   private final long duration;
   private boolean played;
   private long shownAt = -1L;
   private Visibility visibility = Visibility.HIDE;

   Toast(ToastBuilder builder) {
      this.title = builder.title;
      this.description = builder.description;
      this.icon = builder.icon;
      this.sound = builder.sound;
      this.duration = builder.duration;
   }

   @Override
   public Visibility getVisibility() {
      return this.visibility;
   }

   @Override
   public void update(ToastManager manager, long time) {
      if (this.shownAt == -1L) {
         this.shownAt = time;
      }

      this.visibility = time - this.shownAt >= this.duration ? Visibility.HIDE : Visibility.SHOW;
      if (!this.played) {
         SkiddyClient.minecraftClient.getSoundManager().play(this.sound);
         this.played = true;
      }
   }

   @Override
   public void draw(DrawContext context, TextRenderer textRenderer, long startTime) {
      context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, BACKGROUND, 0, 0, this.getWidth(), this.getHeight());
      int textX = this.icon != null ? 28 : 12;
      int titleY = 12;
      if (this.description != null) {
         context.drawText(textRenderer, this.description, textX, 18, TEXT_COLOR, false);
         titleY = 7;
      }

      context.drawText(textRenderer, this.title, textX, titleY, TITLE_COLOR, false);
      if (this.icon != null) {
         context.drawItem(this.icon, 8, 8);
      }
   }
}
