package dev.skiddy.module.impl;

import dev.skiddy.animation.Animations;
import dev.skiddy.event.HudRenderEvent;
import dev.skiddy.event.MouseButtonEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.gui.AnimationMode;
import dev.skiddy.gui.GlassRenderer;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.PanelRenderer;
import dev.skiddy.gui.Theme;
import dev.skiddy.hud.HudEditor;
import dev.skiddy.hud.HudEditorRegistry;
import dev.skiddy.hud.HudSettingsPanel;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.music.AlbumArtLoader;
import dev.skiddy.music.MediaAction;
import dev.skiddy.music.MediaSnapshot;
import dev.skiddy.music.MediaSource;
import dev.skiddy.music.MusicHudMediaListener;
import dev.skiddy.music.MusicHudTrackState;
import dev.skiddy.music.MusicSourceOption;
import dev.skiddy.music.MusicVisualizerStyle;
import dev.skiddy.music.PlaybackClock;
import dev.skiddy.music.lyrics.Lyrics;
import dev.skiddy.music.lyrics.LyricsClient;
import dev.skiddy.music.lyrics.LyricsTiming;
import dev.skiddy.render.Renderer3D;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.svg.SvgIconBaker;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.render.text.TextRenderer;
import dev.skiddy.render.text.VanillaTextRenderer;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.ColorPaletteSetting;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.PositionSetting;
import dev.skiddy.setting.Setting;
import java.net.http.HttpClient;
import java.net.http.HttpClient.Redirect;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.Window;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class MusicHUD extends Module {
   private static final Color BUTTON_FILL = new Color(22, 22, 28, 150);
   private static final Color BUTTON_BORDER = new Color(255, 255, 255, 40);
   private static final Color BUTTON_HIGHLIGHT = new Color(255, 255, 255, 8);
   private static final Color ICON = new Color(225, 225, 225);
   private static final Color TRACK_BAR = new Color(255, 255, 255, 40);
   private static final Color COVER_PLACEHOLDER = new Color(25, 34, 28);
   private static final Color PROGRESS_BACKGROUND = new Color(255, 255, 255, 32);
   private static final Color PROGRESS_FILL = new Color(184, 151, 220);
   private static final Color SUBTITLE = new Color(215, 215, 225);
   private static final Color REMAINING_TIME = new Color(130, 130, 145, 90);
   private final Color headerTint = new Color(0, 0, 0, 0);
   private final Color lyricsColor = new Color(0, 0, 0, 0);
   private final Color hoverColor = new Color(0, 0, 0, 0);
   private final Color textColor = new Color(0, 0, 0, 0);
   private final int[][] buttonBounds = new int[][]{new int[4], new int[4], new int[4]};
   private ColorPaletteSetting accentColor;
   private ColorPaletteSetting lyricColor;
   private EnumSetting<MediaSource> platform;
   private BooleanSetting dynamicIsland;
   private NumberSetting size;
   private BooleanSetting controls;
   private EnumSetting<MusicVisualizerStyle> progressStyle;
   private BooleanSetting showLyrics;
   private double lyricsHeight;
   private double previousLyricsHeight;
   private double previousLineHeight;
   private final List<MusicSourceOption> previousLines = new ArrayList<>();
   private int lineIndex = Integer.MIN_VALUE;
   private int wrapWidth;
   private long wrapFontGeneration = -1L;
   private Lyrics lyrics;
   private final List<MusicSourceOption> wrappedLines = new ArrayList<>();
   private long animationStart;
   private PositionSetting position;
   private final MusicHudTrackState compactTitleWidth = new MusicHudTrackState(this);
   private final MusicHudTrackState compactArtistWidth = new MusicHudTrackState(this);
   private final MusicHudTrackState titleWidth = new MusicHudTrackState(this);
   private final MusicHudTrackState artistWidth = new MusicHudTrackState(this);
   private final MusicHudTrackState elapsedWidth = new MusicHudTrackState(this);
   private final MusicHudTrackState remainingWidth = new MusicHudTrackState(this);
   private final MusicHudTrackState timeWidth = new MusicHudTrackState(this);
   private int elapsedSeconds = -1;
   private int formattedDuration = -1;
   private String elapsedText = "";
   private String remainingText = "";
   private String timeText = "";
   private String lyricsStatus;
   private long lyricsStatusSeconds = Long.MIN_VALUE;
   private String lyricsStatusText = "";
   private int previousButtonX;
   private int playButtonX;
   private int nextButtonX;
   private int buttonY;
   private int buttonWidth;
   private int buttonHeight;
   private boolean buttonsVisible;
   private volatile String title = "";
   private volatile String artist = "";
   private volatile int durationSeconds = 0;
   private volatile boolean hasTrack = false;
   private volatile boolean paused = false;
   private final PlaybackClock playbackClock = new PlaybackClock();
   private String album = "";
   private long durationMs;
   private long lastTimestamp;
   private String trackKey = "";
   private static final Color PANEL = new Color(34, 34, 44, 175);
   private static final ItemStack itemStack = new ItemStack(Items.MUSIC_DISC_PIGSTEP);
   private final HttpClient httpClient = HttpClient.newBuilder().followRedirects(Redirect.NORMAL).connectTimeout(Duration.ofSeconds(5L)).build();
   private LyricsClient lyricsClient;
   public AlbumArtLoader albumArtLoader;
   private SpotifyHUD spotifyHUD;
   private double wrapScale = -1.0;

   @Override
   public void init() {
      this.setModuleInfo(34, -1, ModuleCategory.RENDER);
      this.animationStart = System.nanoTime();
      this.lyricsClient = new LyricsClient(this.httpClient);
      this.albumArtLoader = new AlbumArtLoader();
      this.spotifyHUD = new SpotifyHUD(new MusicHudMediaListener(this));
      this.accentColor = new ColorPaletteSetting(14, 29, 185, 84);
      this.lyricColor = new ColorPaletteSetting(41, 245, 245, 250);
      this.platform = new EnumSetting<>(106, MediaSource.Spotify, MediaSource.class);
      this.dynamicIsland = new BooleanSetting(138, false);
      this.size = new NumberSetting(101, 0.5, 2.0, 0.85, 0.05);
      this.controls = new BooleanSetting(173, false);
      this.progressStyle = new EnumSetting<>(235, MusicVisualizerStyle.Bar, MusicVisualizerStyle.class);
      this.showLyrics = new BooleanSetting(76, false);
      this.position = new PositionSetting(224);
      Setting[] settings = new Setting[]{
         this.platform, this.dynamicIsland, this.size, this.controls, this.progressStyle, this.showLyrics, this.accentColor, this.lyricColor, this.position
      };
      this.addSettings(settings);
      HudSettingsPanel.register("MusicHud", this);
      this.lyricColor.setVisibility(this.showLyrics::isValue);
      this.platform.onChanged(() -> this.onPlatformChanged());
      this.showLyrics.onChanged(() -> this.onLyricsToggled());
      this.progressStyle.setVisibility(this::isCompact);
      HudEditorRegistry.setListener("MusicHud", this.position::set);
   }

   private void onPlatformChanged() {
      if (this.isEnabled()) {
         this.spotifyHUD.start(this.platform.getValue());
      }

      this.albumArtLoader.setTrack("", "", "");
      this.resetPlayback();
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.albumArtLoader.activate();
      this.resetPlayback();
      this.spotifyHUD.start(this.platform.getValue());
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.spotifyHUD.stop();
      this.albumArtLoader.deactivate();
      this.resetPlayback();
      this.resetLyrics();
      this.buttonsVisible = false;
      HudEditorRegistry.setHitRects("MusicHud", (int[][])null);
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.world != null) {
         this.spotifyHUD.ensureRunning(this.platform.getValue());
         if (this.hasTrack) {
            this.albumArtLoader.tick();
         }

         if (this.showLyrics.isValue() && this.hasTrack && !this.title.isEmpty()) {
            this.requestLyrics();
         }
      }
   }

   private void resetPlayback() {
      this.playbackClock.reset();
      this.lastTimestamp = 0L;
      this.durationMs = 0L;
      this.durationSeconds = 0;
      this.hasTrack = false;
      this.paused = false;
      this.trackKey = "";
      this.title = "";
      this.artist = "";
      this.album = "";
   }

   private void resetLyrics() {
      this.lyricsClient.clear();
      this.lyricsHeight = 0.0;
      this.resetLyricsAnimation();
   }

   private void resetLyricsAnimation() {
      this.previousLyricsHeight = 0.0;
      this.previousLineHeight = 0.0;
      this.lyrics = null;
      this.lineIndex = Integer.MIN_VALUE;
      this.wrappedLines.clear();
      this.previousLines.clear();
   }

   private void requestLyrics() {
      if (this.durationMs > 0L) {
         this.lyricsClient.request(this.title, this.artist, this.album, this.durationMs / 1000.0);
      }
   }

   private long positionMs() {
      return this.playbackClock.positionAt(System.nanoTime());
   }

   private String formatTime(int totalSeconds) {
      if (totalSeconds < 0) {
         totalSeconds = 0;
      }

      int seconds = totalSeconds % 60;
      int minutes = totalSeconds / 60;
      return minutes + (seconds < 10 ? ":0" : ":") + seconds;
   }

   private void drawScrollingText(
      DrawContext context, String text, MusicHudTrackState widthCache, float x, float y, int maxWidth, int color, boolean shadow, float scale
   ) {
      int textWidth = widthCache.width(text);
      if (textWidth <= maxWidth) {
         this.drawText(text, x, y, color, shadow, scale);
      } else {
         int clipLeft = (int)Math.floor(x);
         int clipRight = (int)Math.ceil(x + maxWidth * scale);
         int clipTop = (int)Math.floor(y);
         int clipBottom = (int)Math.ceil(y + 9.0F * scale);
         double guiScale = this.client.getWindow().getScaleFactor();
         GuiRenderer.INSTANCE
            .pushScissorRectangle(clipLeft * guiScale, clipTop * guiScale, (clipRight - clipLeft) * guiScale, (clipBottom - clipTop + 1) * guiScale);
         float scrollOffset = this.scrollOffset(textWidth - maxWidth);
         this.drawText(text, x - scrollOffset * scale, y, color, shadow, scale);
         GuiRenderer.INSTANCE.popScissorRectangle();
      }
   }

   private float scrollOffset(float overflow) {
      if (ClickGUI.animations.is(AnimationMode.Off)) {
         return 0.0F;
      }

      float scrollDuration = overflow / 16.0F;
      if (scrollDuration <= 1.0E-4F) {
         return 0.0F;
      }

      float time = (float)((System.nanoTime() - this.animationStart) / 1.0E9 % ((scrollDuration + 1.5F) * 2.0F));
      if (time < 1.5F) {
         return 0.0F;
      }

      time -= 1.5F;
      if (time < scrollDuration) {
         return overflow * (time / scrollDuration);
      }

      time -= scrollDuration;
      return time < 1.5F ? overflow : overflow * (1.0F - (time - 1.5F) / scrollDuration);
   }

   @Subscribe
   public void onHudRender(HudRenderEvent event) {
      this.buttonsVisible = false;
      HudEditorRegistry.setHitRects("MusicHud", (int[][])null);
      if (this.client.world != null && this.hasTrack && !this.title.isEmpty()) {
         DrawContext context = event.context;
         int screenWidth = this.client.getWindow().getScaledWidth();
         int screenHeight = this.client.getWindow().getScaledHeight();
         if (screenWidth >= 100 && screenHeight >= 100) {
            int fontHeight = (int)Math.ceil(TextRenderer.get().getHeight(false, 0.5));
            String title = this.title;
            String artist = this.artist.isEmpty() ? "" : this.artist;
            float scale = (float)this.size.getValue() * (this.dynamicIsland.isValue() ? 0.7F : 1.0F);
            if (TextRenderer.get() instanceof VanillaTextRenderer) {
               double guiScale = this.client.getWindow().getScaleFactor();
               scale = (float)(Math.max(1L, Math.round(scale * guiScale)) / guiScale);
            }

            if (this.dynamicIsland.isValue()) {
               this.renderPanel(context, screenWidth, screenHeight, fontHeight, scale, title, artist);
            } else {
               int padding = (int)(6.0F * scale);
               int coverGap = (int)(8.0F * scale);
               int iconSize = (int)(14.0F * scale);
               float lineHeight = fontHeight * scale;
               int lineGap = (int)(4.0F * scale);
               int smallGap = (int)(2.0F * scale);
               int coverSize = Math.round(lineHeight * 3.0F) + lineGap + smallGap;
               int textColumnWidth = (int)(124.0F * scale);
               int titleMaxWidth = 104;
               int artistMaxWidth = 124;
               long positionMs = this.positionMs();
               this.updateTimeTexts((int)(positionMs / 1000L));
               String elapsed = this.elapsedText;
               String remaining = this.remainingText;
               int elapsedWidth = (int)(this.elapsedWidth.width(elapsed) * scale);
               int remainingWidth = (int)(this.remainingWidth.width(remaining) * scale);
               int panelWidth = Math.max(
                  padding + coverSize + coverGap + textColumnWidth + padding, padding + elapsedWidth + (int)(60.0F * scale) + remainingWidth + padding
               );
               int headerHeight = Math.max(coverSize, coverSize);
               int controlsHeight = (int)((this.controls.isValue() ? 14 : 9) * scale);
               int baseHeight = padding + headerHeight + lineGap + controlsHeight + padding;
               Lyrics lyrics = this.showLyrics.isValue() ? this.lyricsClient.getLyrics() : Lyrics.EMPTY;
               int lineIndex = lyrics.lineAt(positionMs);
               boolean showInterlude = LyricsTiming.isInterlude(lyrics, lineIndex);
               this.wrapLyrics(lyrics, lineIndex, panelWidth - 2 * padding, scale);
               int visibleLines = Math.min(3, this.wrappedLines.size());
               double targetLyricsHeight = !this.showLyrics.isValue() || lyrics.lines().isEmpty()
                  ? 0.0
                  : (showInterlude ? 36.0F * scale : (visibleLines * (fontHeight + 5) + 10) * scale);
               this.lyricsHeight = Animations.approach(this.lyricsHeight, targetLyricsHeight, 0.16);
               int panelHeight = baseHeight + (int)Math.round(this.lyricsHeight);
               int x = this.position.isSet() ? this.position.resolveX(panelWidth, screenWidth) : screenWidth - panelWidth - 5;
               int y = this.position.isSet() ? this.position.resolveY(panelHeight, screenHeight) : screenHeight - panelHeight - 5;
               int left = Math.max(0, Math.min(x, screenWidth - panelWidth));
               int top = Math.max(0, Math.min(y, screenHeight - panelHeight));
               HudEditorRegistry.register("MusicHud", left, top, panelWidth, panelHeight);
               int coverX = left + padding;
               int coverY = top + padding;
               int iconX = left + panelWidth - padding - iconSize;
               int controlsY = top + baseHeight - padding - controlsHeight;
               int timeGap = (int)(6.0F * scale);
               int barLeft = left + padding + elapsedWidth + timeGap;
               int barRight = left + panelWidth - padding - remainingWidth - timeGap;
               boolean showControls = this.controls.isValue();
               if (showControls) {
                  this.layoutButtons(barLeft, controlsY, barRight, controlsY + controlsHeight, scale);
               } else {
                  this.buttonsVisible = false;
                  HudEditorRegistry.setHitRects("MusicHud", (int[][])null);
               }

               Renderer3D.useFramebufferProjection();
               double guiScale = this.client.getWindow().getScaleFactor();
               PanelRenderer.drawPanel(
                  left * guiScale, top * guiScale, (left + panelWidth) * guiScale, (top + panelHeight) * guiScale, 10.0 * scale * guiScale, PANEL
               );
               boolean soundCloud = this.platform.getValue() == MediaSource.SoundCloud;
               SvgIconBaker.draw(
                  soundCloud ? "soundcloud" : "spotify",
                  (float)(iconX * guiScale),
                  (float)(coverY * guiScale),
                  (float)(iconSize * guiScale),
                  this.accentColor.getColor()
               );
               if (showControls && this.buttonsVisible) {
                  this.renderButtons(guiScale);
               }

               Renderer3D.useScaledProjection();
               if (this.albumArtLoader.getRoundedTexture() != null) {
                  context.drawTexture(
                     RenderPipelines.GUI_TEXTURED,
                     this.albumArtLoader.getRoundedTexture(),
                     coverX,
                     coverY,
                     0.0F,
                     0.0F,
                     coverSize,
                     coverSize,
                     coverSize,
                     coverSize
                  );
               } else {
                  context.fill(coverX, coverY, coverX + coverSize, coverY + coverSize, -14803418);
                  context.drawItem(itemStack, coverX + (coverSize - 16) / 2, coverY + (coverSize - 16) / 2);
               }

               if (this.paused) {
                  int centerX = coverX + coverSize / 2;
                  int centerY = coverY + coverSize / 2;
                  int pauseHeight = Math.max(4, (int)(12.0F * scale));
                  int pauseBarWidth = Math.max(2, (int)(3.0F * scale));
                  int pauseHalfGap = Math.max(1, (int)(2.0F * scale));
                  context.fill(centerX - pauseHalfGap - pauseBarWidth, centerY - pauseHeight / 2, centerX - pauseHalfGap, centerY + pauseHeight / 2, -1);
                  context.fill(centerX + pauseHalfGap, centerY - pauseHeight / 2, centerX + pauseHalfGap + pauseBarWidth, centerY + pauseHeight / 2, -1);
               }

               GuiRenderer.INSTANCE.begin(context);
               float textX = coverX + coverSize + coverGap;
               float textY = coverY;
               this.drawText(this.paused ? "paused" : "now playing", textX, textY, -3421230, false, scale);
               this.drawScrollingText(context, title, this.compactTitleWidth, textX, textY + lineHeight + lineGap, titleMaxWidth, -1, true, scale);
               this.drawScrollingText(
                  context, artist, this.compactArtistWidth, textX, textY + lineHeight * 2.0F + lineGap + smallGap, artistMaxWidth, -3421230, false, scale
               );
               float timeY = controlsY + (controlsHeight - lineHeight) / 2.0F + 1.0F;
               this.drawText(elapsed, left + padding, timeY, -1, false, scale);
               this.drawText(remaining, left + panelWidth - padding - remainingWidth, timeY, -3421230, false, scale);
               if (!showControls && barRight > barLeft + 8) {
                  double positionMsDouble = positionMs;
                  float progress = this.durationSeconds > 0 ? (float)(positionMsDouble / (this.durationSeconds * 1000.0)) : 0.0F;
                  if (this.progressStyle.is(MusicVisualizerStyle.Bar)) {
                     double barCenterY = (controlsY + controlsHeight / 2.0) * guiScale;
                     GuiRenderer renderer = GuiRenderer.INSTANCE;
                     renderer.fillRoundedRect(TRACK_BAR, barLeft * guiScale, barCenterY - guiScale, barRight * guiScale, barCenterY + guiScale, guiScale);
                     if (progress > 0.0F) {
                        renderer.fillRoundedRect(
                           this.accentColor.getColor(),
                           barLeft * guiScale,
                           barCenterY - guiScale,
                           (barLeft + (barRight - barLeft) * Math.max(0.0F, Math.min(1.0F, progress))) * guiScale,
                           barCenterY + guiScale,
                           guiScale
                        );
                     }
                  } else {
                     this.drawProgressBar(barLeft, controlsY, barRight, controlsY + controlsHeight, progress);
                  }
               }

               if (this.lyricsHeight > 1.0 && !lyrics.lines().isEmpty()) {
                  if (showInterlude) {
                     this.renderLyricLines(
                        lyrics, lineIndex, positionMs, left + padding, top + baseHeight, panelWidth - 2 * padding, (float)this.lyricsHeight - padding, scale
                     );
                  } else {
                     this.renderLyrics(
                        lyrics,
                        positionMs,
                        left + padding,
                        top + baseHeight + 2.0F * scale,
                        panelWidth - 2 * padding,
                        (float)this.lyricsHeight - padding,
                        scale
                     );
                  }
               }

               GuiRenderer.INSTANCE.end();
            }
         }
      }
   }

   private void renderPanel(DrawContext context, int screenWidth, int screenHeight, int fontHeight, float scale, String title, String artist) {
      int border = Math.max(1, Math.round(3.0F * scale));
      int inset = Math.round(14.0F * scale);
      int lineStep = fontHeight + 2;
      int coverSize = Math.round((lineStep * 3 + 2) * scale);
      int headerHeight = coverSize + 2 * border;
      int textMaxWidth = 124;
      int panelWidth = border + coverSize + Math.round((5 + textMaxWidth + 29) * scale);
      int controlsHeight = this.controls.isValue() ? Math.round(21.0F * scale) : 0;
      int baseHeight = headerHeight + controlsHeight;
      long positionMs = this.positionMs();
      this.updateTimeTexts((int)(positionMs / 1000L));
      String timeText = this.timeText;
      double progress = this.durationSeconds > 0 ? positionMs / (this.durationSeconds * 1000.0) : 0.0;
      Lyrics lyrics = this.showLyrics.isValue() ? this.lyricsClient.getLyrics() : Lyrics.EMPTY;
      int lineIndex = lyrics.lineAt(positionMs);
      boolean showInterlude = LyricsTiming.isInterlude(lyrics, lineIndex);
      this.wrapLyrics(lyrics, lineIndex, panelWidth - 2 * inset, scale);
      int visibleLines = Math.min(3, this.wrappedLines.size());
      double targetLyricsHeight = !this.showLyrics.isValue() || lyrics.lines().isEmpty()
         ? 0.0
         : (showInterlude ? 36.0F * scale : (visibleLines * (fontHeight + 5) + 10) * scale);
      this.lyricsHeight = Animations.approach(this.lyricsHeight, targetLyricsHeight, 0.16);
      int panelHeight = baseHeight + (int)Math.round(this.lyricsHeight);
      int x = this.position.isSet() ? this.position.resolveX(panelWidth, screenWidth) : screenWidth - panelWidth - 5;
      int y = this.position.isSet() ? this.position.resolveY(panelHeight, screenHeight) : screenHeight - panelHeight - 5;
      x = Math.max(0, Math.min(x, screenWidth - panelWidth));
      y = Math.max(0, Math.min(y, screenHeight - panelHeight));
      HudEditorRegistry.register("MusicHud", x, y, panelWidth, panelHeight);
      if (this.controls.isValue()) {
         this.layoutButtons(x + inset, y + headerHeight, x + panelWidth - inset, y + headerHeight + Math.round(14.0F * scale), scale);
      }

      double guiScale = this.client.getWindow().getScaleFactor();
      Renderer3D.useFramebufferProjection();

      try {
         PanelRenderer.drawGlass(
            x * guiScale,
            y * guiScale,
            (x + panelWidth) * guiScale,
            (y + panelHeight) * guiScale,
            headerHeight * guiScale / 2.0,
            Theme.tint(this.headerTint, 235)
         );
         if (this.buttonsVisible) {
            this.renderButtons(guiScale);
         }
      } finally {
         Renderer3D.useScaledProjection();
      }

      int coverX = x + border;
      int coverY = y + border;
      if (this.albumArtLoader.getCircleTexture() != null) {
         context.drawTexture(
            RenderPipelines.GUI_TEXTURED, this.albumArtLoader.getCircleTexture(), coverX, coverY, 0.0F, 0.0F, coverSize, coverSize, coverSize, coverSize
         );
      }

      GuiRenderer renderer = GuiRenderer.INSTANCE;
      renderer.begin(context);

      try {
         if (this.albumArtLoader.getCircleTexture() == null) {
            renderer.fillCircle(COVER_PLACEHOLDER, (coverX + coverSize / 2.0) * guiScale, (coverY + coverSize / 2.0) * guiScale, coverSize * guiScale / 2.0);
            float iconSize = coverSize * 0.48F;
            String source = this.platform.getValue() == MediaSource.SoundCloud ? "soundcloud" : "spotify";
            SvgIconBaker.draw(
               source,
               (float)((coverX + (coverSize - iconSize) / 2.0F) * guiScale),
               (float)((coverY + (coverSize - iconSize) / 2.0F) * guiScale),
               (float)(iconSize * guiScale),
               this.accentColor.getColor()
            );
         }

         float textX = coverX + coverSize + 5.0F * scale;
         float textY = y + (headerHeight - (3 * fontHeight + 4) * scale) / 2.0F;
         this.drawScrollingText(context, title, this.titleWidth, textX, textY, textMaxWidth, -1, false, scale);
         this.drawScrollingText(context, artist, this.artistWidth, textX, textY + lineStep * scale, textMaxWidth, -6576481, false, scale);
         float timeY = textY + 2 * lineStep * scale;
         this.drawText(timeText, textX, timeY, -6576481, false, scale);
         double barStart = textX + (this.timeWidth.width(timeText) + 5) * scale;
         double barEnd = textX + textMaxWidth * scale;
         double barCenterY = (timeY + fontHeight * scale / 2.0F) * guiScale;
         double barHalfHeight = 1.25 * scale * guiScale;
         if (barEnd > barStart) {
            renderer.fillRoundedRect(
               PROGRESS_BACKGROUND, barStart * guiScale, barCenterY - barHalfHeight, barEnd * guiScale, barCenterY + barHalfHeight, barHalfHeight
            );
            if (progress > 0.0) {
               renderer.fillRoundedRect(
                  PROGRESS_FILL,
                  barStart * guiScale,
                  barCenterY - barHalfHeight,
                  (barStart + (barEnd - barStart) * progress) * guiScale,
                  barCenterY + barHalfHeight,
                  barHalfHeight
               );
            }
         }

         this.renderProgress(x + panelWidth - 23.0F * scale, y + headerHeight / 2.0F, scale, guiScale);
         if (this.lyricsHeight > 1.0 && !lyrics.lines().isEmpty()) {
            if (showInterlude) {
               this.renderLyricLines(
                  lyrics, lineIndex, positionMs, x + inset, y + baseHeight, panelWidth - 2 * inset, (float)this.lyricsHeight - 5.0F * scale, scale
               );
            } else {
               this.renderLyrics(
                  lyrics, positionMs, x + inset, y + baseHeight + 2.0F * scale, panelWidth - 2 * inset, (float)this.lyricsHeight - 5.0F * scale, scale
               );
            }
         }
      } finally {
         renderer.end();
      }
   }

   private void renderProgress(float x, float centerY, float scale, double guiScale) {
      GuiRenderer renderer = GuiRenderer.INSTANCE;
      Color color = this.accentColor.getColor();
      if (this.paused) {
         for (int i = 0; i < 2; i++) {
            double barX = (x + 3.0F * scale + i * 5 * scale) * guiScale;
            renderer.fillRoundedRect(
               color, barX, (centerY - 5.0F * scale) * guiScale, barX + 2.5 * scale * guiScale, (centerY + 5.0F * scale) * guiScale, scale * guiScale
            );
         }
      } else {
         boolean animate = !ClickGUI.animations.is(AnimationMode.Off);
         double time = animate ? (System.nanoTime() - this.animationStart) / 1.0E9 : 0.0;

         for (int i = 0; i < 5; i++) {
            double wave = 0.5 + 0.5 * Math.sin(time * 4.2 + i * 1.7);
            double halfHeight = (2.0 + wave * 5.0) * scale * guiScale;
            double barX = (x + i * 2.7 * scale) * guiScale;
            renderer.fillRoundedRect(
               color, barX, centerY * guiScale - halfHeight, barX + 1.7 * scale * guiScale, centerY * guiScale + halfHeight, 0.85 * scale * guiScale
            );
         }
      }
   }

   private static boolean animationsEnabled() {
      return !ClickGUI.animations.is(AnimationMode.Off);
   }

   private void wrapLyrics(Lyrics lyrics, int lineIndex, int maxWidth, float scale) {
      long fontId = FontManager.getGeneration();
      GuiRenderer renderer = GuiRenderer.INSTANCE;
      double guiScale = this.client.getWindow().getScaleFactor();
      double textScale = scale * guiScale / 2.0;
      int wrapWidth = Math.max(1, (int)(maxWidth * guiScale) - 6);
      if (lyrics != this.lyrics
         || lineIndex != this.lineIndex
         || wrapWidth != this.wrapWidth
         || fontId != this.wrapFontGeneration
         || textScale != this.wrapScale) {
         this.previousLines.clear();
         if (lyrics == this.lyrics && lineIndex == this.lineIndex + 1 && animationsEnabled()) {
            for (MusicSourceOption previousLine : this.wrappedLines) {
               if (!previousLine.active) {
                  break;
               }

               this.previousLines.add(previousLine);
            }
         }

         double previousHeight = this.previousLines.size() * (TextRenderer.get().getHeight(false, 0.5) + 5.0) * scale;
         this.previousLineHeight = previousHeight;
         this.previousLyricsHeight = previousHeight;
         this.lyrics = lyrics;
         this.lineIndex = lineIndex;
         this.wrapWidth = wrapWidth;
         this.wrapFontGeneration = fontId;
         this.wrapScale = textScale;
         this.wrappedLines.clear();

         for (int i = Math.max(0, lineIndex); i < lyrics.lines().size() && this.wrappedLines.size() < 3; i++) {
            String rest = lyrics.lines().get(i).text();

            while (!rest.isEmpty() && this.wrappedLines.size() < 3) {
               int cut = rest.length();
               if (renderer.textWidth(rest, textScale) > wrapWidth) {
                  cut = 0;

                  while (cut < rest.length()) {
                     int next = rest.offsetByCodePoints(cut, 1);
                     if (renderer.textWidth(rest.substring(0, next), textScale) > wrapWidth) {
                        break;
                     }

                     cut = next;
                  }

                  int space = rest.lastIndexOf(32, Math.max(0, cut - 1));
                  if (space > 0) {
                     cut = space;
                  }

                  if (cut == 0) {
                     cut = rest.offsetByCodePoints(0, 1);
                  }
               }

               String line = rest.substring(0, cut);
               if (this.wrappedLines.size() == 2 && cut < rest.length()) {
                  while (!line.isEmpty() && renderer.textWidth(line + "…", textScale) > wrapWidth) {
                     line = line.substring(0, line.offsetByCodePoints(line.length(), -1));
                  }

                  line = line + "…";
               }

               this.wrappedLines.add(new MusicSourceOption(line, i == lineIndex));
               rest = rest.substring(cut).stripLeading();
            }
         }
      }
   }

   private void renderLyrics(Lyrics lyrics, long positionMs, float x, float y, int width, float height, float scale) {
      int lineIndex = lyrics.lineAt(positionMs);
      GuiRenderer renderer = GuiRenderer.INSTANCE;
      double guiScale = this.client.getWindow().getScaleFactor();
      double textScale = scale * guiScale / 2.0;
      double transition = animationsEnabled() ? LyricsTiming.lineProgress(lyrics, lineIndex, positionMs) : 0.0;
      this.previousLyricsHeight = this.previousLineHeight * transition;
      renderer.pushScissorRectangle(x * guiScale, y * guiScale, width * guiScale, Math.max(0.0, height * guiScale));

      try {
         double lineHeight = (TextRenderer.get().getHeight(false, 0.5) + 5.0) * scale;
         if (transition > 0.001) {
            for (int i = 0; i < this.previousLines.size(); i++) {
               double lineY = y + i * lineHeight + this.previousLyricsHeight - this.previousLineHeight;
               renderer.drawText(
                  this.previousLines.get(i).text, x * guiScale, lineY * guiScale, this.lyricsColor.set(215, 215, 225, (int)(140.0 * transition)), textScale
               );
            }
         }

         Color activeColor = this.lyricColor.getColor();

         for (int i = 0; i < this.wrappedLines.size(); i++) {
            MusicSourceOption line = this.wrappedLines.get(i);
            double lineY = y + i * lineHeight + this.previousLyricsHeight;
            if (lineY >= y + height) {
               break;
            }

            String text = line.text;
            Color lineColor = line.active ? activeColor : this.lyricsColor.set(205, 205, 215, Math.max(120, 175 - i * 20));
            renderer.drawText(text, x * guiScale, lineY * guiScale, lineColor, textScale);
         }
      } finally {
         renderer.popScissorRectangle();
      }
   }

   private void renderLyricLines(Lyrics lyrics, int lineIndex, long positionMs, float x, float y, int width, float height, float scale) {
      GuiRenderer renderer = GuiRenderer.INSTANCE;
      double guiScale = this.client.getWindow().getScaleFactor();
      boolean animate = !this.paused && animationsEnabled();
      double time = animate ? (System.nanoTime() - this.animationStart) / 1.0E9 : 0.0;
      String status = this.paused ? "Paused" : (lyrics.lines().isEmpty() ? "Just the music" : "Instrumental");
      int nextLine = lineIndex + 1;

      while (nextLine < lyrics.lines().size() && lyrics.lines().get(nextLine).text().isBlank()) {
         nextLine++;
      }

      long secondsUntilNext = !this.paused && nextLine < lyrics.lines().size()
         ? Math.max(0L, (lyrics.lines().get(nextLine).time() - positionMs + 999L) / 1000L)
         : Long.MIN_VALUE;
      if (status != this.lyricsStatus || secondsUntilNext != this.lyricsStatusSeconds) {
         this.lyricsStatus = status;
         this.lyricsStatusSeconds = secondsUntilNext;
         this.lyricsStatusText = secondsUntilNext == Long.MIN_VALUE ? status : status + "  " + secondsUntilNext + "s";
      }

      String text = this.lyricsStatusText;
      renderer.pushScissorRectangle(x * guiScale, y * guiScale, width * guiScale, Math.max(0.0, height * guiScale));

      try {
         Color color = this.accentColor.getColor();

         for (int i = 0; i < 15; i++) {
            double amplitude = animate ? 0.5 + 0.5 * Math.sin(time * 2.8 + i * 0.65) * Math.sin(time * 1.1 - i * 0.4) : 0.25;
            double barHeight = (3.0 + 13.0 * amplitude * Math.sin((i + 1) * Math.PI / 16.0)) * scale;
            double barX = (x + i * 3.2 * scale) * guiScale;
            double barCenterY = (y + 14.0F * scale) * guiScale;
            renderer.fillRoundedRect(
               color,
               barX,
               barCenterY - barHeight * guiScale / 2.0,
               barX + 1.7 * scale * guiScale,
               barCenterY + barHeight * guiScale / 2.0,
               0.85 * scale * guiScale
            );
         }

         renderer.drawText(text, (x + 54.0F * scale) * guiScale, (y + 10.0F * scale) * guiScale, SUBTITLE, scale * guiScale / 2.0);
      } finally {
         renderer.popScissorRectangle();
      }
   }

   private void layoutButtons(int left, int top, int right, int bottom, float scale) {
      int height = bottom - top;
      if (height >= 5 && right - left >= 16) {
         int buttonWidth = Math.max(14, (int)(20.0F * scale));
         int buttonGap = Math.max(4, (int)(7.0F * scale));
         int totalWidth = buttonWidth * 3 + buttonGap * 2;
         int firstX = (left + right) / 2 - totalWidth / 2;
         this.previousButtonX = firstX;
         this.playButtonX = firstX + buttonWidth + buttonGap;
         this.nextButtonX = firstX + 2 * (buttonWidth + buttonGap);
         this.buttonY = top;
         this.buttonWidth = buttonWidth;
         this.buttonHeight = height;
         this.buttonsVisible = true;
         setBounds(this.buttonBounds[0], this.previousButtonX, top, buttonWidth, height);
         setBounds(this.buttonBounds[1], this.playButtonX, top, buttonWidth, height);
         setBounds(this.buttonBounds[2], this.nextButtonX, top, buttonWidth, height);
         HudEditorRegistry.setHitRects("MusicHud", this.buttonBounds);
      } else {
         this.buttonsVisible = false;
         HudEditorRegistry.setHitRects("MusicHud", (int[][])null);
      }
   }

   private void renderButtons(double guiScale) {
      Window window = this.client.getWindow();
      double mouseX = this.client.mouse.getX() * window.getScaledWidth() / window.getWidth();
      double mouseY = this.client.mouse.getY() * window.getScaledHeight() / window.getHeight();
      boolean interactive = this.buttonsInteractive();
      boolean hoverPrevious = interactive && this.contains(mouseX, mouseY, this.previousButtonX, this.buttonY, this.buttonWidth, this.buttonHeight);
      boolean hoverPlayPause = interactive && this.contains(mouseX, mouseY, this.playButtonX, this.buttonY, this.buttonWidth, this.buttonHeight);
      boolean hoverNext = interactive && this.contains(mouseX, mouseY, this.nextButtonX, this.buttonY, this.buttonWidth, this.buttonHeight);
      this.buttonBackground(guiScale, this.previousButtonX, hoverPrevious);
      this.buttonBackground(guiScale, this.playButtonX, hoverPlayPause);
      this.buttonBackground(guiScale, this.nextButtonX, hoverNext);
      this.buttonIcon(guiScale, this.previousButtonX, "skip-prev", hoverPrevious);
      this.buttonIcon(guiScale, this.playButtonX, this.paused ? "play" : "pause", hoverPlayPause);
      this.buttonIcon(guiScale, this.nextButtonX, "skip-next", hoverNext);
   }

   private void buttonBackground(double guiScale, int buttonX, boolean hovered) {
      Color accent = this.accentColor.getColor();
      Color fill;
      if (hovered) {
         Color hoverColor = this.hoverColor;
         int red = accent.getR();
         int green = accent.getG();
         int blue = accent.getB();
         fill = hoverColor.set(red, green, blue, 95);
      } else {
         fill = BUTTON_FILL;
      }

      double radius = 3.0 * guiScale;
      GlassRenderer.drawPanel(
         buttonX * guiScale,
         this.buttonY * guiScale,
         (buttonX + this.buttonWidth) * guiScale,
         (this.buttonY + this.buttonHeight) * guiScale,
         radius,
         radius,
         radius,
         radius,
         fill,
         BUTTON_BORDER,
         BUTTON_HIGHLIGHT,
         1.0
      );
   }

   private void buttonIcon(double guiScale, int buttonX, String icon, boolean hovered) {
      int iconSize = Math.max(6, Math.round(this.buttonHeight * 0.6F));
      SvgIconBaker.draw(
         icon,
         (float)((buttonX + (this.buttonWidth - iconSize) / 2.0) * guiScale),
         (float)((this.buttonY + (this.buttonHeight - iconSize) / 2.0) * guiScale),
         (float)(iconSize * guiScale),
         hovered ? Color.WHITE : ICON
      );
   }

   private boolean buttonsInteractive() {
      return this.isEnabled()
         && this.hasTrack
         && this.buttonsVisible
         && this.client.player != null
         && this.client.world != null
         && HudEditorRegistry.isVisible("MusicHud")
         && HudEditor.isActive();
   }

   private boolean contains(double mouseX, double mouseY, int x, int y, int width, int height) {
      return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
   }

   @Subscribe
   public void onMouseButton(MouseButtonEvent event) {
      if (this.buttonsInteractive() && event.action == 1 && event.windowHandle == this.client.getWindow().getHandle()) {
         if (event.click.button() == 0) {
            double mouseX = event.click.x();
            double mouseY = event.click.y();
            if (this.contains(mouseX, mouseY, this.previousButtonX, this.buttonY, this.buttonWidth, this.buttonHeight)) {
               this.spotifyHUD.control(MediaAction.Previous);
               event.cancel();
            } else if (this.contains(mouseX, mouseY, this.playButtonX, this.buttonY, this.buttonWidth, this.buttonHeight)) {
               this.spotifyHUD.control(MediaAction.PlayPause);
               event.cancel();
            } else if (this.contains(mouseX, mouseY, this.nextButtonX, this.buttonY, this.buttonWidth, this.buttonHeight)) {
               this.spotifyHUD.control(MediaAction.Next);
               event.cancel();
            }
         }
      }
   }

   private void drawText(String text, float x, float y, int color, boolean shadow, float scale) {
      double guiScale = this.client.getWindow().getScaleFactor();
      GuiRenderer.INSTANCE.drawText(text, x * guiScale, y * guiScale, this.textColor.setPacked(color), shadow, scale * guiScale / 2.0);
   }

   private void updateTimeTexts(int elapsedSeconds) {
      if (elapsedSeconds != this.elapsedSeconds || this.durationSeconds != this.formattedDuration) {
         this.elapsedSeconds = elapsedSeconds;
         this.formattedDuration = this.durationSeconds;
         this.elapsedText = this.formatTime(elapsedSeconds);
         this.remainingText = this.durationSeconds > 0 ? "-" + this.formatTime(Math.max(0, this.durationSeconds - elapsedSeconds)) : "--:--";
         this.timeText = this.elapsedText + " / " + (this.durationSeconds > 0 ? this.formatTime(this.durationSeconds) : "--:--");
      }
   }

   private void drawProgressBar(int left, int top, int right, int bottom, float progress) {
      int width = right - left;
      int height = bottom - top;
      if (width > 0 && height > 0) {
         int bars = Math.min(32, Math.max(8, width / 3));
         double step = (double)width / bars;
         double guiScale = this.client.getWindow().getScaleFactor();
         boolean animate = !this.paused && !ClickGUI.animations.is(AnimationMode.Off);
         double phase = animate ? (System.nanoTime() - this.animationStart) / 1.0E9 * Math.PI * 4.0 : 0.0;
         double pulse = animate ? 0.55 + 0.25 * Math.cos(phase) : 0.35;
         Color playedColor = this.accentColor.getColor();
         Color remainingColor = REMAINING_TIME;
         GuiRenderer renderer = GuiRenderer.INSTANCE;

         for (int i = 0; i < bars; i++) {
            double envelope = 0.35 + 0.65 * Math.sin((i + 0.5) / bars * Math.PI);
            double wobble = animate ? 0.8 + 0.2 * Math.sin(phase + i * 0.35) : 1.0;
            double halfHeight = Math.max(0.6, height * 0.5 * (0.2 + 0.8 * envelope * pulse * wobble));
            double barX = (left + i * step) * guiScale;
            double centerY = (top + height / 2.0) * guiScale;
            double barWidth = Math.max(0.75, step * 0.65) * guiScale;
            renderer.fillRoundedRect(
               (i + 0.5) / bars <= progress ? playedColor : remainingColor,
               barX,
               centerY - halfHeight * guiScale,
               barX + barWidth,
               centerY + halfHeight * guiScale,
               Math.min(barWidth / 2.0, halfHeight * guiScale)
            );
         }
      }
   }

   private static void setBounds(int[] bounds, int x, int y, int width, int height) {
      bounds[0] = x;
      bounds[1] = y;
      bounds[2] = width;
      bounds[3] = height;
   }

   private boolean isCompact() {
      return !this.controls.isValue() && !this.dynamicIsland.isValue();
   }

   private void onLyricsToggled() {
      if (!this.showLyrics.isValue()) {
         this.resetLyrics();
      }
   }

   public int textWidth(String text) {
      return (int)Math.ceil(TextRenderer.get().getWidth(text, false, 0.5));
   }

   public void onTrack(MediaSnapshot track, long receivedAt, long nanoTime) {
      long timestamp = track.sampledAt();
      if (timestamp > this.lastTimestamp) {
         String title = track.title();
         String artist = track.artist();
         String album = track.album();
         long position = track.position();
         if (position < 0L && title.equals(this.title) && artist.equals(this.artist)) {
            album = this.album;
         }

         String trackKey = title + "\u0000" + artist + "\u0000" + album + "\u0000" + this.platform.getValue();
         boolean changed = !trackKey.equals(this.trackKey);
         long now = System.nanoTime();
         if (changed) {
            this.resetLyrics();
            this.playbackClock.reset();
            this.durationMs = 0L;
            this.durationSeconds = 0;
            this.trackKey = trackKey;
            this.albumArtLoader.setTrack(title, artist, album);
         }

         this.title = title;
         this.artist = artist;
         this.album = album;
         if (track.duration() > 0L) {
            this.durationMs = track.duration();
            this.durationSeconds = (int)(track.duration() / 1000L);
         }

         if (position >= 0L) {
            long elapsed = Math.max(0L, receivedAt - timestamp);
            if (track.updatedAt() > 0L) {
               elapsed += Math.max(0L, timestamp - track.updatedAt());
            }

            if (track.playing()) {
               elapsed += Math.max(0L, now - nanoTime) / 1000000L;
            }

            long shown = this.positionMs();
            double rate = track.rate();
            if (!Double.isFinite(rate) || !(rate >= 0.0) || !(track.rate() <= 8.0)) {
               rate = 1.0;
            }

            long estimated = position + (track.playing() ? (long)(elapsed * rate) : 0L);
            boolean paused = !track.playing();
            if (changed || paused != this.paused || Math.abs(estimated - shown) > 500L) {
               this.resetLyricsAnimation();
            }

            this.playbackClock.update(position, this.durationMs, track.playing(), rate, elapsed, now);
            this.paused = paused;
         } else if (changed) {
            this.playbackClock.update(0L, 0L, true, 1.0, 0L, now);
            this.paused = false;
         }

         this.lastTimestamp = timestamp;
         this.hasTrack = true;
         this.albumArtLoader.tick();
         if (this.showLyrics.isValue()) {
            this.requestLyrics();
         }
      }
   }

   public void clearTrack() {
      if (this.hasTrack) {
         this.resetLyrics();
      }

      this.hasTrack = false;
      this.paused = false;
      this.trackKey = "";
      this.title = "";
      this.artist = "";
      this.album = "";
      this.durationMs = 0L;
      this.durationSeconds = 0;
      this.playbackClock.reset();
   }
}
