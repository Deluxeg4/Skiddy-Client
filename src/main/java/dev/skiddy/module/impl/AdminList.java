package dev.skiddy.module.impl;

import com.mojang.authlib.GameProfile;
import dev.skiddy.event.ClientTickEvent;
import dev.skiddy.event.HudRenderEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.gui.PanelRenderer;
import dev.skiddy.hud.HudEditorRegistry;
import dev.skiddy.hud.HudSettingsPanel;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.support.AdminEntry;
import dev.skiddy.module.impl.support.SkinTexture;
import dev.skiddy.render.Renderer3D;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.svg.SvgIconBaker;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.render.text.TextRenderer;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.ColorPaletteSetting;
import dev.skiddy.setting.PositionSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.setting.StringListSetting;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.SharedConstants;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.client.util.Window;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2fStack;

public class AdminList extends Module {
   private ColorPaletteSetting accentColor;
   private static final Color TEXT = new Color(170, 173, 182, 255);
   private StringListSetting admins;
   private BooleanSetting showOffline;
   private PositionSetting position;
   private List<AdminEntry> rows = List.of();
   private final Map<String, SkinTexture> skins = new HashMap<>();
   private WeakReference<ClientPlayNetworkHandler> lastWorld = new WeakReference<>(null);
   private int refreshTicks;
   private long fontGeneration = -1L;
   private List<AdminEntry> measuredRows;
   private float titleWidth;
   private float emptyWidth;

   @Override
   public void init() {
      this.setModuleInfo(88, -1, ModuleCategory.DONUT);
      this.accentColor = new ColorPaletteSetting(41, 155, 100, 255);
      String[] admins = new String[]{
         "DrDonutt",
         "W1zoX_",
         "Itszdeath",
         "GSMusie",
         "Frwost",
         "FluffyMaster07",
         "showered",
         "Pastagamer08",
         "bautiedgar",
         "bloodspulse",
         "Munkerlich",
         "chaon",
         "Evxn",
         "RyuuI_",
         "ShyAlyy",
         "0Gsummer",
         "itsdefrealme",
         "LzouZMp5",
         "Dough4",
         "Fallerfly",
         "archivePedro",
         "evify",
         "Noah",
         "zababi",
         "Nathan"
      };
      this.admins = new StringListSetting(17, admins);
      this.showOffline = new BooleanSetting(121, false);
      this.position = new PositionSetting(62);
      Setting[] settings = new Setting[]{this.admins, this.showOffline, this.position, this.accentColor};
      this.addSettings(settings);
      HudSettingsPanel.register("AdminList", this);
      HudEditorRegistry.setListener("AdminList", this.position::set);
      this.admins.onChanged(() -> this.refreshNow());
      this.showOffline.onChanged(() -> this.refreshNow());
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.rows = List.of();
      this.refreshTicks = 0;
   }

   private void reset() {
      this.rows = List.of();
      this.skins.clear();
      this.lastWorld.clear();
      this.refreshTicks = 0;
   }

   @Subscribe
   public void onClientTick(ClientTickEvent event) {
      ClientPlayNetworkHandler networkHandler = this.client.getNetworkHandler();
      if (networkHandler == null) {
         if (!this.skins.isEmpty() || !this.rows.isEmpty()) {
            this.reset();
         }
      } else {
         if (networkHandler != this.lastWorld.get()) {
            this.reset();
            this.lastWorld = new WeakReference<>(networkHandler);
         }

         if (this.client.player == null) {
            this.rows = List.of();
            this.refreshTicks = 0;
         } else if (this.refreshTicks-- <= 0) {
            this.refreshTicks = 9;
            HashMap<String, PlayerListEntry> online = new HashMap<>();

            for (PlayerListEntry entry : networkHandler.getListedPlayerListEntries()) {
               online.put(entry.getProfile().name().toLowerCase(Locale.ROOT), entry);
            }

            ArrayList<AdminEntry> rows = new ArrayList<>();

            for (String element : this.admins.copy()) {
               String name = element.trim();
               if (!name.isEmpty()) {
                  String lowerName = name.toLowerCase(Locale.ROOT);
                  PlayerListEntry entry = online.get(lowerName);
                  if (entry != null) {
                     SkinTexture skin = this.skins.get(lowerName);
                     if (skin == null) {
                        skin = new SkinTexture(DefaultSkinHelper.getSkinTextures(entry.getProfile()).body().texturePath());
                        this.skins.put(lowerName, skin);
                     }

                     if (!skin.loaded) {
                        this.loadSkin(lowerName, skin, entry);
                     }

                     rows.add(new AdminEntry(entry.getProfile().name(), true, entry.getLatency() + "ms", skin.identifier));
                  } else if (this.showOffline.isValue()) {
                     SkinTexture skin = this.skins.computeIfAbsent(lowerName, k -> defaultSkin(name, k));
                     rows.add(new AdminEntry(name, false, "Offline", skin.identifier));
                  }
               }
            }

            rows.sort((a, adminEntry) -> onlineFirst(a, adminEntry));
            this.rows = rows;
         }
      }
   }

