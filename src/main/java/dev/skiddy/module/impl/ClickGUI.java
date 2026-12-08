package dev.skiddy.module.impl;

import dev.skiddy.SkiddyClient;
import dev.skiddy.event.PacketReceiveEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.gui.AnimationMode;
import dev.skiddy.gui.ClickGuiScreen;
import dev.skiddy.gui.GuiScale;
import dev.skiddy.gui.Theme;
import dev.skiddy.gui.ThemePalette;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.BlurQuality;
import dev.skiddy.module.impl.mode.FontChoice;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.ColorPaletteSetting;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.network.packet.s2c.play.OpenScreenS2CPacket;

public class ClickGUI extends Module {
   public static final ColorPaletteSetting accentColor = new ColorPaletteSetting(202, 56, 160, 255, 255);
   public static final NumberSetting guiScale = new NumberSetting(57, 0.5, 1.2, 1.1, 0.1);
   public static final NumberSetting windowAlpha = new NumberSetting(109, 0.0, 255.0, 240.0, 1.0);
   public static final BooleanSetting breathing = new BooleanSetting(230, false);
   public static final BooleanSetting rgb = new BooleanSetting(83, false);
   public static final BooleanSetting background = new BooleanSetting(210, true);
   public static final EnumSetting<FontChoice> font = new EnumSetting<>(184, FontChoice.Skiddy, FontChoice.class);
   public static final EnumSetting<ThemePalette> theme = new EnumSetting<>(11, ThemePalette.SKIDDY, ThemePalette.class);
   public static final BooleanSetting blur = new BooleanSetting(139, false);
   public static final EnumSetting<BlurQuality> blurQuality = new EnumSetting<>(221, BlurQuality.Low, BlurQuality.class);
   public static final NumberSetting blurStrength = new NumberSetting(76, 1.0, 4.0, 2.5, 0.25);
   public static final NumberSetting roundness = new NumberSetting(20, 1.0, 10.0, 10.0, 1.0);
   public static final EnumSetting<AnimationMode> animations = new EnumSetting<>(146, AnimationMode.Normal, AnimationMode.class);
   public static final BooleanSetting msaa = new BooleanSetting(92, true);
   private BooleanSetting preventClose;

   @Override
   public void init() {
      this.setModuleInfo(240, 344, ModuleCategory.CLIENT);
      this.preventClose = new BooleanSetting(63, true);
      font.onChanged(ClickGUI::applyFont);
      theme.onChanged(ClickGUI::applyTheme);
      blurQuality.setVisibility(blur::isValue);
      blurStrength.setVisibility(blur::isValue);
      Setting[] settings = new Setting[]{
         guiScale, windowAlpha, background, this.preventClose, roundness, animations, msaa, font, theme, blur, blurQuality, blurStrength, rgb, accentColor
      };
      this.addSettings(settings);
      applyFontAndTheme();
   }

   public void applyLayout() {
      long value = this.getDataValue(0L);

      for (int i = 0; i < 6; i++) {
         GuiScale.LAYOUT[i] = (int)(value >>> 8 * i & 255L);
      }
   }

   private static void applyFontAndTheme() {
      FontManager.setFont(font.getValue().fontName);
      Theme.apply(theme.getValue());
   }

   @Override
   public void onEnable() {
      SkiddyClient.skiddyClient.getMailBox().refreshIfChanged();
      SkiddyClient.skiddyClient.previousScreen = this.client.currentScreen;
      Screen screen = SkiddyClient.skiddyClient.clickGuiScreen;
      if (screen != null) {
         this.client.setScreenAndRender(SkiddyClient.skiddyClient.clickGuiScreen);
         super.onEnable();
      } else {
         screen = this.client.currentScreen;
         if (screen instanceof InventoryScreen) {
            SkiddyClient.skiddyClient.openedFromInventory = true;
         }

         super.onEnable();
      }
   }

   @Override
   public void onDisable() {
      Screen screen = this.client.currentScreen;
      if (screen instanceof ClickGuiScreen) {
         SkiddyClient.skiddyClient.clickGuiScreen.close();
         this.client.setScreenAndRender(SkiddyClient.skiddyClient.previousScreen);
         SkiddyClient.skiddyClient.clickGuiScreen.onClosed();
         super.onDisable();
      } else {
         screen = this.client.currentScreen;
         if (screen instanceof InventoryScreen) {
            SkiddyClient.skiddyClient.openedFromInventory = false;
         }

         super.onDisable();
      }
   }

   @Subscribe
   public void onPacketReceive(PacketReceiveEvent event) {
      if (SkiddyClient.skiddyClient.openedFromInventory) {
         if (event.packet instanceof OpenScreenS2CPacket) {
            if (this.preventClose.isValue()) {
               event.cancel();
            }
         }
      }
   }

   private static void applyTheme() {
      Theme.apply(theme.getValue());
   }

   private static void applyFont() {
      FontManager.setFont(font.getValue().fontName);
   }
}
