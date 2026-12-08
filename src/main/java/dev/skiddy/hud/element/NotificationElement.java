package dev.skiddy.hud.element;

import dev.skiddy.SkiddyClient;
import dev.skiddy.event.MouseButtonEvent;
import dev.skiddy.gui.GlassRenderer;
import dev.skiddy.gui.PanelRenderer;
import dev.skiddy.hud.HudEditor;
import dev.skiddy.hud.HudEditorRegistry;
import dev.skiddy.hud.HudElement;
import dev.skiddy.hud.HudElementRenderer;
import dev.skiddy.hud.HudModuleEntry;
import dev.skiddy.hud.HudNotification;
import dev.skiddy.module.impl.HUD;
import dev.skiddy.module.impl.mode.HudCorner;
import dev.skiddy.notification.NotificationType;
import dev.skiddy.render.Renderer2D;
import dev.skiddy.render.Renderer3D;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.text.TextRenderer;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.NumberSetting;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

public class NotificationElement implements HudElement {
   public static final ItemStack ICON_COMBAT = new ItemStack(Items.NETHERITE_SWORD);
   public static final ItemStack ICON_MISC = new ItemStack(Items.REPEATER);
   public static final ItemStack ICON_DONUT = new ItemStack(Items.KELP);
   public static final ItemStack ICON_RENDER = new ItemStack(Items.ENDER_EYE);
   public static final ItemStack ICON_CLIENT = new ItemStack(Items.NETHER_STAR);
   public static final ItemStack ICON_OTHER = new ItemStack(Items.CHEST);
   private final BooleanSetting enabled;
   private final NumberSetting duration;
   private final EnumSetting<HudCorner> corner;
   private final BooleanSetting sound;
   private final List<HudNotification> active = new CopyOnWriteArrayList<>();
   private final Queue<HudNotification> queued = new ConcurrentLinkedQueue<>();
   private final float[] cardBounds = new float[20];
   private final Color backgroundColor = new Color(0, 0, 0, 0);
   private final Color barColor = new Color(0, 0, 0, 0);
   private final Color accentColor = new Color(0, 0, 0, 0);
   private final Color highlightColor = new Color(0, 0, 0, 0);
   private int cardCount;

   public NotificationElement(BooleanSetting enabled, NumberSetting duration, EnumSetting<HudCorner> corner, BooleanSetting sound) {
      this.enabled = enabled;
      this.duration = duration;
      this.corner = corner;
      this.sound = sound;
   }

   @Override
   public void render(HUD hud, DrawContext context, int screenWidth, int screenHeight) {
      this.removeExpired();

      while (this.active.size() < 5 && !this.queued.isEmpty()) {
         this.active.add(this.queued.poll());
      }

      this.cardCount = 0;
      if (!this.active.isEmpty()) {
         float width = 280.0F;
         float height = 65.0F;
         float gap = 12.0F;
         HudCorner corner = this.corner.getValue();
         boolean right = corner == HudCorner.TOP_RIGHT || corner == HudCorner.BOTTOM_RIGHT;
         boolean bottom = corner == HudCorner.BOTTOM_LEFT || corner == HudCorner.BOTTOM_RIGHT;
         float margin = 15.0F;
         float baseX = right ? screenWidth - width - margin : margin;
         float y = bottom ? screenHeight - height - margin : margin;
         double scale = MinecraftClient.getInstance().getWindow().getScaleFactor();
         int drawn = 0;

         for (int i = 0; i < this.active.size(); i++) {
            HudNotification entry = this.active.get(i);
            entry.updateFade(this.duration);
            float progress = entry.slideProgress(this.duration);
            if (!(progress <= 0.0F)) {
               float offset = (width + margin) * (1.0F - entry.fade);
               boolean centered = entry.fixedDuration && entry.type == null;
               float anchorX = centered ? (screenWidth - width) / 2.0F : baseX;
               float x = centered ? anchorX : (right ? baseX + offset : baseX - offset);
               float cardY = resolveY(anchorX, y, width, height, gap, bottom, scale);
               y = bottom ? cardY - (height + gap) : cardY + height + gap;
               this.renderCard(hud, context, entry, x, cardY, width, height, progress);
               if (drawn < 5) {
                  this.cardBounds[drawn * 4] = x;
                  this.cardBounds[drawn * 4 + 1] = cardY;
                  this.cardBounds[drawn * 4 + 2] = width;
                  this.cardBounds[drawn * 4 + 3] = height;
               }

               drawn++;
            }
         }

         this.cardCount = drawn;
      }
   }

   private static float resolveY(float x, float y, float width, float height, float gap, boolean stackUp, double scale) {
      Map<String, int[]> positions = HudEditorRegistry.positions();
      Map<String, int[]> sizes = HudEditorRegistry.sizes();

      for (int pass = 0; pass < 8; pass++) {
         boolean moved = false;

         for (String name : HudEditorRegistry.visibleElements()) {
            int[] position = positions.get(name);
            int[] size = sizes.get(name);
            if (position != null && size != null) {
               float left = (float)(position[0] * scale);
               float top = (float)(position[1] * scale);
               float right = (float)((position[0] + size[0]) * scale);
               float bottom = (float)((position[1] + size[1]) * scale);
               if (!(x >= right) && !(x + width <= left) && !(y >= bottom) && !(y + height <= top)) {
                  y = stackUp ? top - gap - height : bottom + gap;
                  moved = true;
               }
            }
         }

         if (!moved) {
            break;
         }
      }

      return y;
   }

