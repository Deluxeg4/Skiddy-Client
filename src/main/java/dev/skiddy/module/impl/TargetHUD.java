package dev.skiddy.module.impl;

import dev.skiddy.animation.Animations;
import dev.skiddy.event.HudRenderEvent;
import dev.skiddy.event.PacketSendEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.PanelRenderer;
import dev.skiddy.gui.Theme;
import dev.skiddy.hud.HudEditorRegistry;
import dev.skiddy.hud.HudSettingsPanel;
import dev.skiddy.hud.element.TargetHudState;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.ColorPaletteSetting;
import dev.skiddy.setting.PositionSetting;
import dev.skiddy.setting.Setting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket.Handler;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix3x2fStack;

public class TargetHUD extends Module {
   private static final Color HEAD_BACKGROUND = new Color(255, 255, 255, 16);
   private static final Color SLOT_BACKGROUND = new Color(255, 255, 255, 13);
   private static final Color HEALTH_BACKGROUND = new Color(255, 255, 255, 24);
   private static final Color ABSORPTION = new Color(250, 205, 100);
   private ColorPaletteSetting healthColor;
   private ColorPaletteSetting nameColor;
   private BooleanSetting details;
   private BooleanSetting armor;
   private BooleanSetting effects;
   private PositionSetting position;
   private PlayerEntity target;
   private long lastHit;
   private double displayedHealth;
   private final List<Identifier> effectIcons = new ArrayList<>();
   private PlayerEntity player;
   private long nameFontGeneration = -1L;
   private double textScale = -1.0;
   private double maxWidth = -1.0;
   private String trimmedName = "";
   private int cachedDistance = Integer.MIN_VALUE;
   private String distanceText = "";
   private int latency = Integer.MIN_VALUE;
   private String pingText = "";
   private int health = Integer.MIN_VALUE;
   private String healthText = "";
   private int effectsHash = Integer.MIN_VALUE;
   private final TargetHudState distanceWidth = new TargetHudState();
   private final TargetHudState pingWidth = new TargetHudState();
   private final TargetHudState healthWidth = new TargetHudState();

   @Override
   public void init() {
      this.setModuleInfo(254, -1, ModuleCategory.RENDER);
      this.healthColor = new ColorPaletteSetting(41, 75, 210, 135);
      this.nameColor = new ColorPaletteSetting(138, 255, 255, 255);
      this.details = new BooleanSetting(235, true);
      this.armor = new BooleanSetting(76, true);
      this.effects = new BooleanSetting(173, true);
      this.position = new PositionSetting(62);
      Setting[] settings = new Setting[]{this.details, this.armor, this.effects, this.healthColor, this.nameColor, this.position};
      this.addSettings(settings);
      HudSettingsPanel.register("Target HUD", this);
      HudEditorRegistry.setListener("Target HUD", this.position::set);
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.target = null;
   }

