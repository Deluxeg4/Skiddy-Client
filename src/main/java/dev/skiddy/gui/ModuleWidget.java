package dev.skiddy.gui;

import dev.skiddy.SkiddyClient;
import dev.skiddy.animation.Animations;
import dev.skiddy.gui.popup.ProxySettingsScreen;
import dev.skiddy.gui.setting.NumberSliderWidget;
import dev.skiddy.gui.setting.SettingWidget;
import dev.skiddy.gui.widget.ToggleSwitch;
import dev.skiddy.module.Module;
import dev.skiddy.module.impl.Proxy;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.ColorUtil;
import dev.skiddy.util.NumberUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.KeyInput;

public class ModuleWidget {
   private static final Color ENABLED_COLOR = new Color(65, 105, 225);
   private static final Color TOGGLE_OFF = new Color(180, 180, 180);
   private static final Color KNOB_SHADOW = new Color(0, 0, 0, 110);
   private static final Color KNOB_HIGHLIGHT = new Color(255, 255, 255, 75);
   private final Color disabledBar = new Color();
   public List<SettingWidget> settings = new ArrayList<>();
   public Panel panel;
   public Module module;
   public int offsetY;
   public boolean expanded;
   public int expandedHeight;
   public double animatedHeight;
   private float hover = 0.0F;
   private float enabled = 0.0F;
   private boolean visible = true;
   private float fade = 1.0F;
   private int index = -1;
   private String name = "";
   private String description = "";
   private long tooltipFontGeneration = -1L;
   private int width = -1;
   private String displayName = "";
   private double nameScale = 1.0;
   private boolean moduleEnabled;
   private static final String SETTINGS_HINT = "\nClick to open settings.";

   public ModuleWidget(Panel panel, Module module, int offsetY) {
      this.panel = panel;
      this.module = module;
      this.offsetY = offsetY;
      this.expanded = false;
      this.expandedHeight = panel.getRowHeight();
      this.animatedHeight = panel.getRowHeight();

      for (Setting element : module.getSettings()) {
         SettingWidget widget = SettingWidget.create(this, element, this.expandedHeight);
         if (widget != null) {
            this.settings.add(widget);
         }

         this.expandedHeight = this.expandedHeight + panel.getRowHeight();
      }
   }

   public boolean isVisible() {
      return this.visible;
   }

   public void setVisible(boolean visible) {
      this.visible = visible;
   }

   public void renderRow(GuiRenderer renderer, int mouseX, int mouseY, float delta) {
      this.fade = (float)Animations.approach(this.fade, this.visible ? 1.0F : 0.0F, 0.12);
      if (!(this.fade < 0.01F)) {
         this.animateHover(mouseX, mouseY, delta);
         this.index = this.panel.children.indexOf(this);
         int x = this.panel.getRenderX();
         int y = this.panel.getRenderY() + this.offsetY;
         int width = this.panel.getWidth();
         int height = this.panel.getRowHeight();
         this.renderBackground(renderer, x, y, width, height);
         this.renderEnabledBar(renderer, x, y, height);
         this.renderToggle(renderer, x, y, width, height);
         if (this.expanded) {
            renderer.pushScissorRectangle(x, y + height, width, Math.max(0.0, this.animatedHeight - height));

            try {
               this.renderSettings(renderer, mouseX, mouseY, delta);
            } finally {
               renderer.popScissorRectangle();
            }
         }

         if (this.isHovered(mouseX, mouseY)) {
            if (!this.panel.dragging) {
               if (this.description.isEmpty()) {
                  this.description = this.module.getDescription();
               }

               String tooltip = this.description;
               if (this.module instanceof Proxy) {
                  tooltip = tooltip + "\nClick to open settings.";
               }

               if (renderer.textWidth(this.getName()) > width - 58) {
                  tooltip = this.getName() + "\n" + tooltip;
               }

               SkiddyClient.skiddyClient.clickGuiScreen.showTooltip(tooltip, mouseX + 20, mouseY + 20);
            }
         }
      }
   }

   public String getName() {
      if (this.name.isEmpty()) {
         this.name = this.module.getName();
         this.tooltipFontGeneration = -1L;
      }

      return this.name;
   }

