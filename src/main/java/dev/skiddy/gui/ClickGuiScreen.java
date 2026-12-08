package dev.skiddy.gui;

import dev.skiddy.SkiddyClient;
import dev.skiddy.animation.Animations;
import dev.skiddy.config.ProfileService;
import dev.skiddy.gui.popup.FriendsScreen;
import dev.skiddy.gui.popup.MailScreen;
import dev.skiddy.gui.setting.KeybindSettingWidget;
import dev.skiddy.gui.setting.SettingWidget;
import dev.skiddy.mail.MailService;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.ModuleManager;
import dev.skiddy.module.impl.ClickGUI;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.render.text.TextRenderer;
import dev.skiddy.setting.EnumSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class ClickGuiScreen extends Screen implements CustomGuiRenderer {
   public List<CategoryPanel> panels = new ArrayList<>();
   public SearchPanel searchPanel;
   private double backgroundAlpha;
   private final Color background = new Color(0, 0, 0, 0);
   private final Color tooltipBackground = new Color(0, 0, 0, 0);
   private final EnumDropdown enumDropdown = new EnumDropdown();
   private String tooltip = null;
   private int tooltipX;
   private int tooltipY;
   private double tooltipLinesWidth = -1.0;
   private String tooltipText = null;
   private long tooltipFontGeneration = -1L;
   private String tooltipLabel;
   private long tooltipShownAt;
   private long tooltipRequestedAt;
   private List<String> tooltipLines = List.of();
   private double tooltipWrapWidth;
   private final int[] configsButton = new int[4];
   private final int[] friendsButton = new int[4];
   private final int[] mailboxButton = new int[4];
   private int layoutWidth = -1;
   private int layoutHeight = -1;
   private long layoutFontGeneration = -1L;
   private double configsLabelScale;
   private double friendsLabelScale;
   private double mailboxLabelScale;
   private double configsLabelWidth;
   private double friendsLabelWidth;
   private double mailboxLabelWidth;
   private int unreadCount = -1;
   private String mailboxLabel = "Mailbox";

   public void openDropdown(EnumSetting<?> setting, int x, int y, int width) {
      this.enumDropdown.open(setting, x, y, width);
   }

   public ClickGuiScreen() {
      super(Text.empty());
      int panelX = 50;
      int panelWidth = 230;
      ModuleCategory[] order = new ModuleCategory[]{
         ModuleCategory.COMBAT, ModuleCategory.RENDER, ModuleCategory.BASEFINDING, ModuleCategory.MISC, ModuleCategory.CLIENT
      };

      for (ModuleCategory category : order) {
         this.panels.add(new CategoryPanel(panelX, category, this));
         panelX += panelWidth + 20;
      }

      int columnStep = panelWidth + 20;
      this.searchPanel = new SearchPanel(50 + 2 * columnStep, this);
      int secondRowY = 50 + GuiScale.LAYOUT[0] + GuiScale.LAYOUT[1] * 6 + 10 + 34;
      this.searchPanel.setY(secondRowY);
      this.searchPanel.renderY = secondRowY;
   }

   public boolean isDraggingPanel() {
      for (Panel panel : this.panels) {
         if (panel.dragging) {
            return true;
         }
      }

      return this.searchPanel.dragging;
   }

   public void showTooltip(String label, int x, int y) {
      long now = System.nanoTime();
      if (!Objects.equals(label, this.tooltipLabel) || now - this.tooltipRequestedAt > 150000000L) {
         this.tooltipLabel = label;
         this.tooltipShownAt = now;
      }

      this.tooltipRequestedAt = now;
      this.tooltip = label;
      this.tooltipX = x;
      this.tooltipY = y;
   }

   @Override
   public void setInitialFocus() {
      if (this.client != null) {
         super.setInitialFocus();
      }
   }

   @Override
   public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
      if (SkiddyClient.minecraftClient.world == null) {
         super.renderBackground(context, mouseX, mouseY, deltaTicks);
      }
   }

   @Override
   public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
      if (SkiddyClient.minecraftClient.currentScreen == this) {
         if (SkiddyClient.skiddyClient.previousScreen != null && !(SkiddyClient.skiddyClient.previousScreen instanceof ChatScreen)) {
            SkiddyClient.skiddyClient.previousScreen.render(context, 0, 0, deltaTicks);
         }

         int targetAlpha = ClickGUI.background.isValue() ? 95 : 0;
         this.backgroundAlpha = Animations.approach(this.backgroundAlpha, targetAlpha, 0.12);
         this.background.setA((int)Math.round(this.backgroundAlpha));
         super.render(context, mouseX, mouseY, deltaTicks);
      }
   }

   @Override
   public void renderGui(DrawContext context, int mouseX, int mouseY, float delta) {
      this.tooltip = null;
      GuiRenderer renderer = GuiRenderer.INSTANCE;
      double guiScale = GuiScale.getGuiScale();
      renderer.begin(context, guiScale);

      try {
         this.renderScaled(renderer, mouseX, mouseY, delta);
      } finally {
         renderer.end();
      }
   }

   private void renderScaled(GuiRenderer renderer, int mouseX, int mouseY, float delta) {
      double scale = GuiScale.screenToGui();
      int scaledMouseX = (int)(mouseX * scale);
      int scaledMouseY = (int)(mouseY * scale);
      if (this.background.a > 0) {
         int screenWidth = GuiScale.screenWidth();
         int screenHeight = GuiScale.screenHeight();
         renderer.fillRect(0.0, 0.0, screenWidth, screenHeight, this.background);
      }

      for (CategoryPanel categoryPanel : this.panels) {
         Panel panel = categoryPanel;
         panel.mouseMoved(scaledMouseX, scaledMouseY);
         panel.renderBackgroundHover(renderer, scaledMouseX, scaledMouseY, delta);
      }

      this.searchPanel.mouseMoved(scaledMouseX, scaledMouseY);
      this.searchPanel.renderBackgroundHover(renderer, scaledMouseX, scaledMouseY, delta);
      this.layoutButtons(renderer);
      int[] configsBounds = this.configsButton;
      double configsAnimation = this.configsLabelScale;
      double configsLabelWidth = this.configsLabelWidth;
      this.renderButton(renderer, configsBounds, "Config", "configs", configsAnimation, configsLabelWidth, scaledMouseX, scaledMouseY, false);
      int[] mailboxBounds = this.mailboxButton;
      double mailboxAnimation = this.mailboxLabelScale;
      double mailboxLabelWidth = this.mailboxLabelWidth;
      MailService mailService = SkiddyClient.skiddyClient.getMailBox();
      int unreadCount = mailService.getUnreadCount();
      int[] friendsBounds = this.friendsButton;
      double friendsAnimation = this.friendsLabelScale;
      double friendsLabelWidth = this.friendsLabelWidth;
      this.renderButton(renderer, friendsBounds, "Friend", "friend", friendsAnimation, friendsLabelWidth, scaledMouseX, scaledMouseY, false);
   }

   private void renderButton(
      GuiRenderer renderer, int[] bounds, String label, String icon, double scale, double labelWidth, int mouseX, int mouseY, boolean hasUnread
   ) {
      int left = bounds[0];
      int top = bounds[1];
      int width = bounds[2];
      int height = bounds[3];
      boolean hovered = mouseX >= left && mouseX < left + width && mouseY >= top && mouseY < height + top;
      Color background = hovered ? Theme.surfaceRaised() : Theme.window();
      renderer.drawGlassRect(background, left, top, left + width, height + top, height / 2.0);
      Color textColor = hovered ? Theme.accent() : Theme.TEXT_SECONDARY;
      String shown = label.toUpperCase(Locale.ROOT);
      double shownWidth = renderer.textWidth(shown, scale);
      double textY = renderer.centerTextY(top, height, scale);
      renderer.drawText(shown, left + (width - shownWidth) * 0.5, textY, textColor, scale);
      if (hasUnread) {
         Color markerColor = Theme.accent();
         int right = left + width;
         renderer.drawGlassRect(markerColor, right - 9, top + 5, right - 4, top + 10, 2.5);
      }

      if (hovered) {
         MailService mail = SkiddyClient.skiddyClient.getMailBox();
         int unread = mail.getUnreadCount();
         if (unread != this.unreadCount) {
            this.unreadCount = unread;
            this.mailboxLabel = "Mailbox (" + unread + " unread)";
         }

         if (hasUnread) {
            label = this.mailboxLabel;
         }

         this.showTooltip(label, mouseX + 20, mouseY + 20);
      }
   }

   @Override
   public boolean hasOverlay() {
      if (this.enumDropdown.isOpen()) {
         return true;
      } else {
         return this.tooltip == null ? false : System.nanoTime() - this.tooltipShownAt >= 350000000L;
      }
   }

   @Override
   public void renderOverlay(DrawContext context, int mouseX, int mouseY) {
      GuiRenderer renderer = GuiRenderer.INSTANCE;
      double scale = GuiScale.getGuiScale();
      renderer.begin(context, scale);

      try {
         double guiScale = GuiScale.screenToGui();
         if (this.enumDropdown.isOpen()) {
            this.enumDropdown.render(renderer, (int)(mouseX * guiScale), (int)(mouseY * guiScale));
         } else if (this.tooltip != null) {
            this.renderTooltip(renderer, this.tooltip, this.tooltipX, this.tooltipY);
         }
      } finally {
         this.tooltip = null;
         renderer.end();
      }
   }

   private void layoutButtons(GuiRenderer renderer) {
      int screenWidth = GuiScale.screenWidth();
      int screenHeight = GuiScale.screenHeight();
      long fontState = FontManager.getGeneration();
      TextRenderer textRenderer = TextRenderer.get();
      double configsWidth = textRenderer.getWidth("Configs");
      double mailboxWidth = textRenderer.getWidth("Mailbox");
      double friendsWidth = textRenderer.getWidth("Friends");
      double widestLabel = Math.max(configsWidth, Math.max(mailboxWidth, friendsWidth));
      int barHeight = GuiScale.LAYOUT[5];
      int gap = 8;
      int labelWidth = (int)Math.ceil(widestLabel);
      int buttonWidth = Math.max(1, Math.min(60 + labelWidth, (screenWidth - (gap + 32)) / 2));
      int columnStep = 250;
      int buttonTop = this.searchPanel.renderY + GuiScale.LAYOUT[0] + 10;
      int configLeft = this.searchPanel.renderX - columnStep + (230 - buttonWidth) / 2;
      int friendLeft = this.searchPanel.renderX + columnStep + (230 - buttonWidth) / 2;
      setBounds(this.configsButton, configLeft, buttonTop, buttonWidth, barHeight);
      setBounds(this.mailboxButton, 0, 0, 0, 0);
      setBounds(this.friendsButton, friendLeft, buttonTop, buttonWidth, barHeight);
      this.configsLabelScale = Math.min(1.0, (buttonWidth - 46) / Math.max(1.0, configsWidth));
      this.mailboxLabelScale = Math.min(1.0, (buttonWidth - 46) / Math.max(1.0, mailboxWidth));
      this.friendsLabelScale = Math.min(1.0, (buttonWidth - 46) / Math.max(1.0, friendsWidth));
      this.configsLabelWidth = renderer.textWidth("Configs", this.configsLabelScale);
      this.mailboxLabelWidth = renderer.textWidth("Mailbox", this.mailboxLabelScale);
      this.friendsLabelWidth = renderer.textWidth("Friends", this.friendsLabelScale);
      this.layoutWidth = screenWidth;
      this.layoutHeight = screenHeight;
      this.layoutFontGeneration = fontState;
   }

   private static void setBounds(int[] bounds, int x, int y, int width, int height) {
      bounds[0] = x;
      bounds[1] = y;
      bounds[2] = width;
      bounds[3] = height;
   }

   @Override
   public boolean keyPressed(KeyInput input) {
      if (this.forwardKey(input)) {
         return true;
      }

      if (this.enumDropdown.keyPressed(input)) {
         return true;
      }

      if (this.searchPanel.handleSearchKey(input)) {
         return true;
      }

      this.searchPanel.keyPressed(input);

      for (CategoryPanel panel : this.panels) {
         panel.keyPressed(input);
      }

      return super.keyPressed(input);
   }

   @Override
   public boolean charTyped(CharInput input) {
      if (this.enumDropdown.isOpen()) {
         return true;
      }

      this.searchPanel.charTyped(input);
      return super.charTyped(input);
   }

   @Override
   public boolean mouseClicked(Click click, boolean doubled) {
      int button = click.button();
      if (this.forwardMouseButton(button)) {
         return true;
      }

      double scale = GuiScale.screenToGui();
      Click scaledClick = new Click(click.x() * scale, click.y() * scale, click.buttonInfo());
      if (this.enumDropdown.mouseClicked((int)scaledClick.x(), (int)scaledClick.y(), click.button())) {
         return true;
      }

      if (click.button() == 0) {
         int[] clickGuiButton = this.configsButton;
         int clickGuiX = clickGuiButton[0];
         int clickGuiY = clickGuiButton[1];
         int clickGuiWidth = clickGuiButton[2];
         int clickGuiHeight = clickGuiButton[3];
         if (clickGuiX <= scaledClick.x()
            && clickGuiX + clickGuiWidth > scaledClick.x()
            && clickGuiY <= scaledClick.y()
            && clickGuiY + clickGuiHeight > scaledClick.y()) {
            SkiddyClient.minecraftClient.setScreen(new ConfigScreen(SkiddyClient.skiddyClient.getConfigService()));
            return super.mouseClicked(click, doubled);
         }

         int[] friendsButton = this.friendsButton;
         int friendsX = friendsButton[0];
         int friendsY = friendsButton[1];
         int friendsWidth = friendsButton[2];
         int friendsHeight = friendsButton[3];
         if (friendsX <= scaledClick.x()
            && friendsX + friendsWidth > scaledClick.x()
            && friendsY <= scaledClick.y()
            && friendsY + friendsHeight > scaledClick.y()) {
            SkiddyClient.minecraftClient.setScreen(new FriendsScreen());
            return super.mouseClicked(click, doubled);
         }

         int[] popupButton = this.mailboxButton;
         int popupX = popupButton[0];
         int popupY = popupButton[1];
         int popupWidth = popupButton[2];
         int popupHeight = popupButton[3];
         if (popupX <= scaledClick.x() && popupX + popupWidth > scaledClick.x() && popupY <= scaledClick.y() && popupY + popupHeight > scaledClick.y()) {
            SkiddyClient.minecraftClient.setScreen(new MailScreen(SkiddyClient.skiddyClient.getMailBox()));
            return super.mouseClicked(click, doubled);
         }
      }

      this.searchPanel.mouseClicked(scaledClick, doubled);
      if (this.searchPanel.isInside(scaledClick.x(), scaledClick.y())) {
         return true;
      }

      for (int index = this.panels.size() - 1; index >= 0; index--) {
         CategoryPanel panel = this.panels.get(index);
         if (panel.isInside(scaledClick.x(), scaledClick.y())) {
            panel.mouseClicked(scaledClick, doubled);
            return true;
         }
      }

      return super.mouseClicked(click, doubled);
   }

   private boolean forwardKey(KeyInput input) {
      for (Panel panel : this.panels) {
         for (ModuleWidget module : panel.children) {
            for (SettingWidget widget : module.settings) {
               if (widget instanceof KeybindSettingWidget && ((KeybindSettingWidget)widget).onKey(input)) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   private boolean forwardMouseButton(int button) {
      for (CategoryPanel panel : this.panels) {
         for (ModuleWidget module : panel.children) {
            for (SettingWidget widget : module.settings) {
               if (widget instanceof KeybindSettingWidget keybindWidget && keybindWidget.onMouseButton(button)) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   @Override
   public boolean mouseDragged(Click click, double offsetX, double offsetY) {
      double scale = GuiScale.screenToGui();
      Click scaledClick = new Click(click.x() * scale, click.y() * scale, click.buttonInfo());
      this.searchPanel.mouseDragged(scaledClick, offsetX, offsetY);

      for (CategoryPanel panel : this.panels) {
         panel.mouseDragged(scaledClick, offsetX, offsetY);
      }

      return super.mouseDragged(click, offsetX, offsetY);
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      double scale = GuiScale.screenToGui();
      if (this.enumDropdown.mouseScrolled(verticalAmount)) {
         return true;
      }

      long window = SkiddyClient.minecraftClient.getWindow().getHandle();
      double amount = verticalAmount;
      boolean sideways = GLFW.glfwGetKey(window, 340) == 1 || GLFW.glfwGetKey(window, 344) == 1;
      if (!sideways && horizontalAmount != 0.0) {
         amount = horizontalAmount;
         sideways = true;
      }

      if (sideways) {
         int offset = (int)(amount * 40.0);

         for (CategoryPanel categoryPanel : this.panels) {
            categoryPanel.setX(offset + categoryPanel.x);
         }

         this.searchPanel.setX(this.searchPanel.x + offset);
         return true;
      } else {
         double scaledX = mouseX * scale;
         double scaledY = mouseY * scale;

         for (CategoryPanel categoryPanel : this.panels) {
            if (categoryPanel.scrollBy(scaledX, scaledY, verticalAmount)) {
               return true;
            }
         }

         this.searchPanel.render(verticalAmount);

         for (CategoryPanel panel : this.panels) {
            panel.render(verticalAmount);
         }

         return super.mouseScrolled(scaledX / scale, scaledY / scale, horizontalAmount, verticalAmount);
      }
   }

   @Override
   public boolean shouldPause() {
      return false;
   }

   @Override
   public void close() {
      ModuleManager moduleManager = SkiddyClient.skiddyClient.getModuleManager();
      ClickGUI clickGui = (ClickGUI)moduleManager.getModule(ClickGUI.class);
      clickGui.setEnabledSilently(false);
      this.onClosed();
   }

   public void onClosed() {
      GuiScale.unlockScale();
      this.enumDropdown.close();
      this.tooltip = null;
      ProfileService config = SkiddyClient.skiddyClient.getConfigService();
      config.saveActiveConfig();
      SkiddyClient.minecraftClient.setScreenAndRender(SkiddyClient.skiddyClient.previousScreen);
      this.backgroundAlpha = 0.0;
      this.background.setA(0);
      this.searchPanel.reset();

      for (CategoryPanel panel : this.panels) {
         panel.reset();
      }
   }

   @Override
   public boolean mouseReleased(Click click) {
      double scale = GuiScale.screenToGui();
      Click scaledClick = new Click(click.x() * scale, click.y() * scale, click.buttonInfo());
      this.searchPanel.mouseReleased(scaledClick);

      for (CategoryPanel panel : this.panels) {
         panel.mouseReleased(scaledClick);
      }

      return super.mouseReleased(click);
   }

   private void renderTooltip(GuiRenderer renderer, String text, double x, double y) {
      if (text != null) {
         int length = text.length();
         if (length != 0) {
            int screenWidth = GuiScale.screenWidth();
            int wrapWidth = Math.max(40, Math.min(360, screenWidth - 32));
            long fontState = FontManager.getGeneration();
            boolean cacheValid = text.equals(this.tooltipText)
               && fontState == this.tooltipFontGeneration
               && !(this.tooltipWrapWidth < wrapWidth)
               && !(this.tooltipWrapWidth > wrapWidth);
            if (!cacheValid) {
               this.tooltipLines = TextWrapper.wrap(text, wrapWidth);
               this.tooltipText = text;
               this.tooltipFontGeneration = fontState;
               this.tooltipWrapWidth = wrapWidth;
               this.tooltipLinesWidth = 0.0;

               for (String line : this.tooltipLines) {
                  double widest = this.tooltipLinesWidth;
                  double lineWidth = renderer.textWidth(line);
                  this.tooltipLinesWidth = Math.max(widest, lineWidth);
               }
            }

            double lineHeight = renderer.fontHeight();
            int lineCount = this.tooltipLines.size();
            int screenHeight = GuiScale.screenHeight();
            double lineStep = lineHeight + 4.0;
            int fittingLines = (int)((screenHeight - 32) / (lineHeight + 4.0));
            int visibleLines = Math.min(lineCount, Math.max(1, fittingLines));
            double widest = this.tooltipLinesWidth;
            int currentScreenWidth = GuiScale.screenWidth();
            double boxWidth = widest + 20.0;
            double boxX = Math.max(10.0, Math.min(x, currentScreenWidth - boxWidth - 8.0));
            int currentScreenHeight = GuiScale.screenHeight();
            double boxHeight = visibleLines * lineStep + 16.0;
            double boxY = Math.max(10.0, Math.min(y, currentScreenHeight - boxHeight - 8.0));
            Color backgroundColor = Theme.panel(this.tooltipBackground, 250);
            renderer.fillRoundedRect(backgroundColor, boxX, boxY, boxWidth + boxX, boxHeight + boxY, 10.0);
            double textX = boxX + 10.0;
            double textY = boxY + 8.0;

            for (int index = 0; index < visibleLines; index++) {
               String line = this.tooltipLines.get(index);
               renderer.drawText(line, textX, index * lineStep + textY, Theme.TEXT);
            }
         }
      }
   }
}
