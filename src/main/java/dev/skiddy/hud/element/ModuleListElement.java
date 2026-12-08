package dev.skiddy.hud.element;

import dev.skiddy.SkiddyClient;
import dev.skiddy.gui.GlassRenderer;
import dev.skiddy.hud.HudElement;
import dev.skiddy.hud.HudElementRenderer;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.ModuleSortMode;
import dev.skiddy.module.impl.HUD;
import dev.skiddy.module.impl.HudModuleState;
import dev.skiddy.render.Renderer2D;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.render.text.TextRenderer;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.ColorPaletteSetting;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.PositionSetting;
import dev.skiddy.util.ColorUtil;
import dev.skiddy.util.NumberUtil;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.Window;

public class ModuleListElement implements HudElement {
   private static final Comparator<ModuleListEntry> BY_LENGTH = Comparator.comparingDouble(ModuleListEntry::sortWidth)
      .reversed()
      .thenComparing(ModuleListEntry::name);
   private static final Comparator<ModuleListEntry> ALPHABETICAL = Comparator.comparing(ModuleListEntry::name);
   private static final Comparator<ModuleListEntry> BY_CATEGORY = Comparator.<ModuleListEntry, ModuleCategory>comparing(entry -> category(entry))
      .thenComparing(ModuleListEntry::name);
   private final BooleanSetting enabledSetting;
   private final EnumSetting<ModuleSortMode> sortModeSetting;
   private final NumberSetting opacitySetting;
   private final BooleanSetting rainbowSetting;
   private final ColorPaletteSetting colorSetting;
   private final PositionSetting positionSetting;
   private final Map<Module, HudModuleState> states = new IdentityHashMap<>();
   private final List<ModuleListEntry> entries = new ArrayList<>();
   private final Color backgroundColor = new Color(0, 0, 0, 0);
   private final Color lineColor = new Color(0, 0, 0, 0);
   private final Color nameColor = new Color(0, 0, 0, 0);
   private int entriesHash = Integer.MIN_VALUE;
   private long fontGeneration = -1L;
   private ModuleSortMode moduleSortMode;
   private boolean dirty;
   private double anchorRight = Double.NaN;
   private int anchorScreenWidth;
   private static final String NAME = "Modules";
   private static final long NO_FONT_GENERATION = -1L;

   public ModuleListElement(
      BooleanSetting enabledSetting,
      EnumSetting<ModuleSortMode> sortModeSetting,
      NumberSetting opacitySetting,
      BooleanSetting rainbowSetting,
      ColorPaletteSetting colorSetting,
      PositionSetting positionSetting
   ) {
      this.enabledSetting = enabledSetting;
      this.sortModeSetting = sortModeSetting;
      this.opacitySetting = opacitySetting;
      this.rainbowSetting = rainbowSetting;
      this.colorSetting = colorSetting;
      this.positionSetting = positionSetting;
   }

   @Override
   public void render(HUD hud, DrawContext context, int screenWidth, int screenHeight) {
      if (this.enabledSetting.isValue()) {
         this.rebuildEntries();
         TextRenderer font = TextRenderer.get();
         int count = this.entries.size();
         float padding = 8.0F;
         float rowHeight = 20.0F;
         float animationSpeed = 10.0F;
         this.animate(animationSpeed);
         float maxWidth = 0.0F;

         for (int i = 0; i < count; i++) {
            maxWidth = Math.max(maxWidth, this.entries.get(i).width + padding * 2.0F);
         }

         float height = this.entries.isEmpty() ? 20.0F : this.entries.size() * (rowHeight + 2.0F);
         float x = this.resolveX(maxWidth, screenWidth);
         float y = hud.resolveY(this.positionSetting, 8.0F, height);
         hud.registerElement("Modules", x, y, maxWidth, height);
         float rowY = y;
         float alpha = this.opacitySetting.getFloat() * 255.0F;
         float right = x + maxWidth;

         for (int i = 0; i < count; i++) {
            ModuleListEntry entry = this.entries.get(i);
            HudModuleState state = this.states.get(entry.name);
            float slide = state != null ? state.slide : 1.0F;
            float fade = state != null ? state.fade : 1.0F;
            float slideOffset = (maxWidth + 10.0F) * (1.0F - slide);
            float left = right - entry.width - padding * 2.0F + slideOffset;
            Color background = this.backgroundColor.set(30, 30, 40, (int)(alpha * fade));
            GlassRenderer.drawPanel(
               left,
               rowY,
               right + slideOffset,
               rowY + rowHeight,
               3.0,
               3.0,
               3.0,
               3.0,
               background,
               HudElementRenderer.TRANSPARENT,
               HudElementRenderer.TRANSPARENT,
               0.0,
               false
            );
            rowY += rowHeight + 2.0F;
         }

         rowY = y;

         for (int i = 0; i < count; i++) {
            ModuleListEntry entry = this.entries.get(i);
            HudModuleState state = this.states.get(entry.module);
            float slide = state != null ? state.slide : 1.0F;
            float fade = state != null ? state.fade : 1.0F;
            float baseLeft = right - entry.width - padding * 2.0F;
            float slideOffset = (maxWidth + 10.0F) * (1.0F - slide);
            float left = baseLeft + slideOffset;
            float barX = right + slideOffset;
            Color accent = this.rainbowSetting.isValue() ? ColorUtil.rainbow(2 + i * 5, 255) : this.colorSetting.getColor();

            for (int line = 0; line < 3; line++) {
               int lineColor = this.lineColor.set(accent).setA((int)((255 - line * 60) * fade)).getPacked();
               Renderer2D.fillBox((int)barX - 3 + line, (int)rowY, (int)barX - 2 + line, (int)(rowY + rowHeight), lineColor);
            }

            Color textColor = hud.getAccent();
            double textY = rowY + rowHeight / 2.0 - font.centerOffset(entry.text, 1.0);
            Color nameColor = this.nameColor.set(textColor).setA((int)(textColor.a * fade));
            font.draw(entry.text, left + padding, textY, nameColor, false);
            rowY += rowHeight + 2.0F;
         }
      }
   }

