package dev.skiddy.module.impl;

import dev.skiddy.SkiddyClient;
import dev.skiddy.event.ClientTickEvent;
import dev.skiddy.event.HudRenderEvent;
import dev.skiddy.event.MouseButtonEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.gui.Theme;
import dev.skiddy.hud.ElementAnchoring;
import dev.skiddy.hud.ElementOffset;
import dev.skiddy.hud.ElementPlacement;
import dev.skiddy.hud.HudEditorRegistry;
import dev.skiddy.hud.HudElement;
import dev.skiddy.hud.HudElementPosition;
import dev.skiddy.hud.HudModuleEntry;
import dev.skiddy.hud.HudSettingsPanel;
import dev.skiddy.hud.element.BpsElement;
import dev.skiddy.hud.element.CoordsElement;
import dev.skiddy.hud.element.HotkeysElement;
import dev.skiddy.hud.element.InfoElement;
import dev.skiddy.hud.element.ModuleListElement;
import dev.skiddy.hud.element.NotificationElement;
import dev.skiddy.hud.element.PingElement;
import dev.skiddy.hud.element.PotionsElement;
import dev.skiddy.hud.element.RadarElement;
import dev.skiddy.hud.element.TpsElement;
import dev.skiddy.hud.element.WatermarkElement;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.ModuleManager;
import dev.skiddy.module.ModuleSortMode;
import dev.skiddy.module.impl.mode.HudCorner;
import dev.skiddy.notification.NotificationType;
import dev.skiddy.render.Renderer2D;
import dev.skiddy.render.Renderer3D;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.render.text.TextRenderer;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.ColorPaletteSetting;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.PositionSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.ColorUtil;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public class HUD extends Module {
   private static HUD hUD;
   private static final Color TEXT_COLOR = Theme.tint(new Color(), 190);
   private static final Color SECONDARY_TEXT_COLOR = new Color(155, 100, 255, 255);
   private BooleanSetting watermark;
   private BooleanSetting watermarkText;
   private BooleanSetting infoBar;
   private BooleanSetting playerName;
   private BooleanSetting fps;
   private BooleanSetting time;
   private BooleanSetting ping;
   private BooleanSetting tps;
   private BooleanSetting bps;
   private BooleanSetting modules;
   private BooleanSetting coordinates;
   private BooleanSetting radar;
   private BooleanSetting potions;
   private BooleanSetting hotkeys;
   private BooleanSetting notifications;
   private NumberSetting opacity;
   private EnumSetting<ModuleSortMode> sortMode;
   private BooleanSetting rainbow;
   private NumberSetting radarSize;
   private NumberSetting radarRange;
   private NumberSetting notificationDuration;
   private EnumSetting<HudCorner> notificationCorner;
   private BooleanSetting notificationSound;
   private ColorPaletteSetting hudColor;
   private PositionSetting watermarkPosition;
   private PositionSetting infoPosition;
   private PositionSetting pingPosition;
   private PositionSetting tpsPosition;
   private PositionSetting bpsPosition;
   private PositionSetting radarPosition;
   private PositionSetting modulesPosition;
   private PositionSetting potionsPosition;
   private PositionSetting coordsPosition;
   private PositionSetting hotkeysPosition;
   private RadarElement radarElement;
   private WatermarkElement watermarkElement;
   private InfoElement infoElement;
   private CoordsElement coordsElement;
   private PingElement pingElement;
   private TpsElement tpsElement;
   private BpsElement bpsElement;
   private HotkeysElement hotkeysElement;
   private PotionsElement potionsElement;
   private ModuleListElement moduleListElement;
   private NotificationElement notificationElement;
   private HudElement[] elements;
   private final long[] tickTimes = new long[20];
   private final Color backgroundTint = new Color(0, 0, 0, 0);
   private final Color accentTint = new Color(0, 0, 0, 0);
   private final Color color = new Color(0, 0, 0, 0);
   private HudElementPosition[] positions;
   private final Map<PositionSetting, ElementOffset> moduleStates = new IdentityHashMap<>();
   private boolean toggleListenerBound;
   private int tickIndex;
   private int tickCount;
   private double serverTps = 20.0;
   private double blocksPerSecond;
   private Vec3d lastPosition;
   private float topRowX = 8.0F;
   private float secondRowX = 8.0F;
   private long fontGeneration = -1L;
   private float framebufferWidth;
   private double layoutScale;

   public static HUD get() {
      return hUD;
   }

   @Override
   public void init() {
      hUD = this;
      this.setModuleInfo(112, -1, ModuleCategory.RENDER);
      this.watermark = new BooleanSetting(195, true);
      this.watermarkText = new BooleanSetting(172, false);
      this.infoBar = new BooleanSetting(84, true);
      this.playerName = new BooleanSetting(54, true);
      this.fps = new BooleanSetting(28, true);
      this.time = new BooleanSetting(248, true);
      this.ping = new BooleanSetting(181, true);
      this.tps = new BooleanSetting(111, true);
      this.bps = new BooleanSetting(92, true);
      this.modules = new BooleanSetting(220, true);
      this.coordinates = new BooleanSetting(69, true);
      this.radar = new BooleanSetting(137, true);
      this.potions = new BooleanSetting(215, true);
      this.hotkeys = new BooleanSetting(45, true);
      this.notifications = new BooleanSetting(117, true);
      this.opacity = new NumberSetting(61, 0.0, 1.0, 0.75, 0.05F);
      this.sortMode = new EnumSetting<>(157, ModuleSortMode.LENGTH, ModuleSortMode.class);
      this.rainbow = new BooleanSetting(86, false);
      this.radarSize = new NumberSetting(234, 60.0, 200.0, 120.0, 5.0);
      this.radarRange = new NumberSetting(27, 16.0, 128.0, 64.0, 8.0);
      this.notificationDuration = new NumberSetting(26, 1000.0, 5000.0, 2500.0, 100.0);
      this.notificationCorner = new EnumSetting<>(243, HudCorner.BOTTOM_RIGHT, HudCorner.class);
      this.notificationSound = new BooleanSetting(49, false);
      this.hudColor = new ColorPaletteSetting(14, 155, 100, 255, 255);
      this.watermarkPosition = new PositionSetting(83);
      this.infoPosition = new PositionSetting(115);
      this.pingPosition = new PositionSetting(55);
      this.tpsPosition = new PositionSetting(249);
      this.bpsPosition = new PositionSetting(186);
      this.radarPosition = new PositionSetting(79);
      this.modulesPosition = new PositionSetting(147);
      this.potionsPosition = new PositionSetting(98);
      this.coordsPosition = new PositionSetting(223);
      this.hotkeysPosition = new PositionSetting(29);
      this.radarElement = new RadarElement(this.radar, this.radarSize, this.radarRange, this.opacity, this.rainbow, this.hudColor, this.radarPosition);
      this.watermarkElement = new WatermarkElement(this.watermark, this.watermarkText, this.watermarkPosition);
      this.infoElement = new InfoElement(this.infoBar, this.playerName, this.fps, this.time, this.infoPosition);
      this.coordsElement = new CoordsElement(this.coordinates, this.coordsPosition);
      this.pingElement = new PingElement(this.ping, this.pingPosition);
      this.tpsElement = new TpsElement(this.tps, this.tpsPosition);
      this.bpsElement = new BpsElement(this.bps, this.bpsPosition);
      this.hotkeysElement = new HotkeysElement(this.hotkeys, this.hotkeysPosition);
      this.potionsElement = new PotionsElement(
         this.potions, this.opacity, this.rainbow, this.hudColor, this.potionsPosition, this.radar, this.radarSize, this.radarPosition, this.coordinates
      );
      this.moduleListElement = new ModuleListElement(this.modules, this.sortMode, this.opacity, this.rainbow, this.hudColor, this.modulesPosition);
      this.notificationElement = new NotificationElement(this.notifications, this.notificationDuration, this.notificationCorner, this.notificationSound);
      this.elements = new HudElement[]{
         this.radarElement,
         this.watermarkElement,
         this.infoElement,
         this.coordsElement,
         this.pingElement,
         this.tpsElement,
         this.bpsElement,
         this.hotkeysElement,
         this.potionsElement,
         this.moduleListElement
      };
      this.positions = new HudElementPosition[]{
         new HudElementPosition("Watermark", this.watermarkPosition),
         new HudElementPosition("Info", this.infoPosition),
         new HudElementPosition("Coords", this.coordsPosition),
         new HudElementPosition("Ping", this.pingPosition),
         new HudElementPosition("TPS", this.tpsPosition),
         new HudElementPosition("BPS", this.bpsPosition)
      };
      Setting[] settings = new Setting[]{
         this.watermark,
         this.watermarkText,
         this.infoBar,
         this.playerName,
         this.fps,
         this.time,
         this.ping,
         this.tps,
         this.bps,
         this.coordinates,
         this.modules,
         this.sortMode,
         this.radar,
         this.radarSize,
         this.radarRange,
         this.potions,
         this.hotkeys,
         this.notifications,
         this.notificationDuration,
         this.notificationCorner,
         this.notificationSound,
         this.opacity,
         this.rainbow,
         this.hudColor,
         this.watermarkPosition,
         this.infoPosition,
         this.pingPosition,
         this.tpsPosition,
         this.bpsPosition,
         this.radarPosition,
         this.modulesPosition,
         this.potionsPosition,
         this.coordsPosition,
         this.hotkeysPosition
      };
      this.addSettings(settings);
      this.watermarkText.setVisibility(this.watermark::isValue);
      this.playerName.setVisibility(this.infoBar::isValue);
      this.fps.setVisibility(this.infoBar::isValue);
      this.time.setVisibility(this.infoBar::isValue);
      this.sortMode.setVisibility(this.modules::isValue);
      this.radarSize.setVisibility(this.radar::isValue);
      this.radarRange.setVisibility(this.radar::isValue);
      this.notificationDuration.setVisibility(this.notifications::isValue);
      this.notificationCorner.setVisibility(this.notifications::isValue);
      this.notificationSound.setVisibility(this.notifications::isValue);
      this.hudColor.onChanged(() -> this.disableRainbow());
      settingsGroup("Watermark", this.watermark, this.watermarkText, this.opacity);
      settingsGroup("Info", this.infoBar, this.playerName, this.fps, this.time, this.opacity);
      settingsGroup("Ping", this.ping, this.opacity);
      settingsGroup("TPS", this.tps, this.opacity);
      settingsGroup("BPS", this.bps, this.opacity);
      settingsGroup("Coords", this.coordinates, this.opacity);
      settingsGroup("Modules", this.modules, this.sortMode, this.rainbow, this.opacity);
      settingsGroup("Potions", this.potions, this.opacity);
      settingsGroup("Hotkeys", this.hotkeys, this.opacity);
      settingsGroup("Radar", this.radar, this.radarSize, this.radarRange, this.opacity);
      HudEditorRegistry.setListener("Watermark", this.watermarkPosition::set);
      HudEditorRegistry.setListener("Info", this.infoPosition::set);
      HudEditorRegistry.setListener("Ping", this.pingPosition::set);
      HudEditorRegistry.setListener("TPS", this.tpsPosition::set);
      HudEditorRegistry.setListener("BPS", this.bpsPosition::set);
      HudEditorRegistry.setListener("Radar", this.radarPosition::set);
      HudEditorRegistry.setListener("Modules", this.modulesPosition::set);
      ModuleListElement moduleList = this.moduleListElement;
      this.modulesPosition.onChanged(() -> moduleList.resetAnchor());
      HudEditorRegistry.setListener("Potions", this.potionsPosition::set);
      HudEditorRegistry.setListener("Coords", this.coordsPosition::set);
      HudEditorRegistry.setListener("Hotkeys", this.hotkeysPosition::set);
   }

   private static void settingsGroup(String element, Setting... settings) {
      HudSettingsPanel.register(element, settings);
   }

   @Override
   public void onEnable() {
      super.onEnable();
      if (!this.toggleListenerBound) {
         if (SkiddyClient.skiddyClient.getModuleManager() != null) {
            ModuleManager moduleManager = SkiddyClient.skiddyClient.getModuleManager();

            for (Module module : moduleManager.getModules()) {
               BiConsumer<Module, Boolean> listener = this::onModuleToggled;
               module.addToggleListener(listener);
            }

            this.toggleListenerBound = true;
         }
      }
   }

   public void notify(String title, String message, ItemStack stack, Color color, long time) {
      if (this.notifications.isValue() && this.isEnabled()) {
         this.notificationElement.show(title, message, stack, time);
      }
   }

   public void notify(NotificationType type, String title, String message, ItemStack stack) {
      if (this.notifications.isValue() && this.isEnabled()) {
         this.notificationElement.show(type, title, message, stack);
      }
   }

   public void notifyAlways(NotificationType type, String title, String message, ItemStack stack) {
      this.notificationElement.showAlways(type, title, message, stack);
   }

   private void onModuleToggled(Module module, boolean enabled) {
      this.moduleListElement.onToggle(module, enabled);
      if (!(module instanceof HUD) && !(module instanceof MusicHUD) && !(module instanceof TargetHUD) && !(module instanceof ClickGUI)) {
         String name = module.getName();
         String lowerName = name.toLowerCase(Locale.ROOT);
         if (!lowerName.contains("skiddy+") && !lowerName.contains("skiddy +")) {
            if (this.notifications.isValue() && this.isEnabled()) {
               HudModuleEntry notification = new HudModuleEntry(name, enabled, module.getModuleCategory());
               this.notificationElement.onModuleToggle(notification);
            }
         }
      }
   }

   @Subscribe
   public void onClientTick(ClientTickEvent event) {
      long now = System.currentTimeMillis();
      this.tickTimes[this.tickIndex % 20] = now;
      this.tickIndex++;
      this.tickCount++;
      if (this.tickCount >= 20) {
         long elapsed = now - this.tickTimes[this.tickIndex % 20];
         if (elapsed > 0L) {
            this.serverTps = Math.min(20.0, 19000.0 / elapsed);
         }
      }

      if (this.client.player != null) {
         Vec3d position = this.client.player.getEntityPos();
         if (this.lastPosition != null) {
            double dx = position.x - this.lastPosition.x;
            double dz = position.z - this.lastPosition.z;
            this.blocksPerSecond = Math.sqrt(dx * dx + dz * dz) * 20.0;
         }

         this.lastPosition = position;
      }
   }

   @Subscribe
   public void onHudRender(HudRenderEvent event) {
      if (this.isEnabled() && this.client.currentScreen != SkiddyClient.skiddyClient.clickGuiScreen) {
         DrawContext context = event.context;
         Renderer3D.useFramebufferProjection();
         int width = this.client.getWindow().getFramebufferWidth();
         int height = this.client.getWindow().getFramebufferHeight();
         TextRenderer.get().begin();
         Renderer2D.COLORED.beginBatch();

         try {
            this.updateLayout(width);
            this.topRowX = 8.0F;
            this.secondRowX = 8.0F;
            Theme.tint(this.backgroundTint, (int)(this.opacity.getFloat() * 255.0F));
            this.color.set(this.rainbow.isValue() ? ColorUtil.rainbow(2, 255) : this.hudColor.getColor());

            for (HudElement element : this.elements) {
               element.render(this, context, width, height);
            }
         } finally {
            Renderer2D.COLORED.endBatch();
            TextRenderer.get().end();
         }

         Renderer3D.useScaledProjection();
      }
   }

   @Subscribe(priority = 4)
   public void onHudRenderLate(HudRenderEvent event) {
      if (this.isEnabled() && this.client.currentScreen != SkiddyClient.skiddyClient.clickGuiScreen) {
         this.render(event);
      }
   }

   public void render(HudRenderEvent event) {
      DrawContext context = event.context;
      Renderer3D.useFramebufferProjection();
      this.color.set(this.rainbow.isValue() ? ColorUtil.rainbow(2, 255) : this.hudColor.getColor());
      TextRenderer.get().begin();
      Renderer2D.COLORED.beginBatch();

      try {
         this.notificationElement.render(this, context, this.client.getWindow().getFramebufferWidth(), this.client.getWindow().getFramebufferHeight());
      } finally {
         Renderer2D.COLORED.endBatch();
         TextRenderer.get().end();
      }

      Renderer3D.useScaledProjection();
   }

   @Subscribe
   public void onMouseButton(MouseButtonEvent event) {
      if (this.isEnabled()) {
         this.notificationElement.onMouseButton(event);
      }
   }

   public float resolveX(PositionSetting position, float fallback, float width) {
      if (!position.isSet()) {
         return fallback;
      }

      double scale = this.client.getWindow().getScaleFactor();
      return (float)(position.resolveX(width / scale, this.client.getWindow().getScaledWidth()) * scale);
   }

   public float resolveY(PositionSetting position, float fallback, float height) {
      if (!position.isSet()) {
         return fallback;
      }

      double scale = this.client.getWindow().getScaleFactor();
      return (float)(position.resolveY(height / scale, this.client.getWindow().getScaledHeight()) * scale);
   }

   public float nextTopRowX(float width) {
      float x = this.topRowX;
      this.topRowX += width + 4.0F;
      return x;
   }

   public float nextSecondRowX(float width) {
      float x = this.secondRowX;
      this.secondRowX += width + 4.0F;
      return x;
   }

   public void registerElement(String name, float x, float y, float width, float height) {
      double scale = this.client.getWindow().getScaleFactor();
      HudEditorRegistry.register(
         name, Math.round((float)(x / scale)), Math.round((float)(y / scale)), Math.round((float)(width / scale)), Math.round((float)(height / scale))
      );
   }

   public void layoutElement(
      String name, PositionSetting position, float x, float y, float width, float baseWidth, String primaryText, String secondaryText, String tertiaryText
   ) {
      HudElementPosition pill = this.position(name);
      pill.x = x;
      pill.y = y;
      pill.width = width;
      pill.baseWidth = baseWidth;
      pill.primaryText = primaryText;
      pill.secondaryText = secondaryText;
      pill.tertiaryText = tertiaryText;
      pill.customPosition = position.isSet();
      pill.visible = true;
   }

   public Color getBackgroundTint() {
      return this.backgroundTint;
   }

   public Color getColor() {
      return this.color;
   }

   public Color getAccent() {
      return this.color;
   }

   public Color getHighlight() {
      return this.color;
   }

   public int getFaintColor() {
      return Color.fromRGBA(this.color.r, this.color.g, this.color.b, 90);
   }

   public double getServerTps() {
      return this.serverTps;
   }

   public double getBlocksPerSecond() {
      return this.blocksPerSecond;
   }

   public Color getPanelColor() {
      return Theme.tint(this.accentTint, (int)(this.opacity.getFloat() * 255.0F));
   }

   public Color getTextColor() {
      return this.rainbow.isValue() ? ColorUtil.rainbow(2, 255) : this.hudColor.getColor();
   }

   public static Color panelColor() {
      HUD hud = get();
      return hud != null ? hud.getPanelColor() : TEXT_COLOR;
   }

   public static Color textColor() {
      HUD hud = get();
      return hud != null ? hud.getTextColor() : SECONDARY_TEXT_COLOR;
   }

   private void updateLayout(float framebufferWidth) {
      long fontVersion = FontManager.getGeneration();
      double scale = this.client.getWindow().getScaleFactor();
      if (this.fontGeneration != fontVersion && this.fontGeneration >= 0L && this.layoutScale == scale) {
         ArrayList<ElementPlacement> stored = new ArrayList<>(this.positions.length);
         ArrayList<ElementPlacement> current = new ArrayList<>(this.positions.length);
         float topX = 8.0F;
         float secondX = 8.0F;

         for (HudElementPosition pill : this.positions) {
            if (pill.visible && this.isShown(pill.name)) {
               float width = pill.baseWidth + textWidth(pill.primaryText) + textWidth(pill.secondaryText) + textWidth(pill.tertiaryText);
               boolean topRow = pill.name.equals("Watermark") || pill.name.equals("Info");
               float x = this.resolveX(pill.positionSetting, topRow ? topX : secondX, width);
               float y = this.resolveY(pill.positionSetting, topRow ? 8.0F : 42.0F, 26.0F);
               ElementOffset moved = this.moduleStates.get(pill.positionSetting);
               float offset = moved != null
                     && pill.positionSetting.isSet()
                     && moved.x == Math.round((float)(x / scale))
                     && moved.y == Math.round((float)(y / scale))
                  ? moved.offset
                  : 0.0F;
               if (offset == 0.0F) {
                  this.moduleStates.remove(pill.positionSetting);
               }

               stored.add(new ElementPlacement(pill.name, pill.x + offset, pill.y, pill.width, pill.customPosition));
               current.add(new ElementPlacement(pill.name, x + offset, y, width, pill.positionSetting.isSet()));
               if (topRow) {
                  topX += width + 4.0F;
               } else {
                  secondX += width + 4.0F;
               }
            }
         }

         List<ElementPlacement> layout = ElementAnchoring.reanchor(stored, current, this.framebufferWidth, framebufferWidth);
         this.layoutArmor(layout, scale);
      }

      this.fontGeneration = fontVersion;
      this.framebufferWidth = framebufferWidth;
      this.layoutScale = scale;
   }

   private void layoutArmor(List<ElementPlacement> layout, double scale) {
      for (ElementPlacement element : layout) {
         if (element.custom()) {
            HudElementPosition pill = this.position(element.id());
            int x = Math.round((float)(element.x() / scale));
            int y = Math.round((float)(element.y() / scale));
            int width = Math.round((float)(element.width() / scale));
            int height = Math.round((float)(26.0 / scale));
            if (x != pill.positionSetting.resolveX(width, this.client.getWindow().getScaledWidth())
               || y != pill.positionSetting.resolveY(height, this.client.getWindow().getScaledHeight())) {
               if (pill.positionSetting.hasScreenSize()) {
                  pill.positionSetting.set(x, y, width, height);
               } else {
                  pill.positionSetting.set(x, y);
               }
            }

            this.moduleStates.put(pill.positionSetting, new ElementOffset(x, y, (float)(element.x() - x * scale)));
         }
      }
   }

   private boolean isShown(String name) {
      return switch (name) {
         case "Watermark" -> this.watermark.isValue();
         case "Info" -> this.infoBar.isValue() && (this.playerName.isValue() || this.fps.isValue() || this.time.isValue());
         case "Coords" -> this.coordinates.isValue() && this.client.player != null;
         case "Ping" -> this.ping.isValue();
         case "TPS" -> this.tps.isValue();
         case "BPS" -> this.bps.isValue();
         default -> false;
      };
   }

   private HudElementPosition position(String name) {
      return switch (name) {
         case "Watermark" -> this.positions[0];
         case "Info" -> this.positions[1];
         case "Coords" -> this.positions[2];
         case "Ping" -> this.positions[3];
         case "TPS" -> this.positions[4];
         case "BPS" -> this.positions[5];
         default -> throw new IllegalArgumentException("Unknown HUD pill: " + name);
      };
   }

   private static float textWidth(String text) {
      return text == null ? 0.0F : (int)TextRenderer.get().getWidth(text);
   }

   public static void cancelVanillaEffects(CallbackInfo ci) {
      HUD hud = get();
      if (hud != null && hud.isEnabled()) {
         ci.cancel();
      }
   }

   private void disableRainbow() {
      this.rainbow.setValue(false);
   }
}