   private void animateHover(int mouseX, int mouseY, float delta) {
      float hoverTarget = this.isHovered(mouseX, mouseY) && !this.panel.dragging ? 0.5F : 0.0F;
      this.hover = (float)Animations.approach(this.hover, hoverTarget, 0.1);
      this.moduleEnabled = this.module.isEnabled();
      this.enabled = (float)Animations.approach(this.enabled, this.moduleEnabled ? 1.0 : 0.0, 0.1);
      this.enabled = (float)NumberUtil.clamp(this.enabled, 0.0, 1.0);
   }

   private void renderBackground(GuiRenderer renderer, int x, int y, int width, int height) {
      int baseAlpha = 0;
      int baseColor = baseAlpha << 24 | 1644830;
      int color = baseColor;
      if (this.hover > 0.01F) {
         int hoverAlpha = (int)(20.0F * this.fade);
         int hoverColor = hoverAlpha << 24 | 16777215;
         color = ColorUtil.lerp(baseColor, hoverColor, this.hover);
      }

      boolean isLast = this.index == this.panel.children.size() - 1;
      if (isLast && !this.expanded) {
         renderer.fillRoundedRect(color, x, y, x + width, y + height, 0.0, 0.0, 6.0, 6.0);
      } else if (isLast && this.expanded) {
         renderer.fillRoundedRect(color, x, y, x + width, y + height, 0.0, 0.0, 0.0, 0.0);
      } else {
         renderer.fillBox(x, y, x + width, y + height, color);
      }
   }

   private void renderEnabledBar(GuiRenderer renderer, int x, int y, int height) {
      if (!(this.fade <= 0.01F)) {
         Color color = this.panel.getAccent(this.index);
         int alpha = (int)((110.0F + 145.0F * this.enabled) * this.fade);
         int barColor = alpha << 24 | color.getR() << 16 | color.getG() << 8 | color.getB();
         renderer.fillRoundedRect(barColor, x + 8, y + 4, x + 11, y + height - 4, 1.5, 1.5, 1.5, 1.5);
      }
   }

   private void renderToggle(GuiRenderer renderer, int x, int y, int width, int height) {
      int onAlpha = (int)(255.0F * this.fade);
      int offAlpha = (int)(TOGGLE_OFF.getA() * this.fade);
      int textColor = ColorUtil.lerp(offAlpha << 24 | 10467540, onAlpha << 24 | 13822719, this.enabled);
      long fontVersion = FontManager.getGeneration();
      String name = this.getName().toUpperCase(Locale.ROOT);
      if (this.tooltipFontGeneration != fontVersion || this.width != width) {
         double nameWidth = renderer.textWidth(name);
         this.nameScale = Math.max(0.75, Math.min(1.0, (width - 58) / Math.max(1.0, nameWidth)));
         this.displayName = renderer.trimText(name, (width - 58) / this.nameScale);
         this.tooltipFontGeneration = fontVersion;
         this.width = width;
      }

      double textY = renderer.centerTextY(y, height, this.nameScale);
      renderer.drawText(this.displayName, x + 18, textY, this.disabledBar.setPacked(textColor), this.nameScale);
      renderer.pushAlphaStack(this.fade);

      try {
         double arrowX = ToggleSwitch.switchX(x, width);
         ToggleSwitch.drawSwitch(renderer, arrowX, y + height / 2.0, this.enabled, Theme.accent());
      } finally {
         renderer.popAlphaStack();
      }
   }

   public void collapseAll() {
      int offset = this.panel.getRowHeight();

      for (SettingWidget widget : this.settings) {
         if (widget.setting.meetsVisibilityCondition()) {
            widget.offsetY = offset;
            offset += widget.getHeight();
         }
      }

      this.expandedHeight = offset;
   }

   private void renderSettings(GuiRenderer renderer, int mouseX, int mouseY, float delta) {
      for (SettingWidget widget : this.settings) {
         if (widget.setting.meetsVisibilityCondition()) {
            double top = this.panel.getRenderY() + this.offsetY + widget.offsetY;
            if (!(top > GuiScale.screenHeight())) {
               double bottom = top + widget.getHeight();
               if (!(bottom < 0.0)) {
                  widget.init();
                  widget.render(renderer, mouseX, mouseY, delta);
               }
            }
         }
      }

      this.renderSliderKnobs(renderer);
   }