   @Subscribe
   public void onHudRender(HudRenderEvent event) {
      if (this.target != null
         && this.client.player != null
         && this.target.isAlive()
         && this.target.getEntityWorld() == this.client.world
         && !(this.client.player.distanceTo(this.target) >= 50.0F)
         && System.currentTimeMillis() - this.lastHit <= 10000L) {
         int effectCount = this.effects.isValue() ? Math.min(11, this.target.getStatusEffects().size()) : 0;
         int height = effectCount > 0 ? 68 : 50;
         int x = this.position.isSet() ? this.position.resolveX(180, this.client.getWindow().getScaledWidth()) : 50;
         int y = this.position.isSet() ? this.position.resolveY(height, this.client.getWindow().getScaledHeight()) : 50;
         HudEditorRegistry.register("Target HUD", x, y, 180, height);
         double scale = this.client.getWindow().getScaleFactor();
         double textScale = scale / 2.0;
         double maxHealth = Math.max(1.0F, this.target.getMaxHealth());
         double health = Math.max(0.0, Math.min(maxHealth, this.target.getHealth()));
         this.displayedHealth = Animations.approach(this.displayedHealth, health, 0.14);
         double absorption = Math.max(0.0F, this.target.getAbsorptionAmount());
         PlayerListEntry playerListEntry = this.client.getNetworkHandler() == null
            ? null
            : this.client.getNetworkHandler().getPlayerListEntry(this.target.getUuid());
         GuiRenderer renderer = GuiRenderer.INSTANCE;
         renderer.begin(event.context);
         PanelRenderer.drawGlass(x * scale, y * scale, (x + 180) * scale, (y + 50) * scale, 12.0 * scale, HUD.panelColor());
         renderer.fillRoundedRect(HEAD_BACKGROUND, (x + 3) * scale, (y + 3) * scale, (x + 35) * scale, (y + 35) * scale, 6.0 * scale);
         String distanceText = this.details.isValue() ? this.distanceText(this.target.distanceTo(this.client.player)) : "";
         double distanceWidth = this.distanceWidth.measureWidth(renderer, distanceText, textScale * 0.8);
         double nameMaxWidth = 135.0 * scale - (distanceText.isEmpty() ? 0.0 : distanceWidth + 6.0 * scale);
         String name = this.trimmedName(renderer, this.target, textScale, nameMaxWidth);
         renderer.drawText(name, (x + 40) * scale, (y + 5) * scale, this.nameColor.getColor(), textScale);
         renderer.drawText(distanceText, (x + 175) * scale - distanceWidth, (y + 6) * scale, Theme.TEXT_SECONDARY, textScale * 0.8);
         if (this.details.isValue()) {
            String pingText = this.pingText(playerListEntry == null ? Integer.MIN_VALUE : playerListEntry.getLatency());
            double pingWidth = this.pingWidth.measureWidth(renderer, pingText, textScale * 0.65);
            renderer.drawText(pingText, (x + 19) * scale - pingWidth / 2.0, (y + 39) * scale, Theme.TEXT_SECONDARY, textScale * 0.65);
         }

         if (this.armor.isValue()) {
            for (int slot = 0; slot < 6; slot++) {
               renderer.fillRoundedRect(
                  SLOT_BACKGROUND, (x + 39 + slot * 18) * scale, (y + 16) * scale, (x + 53 + slot * 18) * scale, (y + 30) * scale, 3.0 * scale
               );
            }
         }

         double barX = (x + 40) * scale;
         double barY = (y + 36) * scale;
         double barWidth = 135.0 * scale;
         renderer.fillRoundedRect(HEALTH_BACKGROUND, barX, barY, barX + barWidth, barY + 9.0 * scale, 4.0 * scale);
         double healthWidth = barWidth * Math.max(0.0, Math.min(1.0, this.displayedHealth / maxHealth));
         if (healthWidth > 0.0) {
            renderer.fillRoundedRect(this.healthColor.getColor(), barX, barY, barX + healthWidth, barY + 9.0 * scale, Math.min(4.0 * scale, healthWidth / 2.0));
         }

         double absorptionWidth = Math.min(barWidth, barWidth * absorption / maxHealth);
         if (absorptionWidth > 0.0) {
            renderer.fillRoundedRect(ABSORPTION, barX + barWidth - absorptionWidth, barY + 6.0 * scale, barX + barWidth, barY + 9.0 * scale, 1.5 * scale);
         }

         String healthText = this.healthText((int)Math.round(health + absorption));
         renderer.drawText(
            healthText,
            barX + (barWidth - this.healthWidth.measureWidth(renderer, healthText, textScale * 0.75)) / 2.0,
            barY + scale,
            Color.WHITE,
            true,
            textScale * 0.75
         );
         renderer.end();
         Identifier skin = playerListEntry == null
            ? DefaultSkinHelper.getSkinTextures(this.target.getUuid()).body().texturePath()
            : playerListEntry.getSkinTextures().body().texturePath();
         event.context.drawTexture(RenderPipelines.GUI_TEXTURED, skin, x + 5, y + 5, 8.0F, 8.0F, 28, 28, 8, 8, 64, 64);
         event.context.drawTexture(RenderPipelines.GUI_TEXTURED, skin, x + 5, y + 5, 40.0F, 8.0F, 28, 28, 8, 8, 64, 64);
         if (this.armor.isValue()) {
            Matrix3x2fStack matrices = event.context.getMatrices();

            for (int slot = 0; slot < 6; slot++) {
               ItemStack stack = this.equipment(this.target, slot);
               if (!stack.isEmpty()) {
                  matrices.pushMatrix();

                  try {
                     matrices.translate(x + 40 + slot * 18, y + 17);
                     matrices.scale(0.75F, 0.75F);
                     event.context.drawItem(stack, 0, 0);
                     event.context.drawStackOverlay(this.client.textRenderer, stack, 0, 0);
                  } finally {
                     matrices.popMatrix();
                  }
               }
            }
         }

         if (this.effects.isValue()) {
            this.rebuildStatusEffect();
            int index = 0;

            for (Identifier icon : this.effectIcons) {
               event.context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, icon, x + index * 16, y + 52, 14, 14);
               index++;
            }
         }
      } else {
         this.target = null;
      }
   }

   private String distanceText(double distance) {
      int tenths = (int)Math.round(distance * 10.0);
      if (tenths != this.cachedDistance) {
         this.cachedDistance = tenths;
         this.distanceText = tenths / 10 + "." + Math.abs(tenths % 10) + "m";
      }

      return this.distanceText;
   }

   private String pingText(int latency) {
      if (latency != this.latency) {
         this.latency = latency;
         this.pingText = latency == Integer.MIN_VALUE ? "-- ms" : latency + "ms";
      }

      return this.pingText;
   }

   private String healthText(int health) {
      if (health != this.health) {
         this.health = health;
         this.healthText = health + " HP";
      }

      return this.healthText;
   }

   private String trimmedName(GuiRenderer renderer, PlayerEntity player, double textScale, double maxWidth) {
      long fontVersion = FontManager.getGeneration();
      if (this.player == player && this.nameFontGeneration == fontVersion && this.textScale == textScale && this.maxWidth == maxWidth) {
         return this.trimmedName;
      }

      this.player = player;
      this.nameFontGeneration = fontVersion;
      this.textScale = textScale;
      this.maxWidth = maxWidth;
      this.trimmedName = player.getName().getString();
      if (renderer.textWidth(this.trimmedName, textScale) <= maxWidth) {
         return this.trimmedName;
      }

      while (!this.trimmedName.isEmpty() && renderer.textWidth(this.trimmedName + "..", textScale) > maxWidth) {
         this.trimmedName = this.trimmedName.substring(0, this.trimmedName.offsetByCodePoints(this.trimmedName.length(), -1));
      }

      this.trimmedName = this.trimmedName + "..";
      return this.trimmedName;
   }

   private ItemStack equipment(PlayerEntity player, int slot) {
      return switch (slot) {
         case 0 -> player.getMainHandStack();
         case 1 -> player.getEquippedStack(EquipmentSlot.HEAD);
         case 2 -> player.getEquippedStack(EquipmentSlot.CHEST);
         case 3 -> player.getEquippedStack(EquipmentSlot.LEGS);
         case 4 -> player.getEquippedStack(EquipmentSlot.FEET);
         default -> player.getOffHandStack();
      };
   }

   private void rebuildStatusEffect() {
      int hash = this.target.getStatusEffects().size();

      for (StatusEffectInstance effect : this.target.getStatusEffects()) {
         hash = 31 * hash + System.identityHashCode(effect.getEffectType().value());
      }

      if (hash != this.effectsHash) {
         this.effectsHash = hash;
         this.effectIcons.clear();

         for (StatusEffectInstance effect : this.target.getStatusEffects()) {
            if (this.effectIcons.size() >= 11) {
               break;
            }

            Identifier id = effect.getEffectType().getKey().map(registryKey -> keyId((RegistryKey<StatusEffect>)registryKey)).orElse(null);
            if (id != null) {
               this.effectIcons.add(Identifier.of(id.getNamespace(), "mob_effect/" + id.getPath()));
            }
         }
      }
   }

   @Subscribe
   public void onPacketSend(PacketSendEvent event) {
      Packet<?> packet = event.packet;
      if (packet instanceof PlayerInteractEntityC2SPacket) {
         ((PlayerInteractEntityC2SPacket)packet).handle(new TargetHUD.AttackPacketVisitor());
      }
   }

   private static Identifier keyId(RegistryKey<StatusEffect> registryKey) {
      return registryKey.getValue();
   }

   public void onAttack(PlayerEntity player) {
      if (this.target != player) {
         this.target = player;
         this.displayedHealth = player.getHealth();
      }

      this.lastHit = System.currentTimeMillis();
   }

   private class AttackPacketVisitor implements Handler {
      @Override
      public void interact(Hand hand) {
      }

      @Override
      public void interactAt(Hand hand, Vec3d pos) {
      }

      @Override
      public void attack() {
         MinecraftClient client = TargetHUD.this.client;
         if (client.crosshairTarget != null && client.crosshairTarget.getType() == Type.ENTITY) {
            if (((EntityHitResult)client.crosshairTarget).getEntity() instanceof PlayerEntity player) {
               TargetHUD.this.onAttack(player);
            }
         } else {
            if (client.targetedEntity instanceof PlayerEntity player) {
               TargetHUD.this.onAttack(player);
            }
         }
      }
   }
}