   private void loadSkin(String lowerName, SkinTexture skin, PlayerListEntry playerListEntry) {
      skin.loaded = true;
      GameProfile profile = playerListEntry.getProfile();
      SkinTextures defaults = DefaultSkinHelper.getSkinTextures(profile);
      skin.identifier = defaults.body().texturePath();
      boolean otherPlayer = !this.client.uuidEquals(profile.id());
      WeakReference<ClientPlayNetworkHandler> handlerRef = this.lastWorld;
      this.client
         .getSkinProvider()
         .fetchSkinTextures(profile)
         .whenComplete((result, error) -> this.onSkinDownloaded(handlerRef, lowerName, skin, otherPlayer, defaults, (Optional<SkinTextures>)result, error));
   }

   @Subscribe
   public void onHudRender(HudRenderEvent event) {
      if (this.client.player != null && this.client.getNetworkHandler() != null && this.lastWorld.get() == this.client.getNetworkHandler()) {
         TextRenderer text = TextRenderer.get();
         double scale = this.client.getWindow().getScaleFactor();
         int framebufferWidth = this.client.getWindow().getFramebufferWidth();
         int framebufferHeight = this.client.getWindow().getFramebufferHeight();
         float lineHeight = (float)text.getHeight();
         String title = "Admins";
         String emptyText = "None online";
         float padding = 12.0F;
         float iconSize = 20.0F;
         float headerHeight = 28.0F;
         float rowHeight = Math.max(lineHeight, 16.0F) + 8.0F;
         long fontVersion = FontManager.getGeneration();
         if (this.measuredRows != this.rows || this.fontGeneration != fontVersion) {
            this.measuredRows = this.rows;
            this.fontGeneration = fontVersion;
            this.titleWidth = (float)text.getWidth(title);
            this.emptyWidth = (float)text.getWidth(emptyText);

            for (int i = 0; i < this.rows.size(); i++) {
               AdminEntry row = this.rows.get(i);
               row.nameWidth = (float)text.getWidth(row.name);
               row.statusWidth = (float)text.getWidth(row.status);
            }
         }

         float contentWidth = this.rows.isEmpty() ? this.emptyWidth : 0.0F;

         for (int i = 0; i < this.rows.size(); i++) {
            AdminEntry row = this.rows.get(i);
            contentWidth = Math.max(contentWidth, 24.0F + row.nameWidth + 36.0F + row.statusWidth);
         }

         float titleWidth = iconSize + 8.0F + this.titleWidth;
         float width = Math.max(180.0F, padding * 2.0F + Math.max(contentWidth, titleWidth));
         float height = padding * 2.0F + headerHeight + Math.max(1, this.rows.size()) * rowHeight;
         Window window = this.client.getWindow();
         float x;
         if (this.position.isSet()) {
            x = (float)(this.position.resolveX(width / scale, window.getScaledWidth()) * scale);
         } else {
            x = framebufferWidth - width - (float)(5.0 * scale);
         }

         float y;
         if (this.position.isSet()) {
            y = (float)(this.position.resolveY(height / scale, window.getScaledHeight()) * scale);
         } else {
            y = (float)(120.0 * scale);
         }

         float left = Math.max(0.0F, Math.min(x, framebufferWidth - width));
         float top = Math.max(0.0F, Math.min(y, framebufferHeight - height));
         HudEditorRegistry.register(
            "AdminList", Math.round(left / (float)scale), Math.round(top / (float)scale), Math.round(width / (float)scale), Math.round(height / (float)scale)
         );
         Color background = HUD.panelColor();
         Renderer3D.useFramebufferProjection();
         PanelRenderer.drawGlass(left, top, left + width, top + height, 20.0, background);
         Color accent = this.accentColor.getColor();
         SvgIconBaker.draw("shield", left + padding, top + padding, iconSize, accent);
         text.begin();
         text.draw(title, left + padding + iconSize + 8.0F, top + padding + (iconSize - lineHeight) / 2.0F, Color.WHITE, false);
         float listTop = top + padding + headerHeight;
         if (this.rows.isEmpty()) {
            text.draw(emptyText, left + padding, listTop + (rowHeight - lineHeight) / 2.0F, TEXT, false);
         }

         for (int i = 0; i < this.rows.size(); i++) {
            AdminEntry row = this.rows.get(i);
            float rowY = listTop + i * rowHeight + (rowHeight - lineHeight) / 2.0F;
            boolean isOnline = row.online;
            text.draw(row.name, left + padding + 16.0F + 8.0F, rowY, isOnline ? Color.WHITE : TEXT, isOnline);
            text.draw(row.status, left + width - padding - row.statusWidth, rowY, isOnline ? accent : TEXT, false);
         }

         text.end();
         Renderer3D.useScaledProjection();
         Matrix3x2fStack matrices = event.context.getMatrices();
         matrices.pushMatrix();

         try {
            matrices.scale((float)(1.0 / scale));
            int headX = Math.round(left + padding);

            for (int i = 0; i < this.rows.size(); i++) {
               int headY = Math.round(listTop + i * rowHeight + (rowHeight - 16.0F) / 2.0F);
               if (headY >= framebufferHeight) {
                  break;
               }

               if (headY + 16 > 0) {
                  Identifier skinTexture = this.rows.get(i).identifier;
                  event.context.drawTexture(RenderPipelines.GUI_TEXTURED, skinTexture, headX, headY, 8.0F, 8.0F, 16, 16, 8, 8, 64, 64);
                  event.context.drawTexture(RenderPipelines.GUI_TEXTURED, skinTexture, headX, headY, 40.0F, 8.0F, 16, 16, 8, 8, 64, 64);
               }
            }
         } finally {
            matrices.popMatrix();
         }
      }
   }

