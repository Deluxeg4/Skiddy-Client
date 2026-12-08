package dev.skiddy.hud.element;

import dev.skiddy.gui.PanelRenderer;
import dev.skiddy.gui.Theme;
import dev.skiddy.hud.HudElement;
import dev.skiddy.hud.HudElementRenderer;
import dev.skiddy.module.impl.HUD;
import dev.skiddy.render.Renderer2D;
import dev.skiddy.render.Renderer3D;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.render.text.TextRenderer;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.ColorPaletteSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.PositionSetting;
import dev.skiddy.util.ColorUtil;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class PotionsElement implements HudElement {
   private static final String[] ROMAN_NUMERALS = new String[]{"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
   private static final Comparator<EffectEntry> ORDER = Comparator.comparing(row -> translationKey(row));
   private final BooleanSetting enabled;
   private final NumberSetting opacity;
   private final BooleanSetting rainbowAccent;
   private final ColorPaletteSetting accentColor;
   private final PositionSetting position;
   private final BooleanSetting radarEnabled;
   private final NumberSetting radarSize;
   private final PositionSetting radarPosition;
   private final BooleanSetting showRadarTitle;
   private final List<EffectEntry> rows = new ArrayList<>();
   private final Color backgroundColor = new Color(0, 0, 0, 0);
   private final Color iconColor = new Color(0, 0, 0, 0);
   private int rowsHash = Integer.MIN_VALUE;
   private long fontGeneration = -1L;
   private float titleWidth;

   public PotionsElement(
      BooleanSetting enabled,
      NumberSetting opacity,
      BooleanSetting rainbowAccent,
      ColorPaletteSetting accentColor,
      PositionSetting position,
      BooleanSetting radarEnabled,
      NumberSetting radarSize,
      PositionSetting radarPosition,
      BooleanSetting showRadarTitle
   ) {
      this.enabled = enabled;
      this.opacity = opacity;
      this.rainbowAccent = rainbowAccent;
      this.accentColor = accentColor;
      this.position = position;
      this.radarEnabled = radarEnabled;
      this.radarSize = radarSize;
      this.radarPosition = radarPosition;
      this.showRadarTitle = showRadarTitle;
   }

   @Override
   public void render(HUD hud, DrawContext context, int screenWidth, int screenHeight) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (this.enabled.isValue() && client.player != null) {
         Collection<StatusEffectInstance> effects = client.player.getStatusEffects();
         if (!effects.isEmpty()) {
            this.rebuildRows(effects);
            Color background = Theme.tint(this.backgroundColor, (int)(this.opacity.getFloat() * 255.0F));
            Color accent = this.rainbowAccent.isValue() ? ColorUtil.rainbow(2, 255) : this.accentColor.getColor();
            float rowHeight = 22.0F;
            float padding = 8.0F;
            float gap = 14.0F;
            float nameOffset = 22.0F;
            float timeGap = 14.0F;
            float headerHeight = 28.0F;
            float iconSize = 20.0F;
            String title = "Active potions";
            float headerWidth = padding + iconSize + 7.0F + 1.0F + 7.0F + this.titleWidth + padding;
            float width = 0.0F;

            for (int i = 0; i < this.rows.size(); i++) {
               EffectEntry row = this.rows.get(i);
               row.update();
               width = Math.max(width, nameOffset + row.nameWidth + timeGap + row.durationWidth);
            }

            width = Math.max(width + padding + gap, headerWidth);
            float height = headerHeight + 3.0F + this.rows.size() * rowHeight + padding;
            int x = (int)hud.resolveX(this.position, 10.0F, width);
            int y = (int)hud.resolveY(this.position, this.resolveY(hud), height);
            hud.registerElement("Potions", x, y, width, height);
            PanelRenderer.drawGlass(x, y, x + width, y + height, 20.0, background);
            float headerCenterY = y + headerHeight / 2.0F;
            HudElementRenderer.drawIcon("potions", x + padding, headerCenterY - iconSize / 2.0F, iconSize, accent);
            float separatorX = x + padding + iconSize + 7.0F;
            Renderer2D.fillBox((int)separatorX, y + 5, (int)(separatorX + 1.0F), (int)(y + headerHeight - 5.0F), HudElementRenderer.FAINT_WHITE.getPacked());
            TextRenderer.get().draw(title, (int)(separatorX + 7.0F), (int)(headerCenterY - 8.0F), hud.getAccent(), false);
            int rowsTop = (int)(y + headerHeight + 3.0F);

            for (int i = 0; i < this.rows.size(); i++) {
               EffectEntry row = this.rows.get(i);
               int rowY = (int)(rowsTop + padding / 2.0F + i * rowHeight);
               drawIcon(context, row.icon, x, padding, rowY);
               Color rowAccent = this.rainbowAccent.isValue() ? ColorUtil.rainbow(2 + i * 5, 255) : this.accentColor.getColor();
               TextRenderer.get().draw(row.name, (int)(x + padding + nameOffset), rowY + 5, hud.getAccent(), false);
               TextRenderer.get().draw(row.durationText, (int)(x + width - row.durationWidth - gap), rowY + 5, this.iconColor.set(rowAccent).setA(180), false);
            }
         }
      }
   }

   private int resolveY(HUD hud) {
      if (this.radarEnabled.isValue()) {
         float radarSize = this.radarSize.getFloat();
         float radarY = hud.resolveY(this.radarPosition, 120.0F, radarSize * 2.0F);
         int titleHeight = this.showRadarTitle.isValue() ? 22 : 10;
         return (int)(radarY + radarSize * 2.0F + titleHeight + 30.0F);
      }

      int y = 94;
      if (this.showRadarTitle.isValue()) {
         y += 22;
      }

      return y + 30;
   }

   private static void drawIcon(DrawContext drawContext, Identifier icon, int x, float offset, int y) {
      if (icon != null) {
         MinecraftClient client = MinecraftClient.getInstance();
         Renderer3D.useScaledProjection();
         double scale = client.getWindow().getScaleFactor();
         int scaledX = (int)Math.round((x + offset) / scale);
         int scaledY = (int)Math.round(y / scale);
         int size = (int)Math.round(18.0 / scale);
         drawContext.drawGuiTexture(RenderPipelines.GUI_TEXTURED, icon, scaledX, scaledY, size, size);
         Renderer3D.useFramebufferProjection();
      }
   }

   private void rebuildRows(Collection<StatusEffectInstance> effects) {
      long fontVersion = FontManager.getGeneration();
      int hash = effects.size();

      for (StatusEffectInstance effect : effects) {
         hash = 31 * hash + System.identityHashCode(effect);
         hash = 31 * hash + effect.getAmplifier();
      }

      if (hash != this.rowsHash || fontVersion != this.fontGeneration) {
         this.rowsHash = hash;
         this.fontGeneration = fontVersion;
         this.titleWidth = (int)TextRenderer.get().getWidth("Active potions");
         this.rows.clear();

         for (StatusEffectInstance effect : effects) {
            this.rows.add(new EffectEntry(effect, effectName(effect), iconOf(effect)));
         }

         this.rows.sort(ORDER);
      }
   }

   private static Identifier iconOf(StatusEffectInstance effect) {
      Identifier id = effect.getEffectType().getKey().map(registryKey -> keyId((RegistryKey<StatusEffect>)registryKey)).orElse(null);
      return id == null ? null : Identifier.of(id.getNamespace(), "mob_effect/" + id.getPath());
   }

   static String effectName(StatusEffectInstance effect) {
      String name = Text.translatable(effect.getEffectType().value().getTranslationKey()).getString();
      int amplifier = effect.getAmplifier();
      return amplifier > 0 ? name + " " + roman(amplifier + 1) : name;
   }

   private static String roman(int level) {
      return level >= 1 && level <= ROMAN_NUMERALS.length ? ROMAN_NUMERALS[level - 1] : String.valueOf(level);
   }

   private static Identifier keyId(RegistryKey<StatusEffect> registryKey) {
      return registryKey.getValue();
   }

   private static String translationKey(EffectEntry row) {
      return row.effect.getEffectType().value().getTranslationKey();
   }
}
