package dev.skiddy.hud.element;

import dev.skiddy.SkiddyClient;
import dev.skiddy.gui.PanelRenderer;
import dev.skiddy.hud.HudElement;
import dev.skiddy.hud.HudElementRenderer;
import dev.skiddy.module.Module;
import dev.skiddy.module.impl.ClickGUI;
import dev.skiddy.module.impl.HUD;
import dev.skiddy.module.impl.MusicHUD;
import dev.skiddy.module.impl.TargetHUD;
import dev.skiddy.render.Renderer2D;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.render.text.TextRenderer;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.PositionSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

public class HotkeysElement implements HudElement {
   private static final Color KEY_TEXT = new Color(180, 175, 170, 255);
   private static final Color ROW_BACKGROUND = new Color(255, 255, 255, 15);
   private static final Color DISABLED_TEXT = new Color(130, 130, 145, 255);
   private static final Color KEY_BACKGROUND = new Color(255, 255, 255, 24);
   private static final Color DIVIDER = new Color(255, 255, 255, 12);
   private final BooleanSetting enabled;
   private final PositionSetting position;
   private final List<HotkeyRow> rows = new ArrayList<>();
   private final Color backgroundColor = new Color(0, 0, 0, 0);
   private int rowsHash = Integer.MIN_VALUE;
   private boolean dirty;
   private long fontGeneration = -1L;

   public HotkeysElement(BooleanSetting enabled, PositionSetting position) {
      this.enabled = enabled;
      this.position = position;
   }

   @Override
   public void render(HUD hud, DrawContext context, int screenWidth, int screenHeight) {
      if (this.enabled.isValue()) {
         this.rebuildRows();
         if (!this.rows.isEmpty()) {
            TextRenderer text = TextRenderer.get();
            Color accent = hud.getColor();
            float padding = 14.0F;
            float headerHeight = 36.0F;
            float rowHeight = 30.0F;
            float nameWidth = 0.0F;
            float keyWidth = 24.0F;

            for (int i = 0; i < this.rows.size(); i++) {
               HotkeyRow row = this.rows.get(i);
               nameWidth = Math.max(nameWidth, row.nameWidth);
               keyWidth = Math.max(keyWidth, row.keyWidth + 14.0F);
            }

            float width = Math.max(190.0F, padding * 2.0F + nameWidth + keyWidth + 22.0F);
            float height = headerHeight + this.rows.size() * rowHeight + 8.0F;
            float x = hud.resolveX(this.position, 8.0F, width);
            float y = hud.resolveY(this.position, screenHeight - height - 40.0F, height);
            hud.registerElement("Hotkeys", x, y, width, height);
            PanelRenderer.drawGlass(x, y, x + width, y + height, 20.0, hud.getPanelColor());
            Renderer2D.fillRoundedRect(this.backgroundColor.set(accent).setA(28), x + 10.0F, y + 8.0F, x + 30.0F, y + 28.0F, 6.0);
            HudElementRenderer.drawIcon("keybinds", x + 13.0F, y + 11.0F, 14.0F, accent);
            text.draw("Hotkeys", x + 38.0F, y + (headerHeight - text.getHeight()) / 2.0, hud.getAccent());
            Renderer2D.fillBox(x + padding, y + headerHeight, x + width - padding, y + headerHeight + 1.0F, ROW_BACKGROUND);

            for (int i = 0; i < this.rows.size(); i++) {
               HotkeyRow row = this.rows.get(i);
               float rowY = y + headerHeight + i * rowHeight;
               double textY = rowY + (rowHeight - text.getHeight()) / 2.0;
               Renderer2D.fillRoundedRect(row.module.isEnabled() ? accent : DISABLED_TEXT, x + padding, rowY + 13.0F, x + padding + 4.0F, rowY + 17.0F, 2.0);
               text.draw(row.name, x + padding + 12.0F, textY, row.module.isEnabled() ? hud.getAccent() : KEY_TEXT);
               float keyX = x + width - padding - keyWidth;
               Renderer2D.fillRoundedRect(row.module.isEnabled() ? KEY_BACKGROUND : DIVIDER, keyX, rowY + 5.0F, keyX + keyWidth, rowY + rowHeight - 5.0F, 6.0);
               text.draw(
                  row.keyName,
                  keyX + (keyWidth - row.smallKeyWidth) / 2.0F,
                  rowY + (rowHeight - text.getHeight(false, 0.8)) / 2.0,
                  hud.getHighlight(),
                  false,
                  0.8
               );
            }
         }
      }
   }

   private void rebuildRows() {
      List<Module> modules = SkiddyClient.skiddyClient.getModuleManager().getModules();
      long fontKey = FontManager.getGeneration();
      int hash = modules.size();

      for (int i = 0; i < modules.size(); i++) {
         Module module = modules.get(i);
         int moduleHash = 31 * hash + System.identityHashCode(module);
         hash = 31 * moduleHash + module.getKeybind();
      }

      if (hash != this.rowsHash || fontKey != this.fontGeneration || this.dirty) {
         this.rowsHash = hash;
         this.fontGeneration = fontKey;
         this.rows.clear();
         this.dirty = false;

         for (int i = 0; i < modules.size(); i++) {
            Module module = modules.get(i);
            if (module.getKeybind() != -1 && !isHidden(module)) {
               String name = module.getName();
               if (name.isEmpty()) {
                  this.dirty = true;
               } else if (!name.toLowerCase(Locale.ROOT).contains("skiddy")) {
                  String keyName = keyName(module.getKeybind());
                  this.rows
                     .add(
                        new HotkeyRow(
                           module,
                           name,
                           keyName,
                           (float)TextRenderer.get().getWidth(name),
                           (float)TextRenderer.get().getWidth(keyName),
                           (float)TextRenderer.get().getWidth(keyName, false, 0.8)
                        )
                     );
               }
            }
         }
      }
   }

   private static boolean isHidden(Module module) {
      return module instanceof HUD || module instanceof MusicHUD || module instanceof TargetHUD || module instanceof ClickGUI;
   }

   private static String keyName(int keyCode) {
      try {
         String name = GLFW.glfwGetKeyName(keyCode, 0);
         if (name != null) {
            return name.substring(0, 1).toUpperCase() + name.substring(1);
         }
      } catch (Exception var2) {
      }

      switch (keyCode) {
         case 32:
            return "Space";
         case 96:
            return "Grave";
         case 256:
            return "Esc";
         case 257:
            return "Enter";
         case 258:
            return "Tab";
         case 259:
            return "Backspace";
         case 260:
            return "Insert";
         case 261:
            return "Delete";
         case 262:
            return "Right";
         case 263:
            return "Left";
         case 264:
            return "Down";
         case 265:
            return "Up";
         case 266:
            return "PgUp";
         case 267:
            return "PgDn";
         case 268:
            return "Home";
         case 269:
            return "End";
         case 280:
            return "Caps";
         case 340:
            return "LShift";
         case 341:
            return "LCtrl";
         case 342:
            return "LAlt";
         case 344:
            return "RShift";
         case 345:
            return "RCtrl";
         case 346:
            return "RAlt";
         default:
            return keyCode >= 290 && keyCode <= 314 ? "F" + (keyCode - 290 + 1) : "Key " + keyCode;
      }
   }
}