   private void onSkinDownloaded(
      WeakReference<ClientPlayNetworkHandler> handlerRef,
      String lowerName,
      SkinTexture skin,
      boolean otherPlayer,
      SkinTextures defaults,
      Optional<SkinTextures> result,
      Throwable error
   ) {
      this.client.execute(() -> this.storeDownloadedSkin(handlerRef, lowerName, skin, error, result, otherPlayer, defaults));
   }

   private void storeDownloadedSkin(
      WeakReference<ClientPlayNetworkHandler> handlerRef,
      String lowerName,
      SkinTexture skin,
      Throwable error,
      Optional<SkinTextures> result,
      boolean otherPlayer,
      SkinTextures defaults
   ) {
      if (handlerRef == this.lastWorld) {
         if (handlerRef.get() == this.client.getNetworkHandler()) {
            if (this.skins.get(lowerName) == skin) {
               if (error == null && result != null && !SharedConstants.DEFAULT_SKIN_OVERRIDE) {
                  SkinTextures textures = result.filter(candidate -> isTrustedSkin(otherPlayer, candidate)).orElse(defaults);
                  skin.identifier = textures.body().texturePath();
               }
            }
         }
      }
   }

   private static boolean isTrustedSkin(boolean otherPlayer, SkinTextures textures) {
      return !otherPlayer || textures.secure();
   }

   private static int onlineFirst(AdminEntry a, AdminEntry adminEntry) {
      return Boolean.compare(!a.online, !adminEntry.online);
   }

   private static SkinTexture defaultSkin(String name, String lowerName) {
      return new SkinTexture(
         DefaultSkinHelper.getSkinTextures(UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8))).body().texturePath()
      );
   }

   private void refreshNow() {
      this.refreshTicks = 0;
   }
}