   public void show(String title, String message, ItemStack stack, long duration) {
      if (this.enabled.isValue()) {
         this.add(HudNotification.create(title, message, stack, duration));
      }
   }

   public void show(NotificationType type, String title, String message, ItemStack stack) {
      if (this.enabled.isValue()) {
         this.add(HudNotification.create_k(type, title, message, stack));
      }
   }

   public void showAlways(NotificationType type, String title, String message, ItemStack stack) {
      this.add(HudNotification.create_k(type, title, message, stack));
   }

   public void onModuleToggle(HudModuleEntry toggle) {
      if (this.enabled.isValue()) {
         this.add(HudNotification.moduleToggle(toggle.name, toggle.enabled, toggle.moduleCategory));
      }
   }

   public void onMouseButton(MouseButtonEvent event) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (this.enabled.isValue()
         && HudEditor.isActive()
         && event.action == 1
         && event.click.button() == 0
         && client.currentScreen != SkiddyClient.skiddyClient.clickGuiScreen) {
         double scale = client.getWindow().getScaleFactor();
         float mouseX = (float)(event.click.x() * scale);
         float mouseY = (float)(event.click.y() * scale);
         int count = Math.min(this.cardCount, this.active.size());

         for (int i = 0; i < count; i++) {
            float left = this.cardBounds[i * 4];
            float top = this.cardBounds[i * 4 + 1];
            float cardWidth = this.cardBounds[i * 4 + 2];
            float cardHeight = this.cardBounds[i * 4 + 3];
            if (mouseX >= left && mouseX <= left + cardWidth && mouseY >= top && mouseY <= top + cardHeight) {
               this.active.get(i).dismissed = true;
               event.cancel();
               return;
            }
         }
      }
   }

   private void add(HudNotification entry) {
      if (this.active.size() < 5) {
         this.active.add(entry);
      } else {
         this.queued.offer(entry);
      }

      this.playSound(entry);
   }

   private void playSound(HudNotification entry) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (this.sound.isValue() && client.getSoundManager() != null) {
         SoundEvent sound = entry.type != null ? entry.type.getSound() : SoundEvents.BLOCK_NOTE_BLOCK_HAT.value();
         if (sound != null) {
            client.getSoundManager().play(PositionedSoundInstance.ui(sound, 1.0F, 0.8F));
         }
      }
   }

   private void removeExpired() {
      for (int i = this.active.size() - 1; i >= 0; i--) {
         if (this.active.get(i).isExpired(this.duration)) {
            this.active.remove(i);
         }
      }
   }

   private void renderCard(HUD hud, DrawContext drawContext, HudNotification entry, float x, float y, float width, float height, float progress) {
      PanelRenderer.drawGlass(x, y, x + width, y + height, 20.0, this.backgroundColor.set(HUD.panelColor()), progress);
      float iconX = x + 35.0F;
      float iconY = y + height / 2.0F;
      float iconRadius = 18.0F;
      GlassRenderer.drawPanel(
         iconX - iconRadius,
         iconY - iconRadius,
         iconX + iconRadius,
         iconY + iconRadius,
         iconRadius,
         iconRadius,
         iconRadius,
         iconRadius,
         entry.background(progress),
         HudElementRenderer.TRANSPARENT,
         HudElementRenderer.TRANSPARENT,
         0.0,
         false
      );
      MinecraftClient client = MinecraftClient.getInstance();
      double scale = client.getWindow().getScaleFactor();
      int itemX = (int)Math.round(iconX / scale - 8.0);
      int itemY = (int)Math.round(iconY / scale - 8.0);
      Renderer3D.useScaledProjection();
      drawContext.drawItem(entry.icon, itemX, itemY);
      Renderer3D.useFramebufferProjection();
      float barWidth = width - 32.0F;
      float barHeight = 3.0F;
      float barX = x + 16.0F;
      float barY = y + height - barHeight - 8.0F;
      Renderer2D.fillRoundedRect(this.barColor.set(30, 30, 35, (int)(150.0F * progress)), barX, barY, barX + barWidth, barY + barHeight, barHeight / 2.0F);
      float fill = barWidth * entry.remaining(this.duration);
      if (fill > 0.0F) {
         Renderer2D.fillRoundedRect(entry.accent(progress), barX, barY, barX + fill, barY + barHeight, barHeight / 2.0F);
      }

      float textWidth = width - 68.0F - 16.0F;
      entry.measure();
      drawText(entry.title, entry.titleWidth, x + 68.0F, y + 14.0F, 0.9F, textWidth, this.accentColor.set(hud.getAccent()).setA((int)(255.0F * progress)));
      drawText(
         entry.message, entry.messageWidth, x + 68.0F, y + 36.0F, 0.72F, textWidth, this.highlightColor.set(hud.getHighlight()).setA((int)(220.0F * progress))
      );
   }

   private static void drawText(String text, double textWidth, float x, float y, float scale, float maxWidth, Color color) {
      TextRenderer renderer = TextRenderer.get();
      float drawScale = scale;
      if (textWidth > maxWidth) {
         drawScale = Math.max(0.35F, (float)(scale * maxWidth / textWidth));
      }

      renderer.draw(text, x, y, color, false, drawScale);
   }
}