   private void renderSliderKnobs(GuiRenderer renderer) {
      for (SettingWidget widget : this.settings) {
         if (widget.setting.meetsVisibilityCondition()) {
            double top = this.panel.getRenderY() + this.offsetY + widget.offsetY;
            if (!(top > GuiScale.screenHeight())) {
               double bottom = top + widget.getHeight();
               if (!(bottom < 0.0) && widget instanceof NumberSliderWidget slider) {
                  double knobY = slider.getPanelY() + slider.offsetY + slider.getModuleOffset() + 40.0;
                  float pressed = slider.hoverProgress;
                  double knobX = slider.getX() + slider.knobX;
                  this.renderKnob(renderer, knobX, knobY, pressed);
               }
            }
         }
      }
   }

   private void renderKnob(GuiRenderer renderer, double x, double y, float pressed) {
      double radius = 3.5 + 2.0 * pressed;
      renderer.drawGlassCircle(KNOB_SHADOW, x, y, radius + 1.5);
      renderer.drawGlassCircle(Color.WHITE, x, y, radius);
      renderer.drawGlassCircle(KNOB_HIGHLIGHT, x, y - radius * 0.2, radius * 0.55);
   }

   public void layoutSettings() {
      for (ModuleWidget element : this.panel.children) {
         element.expanded = false;
      }
   }

   public void keyPressed(KeyInput keyInput) {
      if (this.visible && this.expanded) {
         for (SettingWidget widget : this.settings) {
            if (widget.setting.meetsVisibilityCondition()) {
               widget.keyPressed(keyInput);
            }
         }
      }
   }

   public void mouseDragged(Click click, double deltaX, double deltaY) {
      if (this.visible) {
         if (this.expanded) {
            for (SettingWidget widget : this.settings) {
               if (widget.setting.meetsVisibilityCondition()) {
                  widget.mouseDragged(click, deltaX, deltaY);
               }
            }
         }
      }
   }

   public void mouseClicked(Click click, boolean doubled) {
      if (this.visible) {
         if (this.isHovered(click.x(), click.y())) {
            if (this.module instanceof Proxy proxy) {
               this.expanded = false;
               if (click.button() == 0 || click.button() == 1) {
                  SkiddyClient.minecraftClient.setScreen(new ProxySettingsScreen(proxy, SkiddyClient.minecraftClient.currentScreen));
               }

               return;
            }

            if (click.button() == 0) {
               double switchX = ToggleSwitch.switchX(this.panel.getRenderX(), this.panel.getWidth());
               double switchY = this.panel.getRenderY() + this.offsetY + this.panel.getRowHeight() / 2.0;
               if (ToggleSwitch.isOverSwitch(click.x(), click.y(), switchX, switchY)) {
                  this.module.toggle();
               } else if (!this.module.getSettings().isEmpty() && click.x() > this.panel.getRenderX() + this.panel.getWidth() - 25) {
                  if (!this.expanded) {
                     this.layoutSettings();
                  }

                  this.expanded = !this.expanded;
               } else {
                  this.module.toggle();
               }
            } else if (click.button() == 1) {
               if (this.module.getSettings().isEmpty()) {
                  return;
               }

               if (!this.expanded) {
                  this.layoutSettings();
               }

               this.expanded = !this.expanded;
            }
         }

         if (this.expanded) {
            for (SettingWidget widget : this.settings) {
               if (widget.setting.meetsVisibilityCondition()) {
                  widget.mouseClicked(click, doubled);
               }
            }
         }
      }
   }

   public void reset() {
      this.name = "";
      this.description = "";
      this.hover = 0.0F;
      this.enabled = this.module.isEnabled() ? 1.0F : 0.0F;

      for (SettingWidget element : this.settings) {
         element.reset();
      }
   }

   public void mouseReleased(Click click) {
      if (this.visible) {
         for (SettingWidget widget : this.settings) {
            if (widget.setting.meetsVisibilityCondition()) {
               widget.mouseReleased(click);
            }
         }
      }
   }

   public boolean isHovered(double x, double y) {
      if (!(x > this.panel.getRenderX())) {
         return false;
      } else if (!(x < this.panel.getRenderX() + this.panel.getWidth())) {
         return false;
      } else {
         return !(y > this.panel.getRenderY() + this.offsetY) ? false : y < this.panel.getRenderY() + this.offsetY + this.panel.getRowHeight();
      }
   }
}