   public void onToggle(Module module, boolean active) {
      HudModuleState state = this.states.get(module);
      if (state == null) {
         state = new HudModuleState();
         this.states.put(module, state);
      }

      state.active = active;
      if (active) {
         state.removed = false;
      }
   }

   public void resetAnchor() {
      this.anchorRight = Double.NaN;
   }

   private void animate(float speed) {
      for (int i = 0; i < this.entries.size(); i++) {
         ModuleListEntry entry = this.entries.get(i);
         HudModuleState state = this.states.get(entry.module);
         if (state == null) {
            state = new HudModuleState();
            this.states.put(entry.module, state);
         }

         state.slide = NumberUtil.smoothApproach(state.slide, 1.0F, speed);
         state.fade = NumberUtil.smoothApproach(state.fade, 1.0F, speed);
      }

      if (this.states.size() > this.entries.size()) {
         Iterator<Entry<Module, HudModuleState>> iterator = this.states.entrySet().iterator();

         while (iterator.hasNext()) {
            Entry<Module, HudModuleState> mapEntry = iterator.next();
            if (!this.contains(mapEntry.getKey())) {
               HudModuleState state = mapEntry.getValue();
               state.slide = NumberUtil.smoothApproach(state.slide, 0.0F, speed);
               state.fade = NumberUtil.smoothApproach(state.fade, 0.0F, speed);
               if (state.slide < 0.02F && state.fade < 0.02F) {
                  iterator.remove();
               }
            }
         }
      }
   }

   private void rebuildEntries() {
      List<Module> modules = SkiddyClient.skiddyClient.getModuleManager().getModules();
      long fontId = FontManager.getGeneration();
      int hash = Long.hashCode(fontId);
      int enabledCount = 0;

      for (int i = 0; i < modules.size(); i++) {
         Module module = modules.get(i);
         if (module.isEnabled()) {
            hash += System.identityHashCode(module);
            enabledCount++;
         }
      }

      hash += enabledCount;
      ModuleSortMode sortMode = this.sortModeSetting.getValue();
      if (hash != this.entriesHash || fontId != this.fontGeneration || sortMode != this.moduleSortMode || this.dirty) {
         this.entriesHash = hash;
         this.fontGeneration = fontId;
         this.moduleSortMode = sortMode;
         this.entries.clear();
         this.dirty = false;

         for (int i = 0; i < modules.size(); i++) {
            Module module = modules.get(i);
            if (module.isEnabled()) {
               String name = module.getName();
               if (name.isEmpty()) {
                  this.dirty = true;
               }

               String lowerName = name.toLowerCase(Locale.ROOT);
               this.entries
                  .add(new ModuleListEntry(module, name, lowerName, (float)TextRenderer.get().getWidth(name), (float)TextRenderer.get().getWidth(lowerName)));
            }
         }

         this.entries.sort(comparator(sortMode));
      }
   }

   private static Comparator<ModuleListEntry> comparator(ModuleSortMode moduleSortMode) {
      return switch (moduleSortMode) {
         case LENGTH -> BY_LENGTH;
         case ALPHABETICAL -> ALPHABETICAL;
         case CATEGORY -> BY_CATEGORY;
      };
   }

   private boolean contains(Module module) {
      for (int i = 0; i < this.entries.size(); i++) {
         if (this.entries.get(i).module == module) {
            return true;
         }
      }

      return false;
   }

   private float resolveX(float width, int screenWidth) {
      if (!this.positionSetting.isSet()) {
         this.anchorRight = Double.NaN;
         return Math.max(0.0F, screenWidth - width - 8.0F);
      }

      Window window = MinecraftClient.getInstance().getWindow();
      double scale = window.getScaleFactor();
      int scaledWidth = window.getScaledWidth();
      double scaledElementWidth = width / scale;
      if (this.positionSetting.hasScreenSize()) {
         return (float)(this.positionSetting.resolveX(scaledElementWidth, scaledWidth) * scale);
      }

      if (Double.isNaN(this.anchorRight) || scaledWidth != this.anchorScreenWidth) {
         this.anchorRight = this.positionSetting.getX() + scaledElementWidth;
         this.anchorScreenWidth = scaledWidth;
      }

      double anchorRight = Math.max(scaledElementWidth, Math.min(this.anchorRight, scaledWidth));
      int left = (int)Math.round(anchorRight - scaledElementWidth);
      if (this.anchorRight <= scaledWidth && left != this.positionSetting.getX()) {
         this.positionSetting.set(left, this.positionSetting.getY());
      }

      this.anchorRight = anchorRight;
      return (float)((anchorRight - scaledElementWidth) * scale);
   }

   private static ModuleCategory category(ModuleListEntry entry) {
      return entry.module.getModuleCategory();
   }
}
