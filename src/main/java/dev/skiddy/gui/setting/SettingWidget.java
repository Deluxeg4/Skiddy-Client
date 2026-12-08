package dev.skiddy.gui.setting;

import dev.skiddy.SkiddyClient;
import dev.skiddy.animation.Animations;
import dev.skiddy.gui.ClickGuiScreen;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.GuiScale;
import dev.skiddy.gui.ModuleWidget;
import dev.skiddy.gui.Theme;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.text.TextRenderer;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.ChatMacroSetting;
import dev.skiddy.setting.ColorPaletteSetting;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.ItemColorMapSetting;
import dev.skiddy.setting.ItemSetSetting;
import dev.skiddy.setting.ItemSetting;
import dev.skiddy.setting.KeybindSetting;
import dev.skiddy.setting.NumberRangeSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.setting.StringListSetting;
import dev.skiddy.setting.StringSetting;
import dev.skiddy.util.ColorUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.KeyInput;

public abstract class SettingWidget {
   public static final Color TEXT = new Color(230, 230, 230);
   public static final Color HOVER = new Color(255, 255, 255, 20);
   public static final float HOVER_SPEED = 0.25F;
   private static final Map<Class<?>, SettingWidgetFactory> factories = new HashMap<>();
   public ModuleWidget owner;
   public Setting setting;
   public int offsetY;
   public boolean hovered;
   private String label = "";
   private String description = "";
   private Object descriptionValue = null;
   public Color accent;
   public float hover = 0.0F;
   public int x;
   public int y;
   public int right;
   public int bottom;
   private Color background;
   private final Color hoverColor = new Color();
   private static final String DESCRIPTION_SEPARATOR = ": ";

   public SettingWidget(ModuleWidget owner, Setting setting, int offsetY) {
      this.owner = owner;
      this.setting = setting;
      this.offsetY = offsetY;
      this.x = this.getX();
      this.y = this.getPanelY() + this.getModuleOffset() + offsetY;
      this.right = this.getX() + this.getWidth();
      this.bottom = this.getPanelY() + this.getModuleOffset() + offsetY + this.getHeight();
   }

   public static SettingWidget create(ModuleWidget owner, Setting setting, int offsetY) {
      for (Class<?> type = setting.getClass(); type != null; type = type.getSuperclass()) {
         SettingWidgetFactory factory = factories.get(type);
         if (factory != null) {
            return factory.create(owner, setting, offsetY);
         }
      }

      return null;
   }

   public int getX() {
      return this.owner.panel.getRenderX();
   }

   public int getPanelY() {
      return this.owner.panel.getRenderY();
   }

   public int getWidth() {
      return this.owner.panel.getWidth();
   }

   public int getHeight() {
      if (this instanceof BooleanSettingWidget && SkiddyClient.minecraftClient != null && SkiddyClient.minecraftClient.textRenderer != null) {
         double nameWidth = TextRenderer.get().getWidth(this.getLabel());
         if (nameWidth > this.getWidth() - 60) {
            return GuiScale.LAYOUT[3];
         }
      }

      if (this instanceof RangeSettingWidget) {
         return GuiScale.LAYOUT[4];
      } else {
         return this instanceof NumberSliderWidget ? GuiScale.LAYOUT[3] : GuiScale.LAYOUT[2];
      }
   }

   public int getModuleOffset() {
      return this.owner.offsetY;
   }

   public int getY() {
      return this.getPanelY() + this.getModuleOffset() + this.offsetY;
   }

   public void render(GuiRenderer renderer, int mouseX, int mouseY, float delta) {
      this.updateHovered(mouseX, mouseY);
      this.showTooltip(mouseX, mouseY);
      this.x = this.getX();
      this.y = this.getY();
      this.right = this.getX() + this.getWidth();
      this.bottom = this.y + this.getHeight();
      int backgroundColor = this.background != null ? this.background.getPacked() : 0;
      renderer.fillBox(this.x, this.y, this.right, this.bottom, backgroundColor);
      float hoverTarget = this.isHovered(mouseX, mouseY) && !this.owner.panel.dragging ? 1.0F : 0.0F;
      this.hover = (float)Animations.approach(this.hover, hoverTarget, 0.1);
      if (!this.owner.panel.dragging && this.hover > 0.001F) {
         this.hoverColor.set(HOVER).setA((int)(HOVER.getA() * this.hover));
         renderer.fillBox(this.x, this.y, this.right, this.bottom, this.hoverColor);
      }

      this.renderContent(renderer, mouseX, mouseY, delta);
   }

   public void renderValueBox(GuiRenderer renderer, int mouseX, int mouseY, String valueText) {
      double boxWidth = Math.min(this.getWidth() * 0.56, Math.max(58.0, renderer.textWidth(valueText) + 20.0));
      double boxX = this.getX() + this.getWidth() - boxWidth - 10.0;
      double boxY = this.getY() + (this.getHeight() - 24) / 2.0;
      Color boxColor = this.isHovered(mouseX, mouseY) ? Theme.fieldHovered() : Theme.field();
      renderer.drawGlassRect(boxColor, boxX, boxY, boxX + boxWidth, boxY + 24.0, 7.0);
      double textY = renderer.centerTextY(this.getY(), this.getHeight());
      String name = this.getLabel();
      double nameMaxWidth = boxX - this.getX() - 20.0;
      String trimmedName = renderer.trimText(name, nameMaxWidth);
      renderer.drawText(trimmedName, this.getX() + 10, textY, TEXT);
      String trimmedValue = renderer.trimText(valueText, boxWidth - 16.0);
      double valueWidth = renderer.textWidth(trimmedValue);
      renderer.drawText(trimmedValue, boxX + (boxWidth - valueWidth) / 2.0, textY, this.accent);
   }

   public abstract void renderContent(GuiRenderer var1, int var2, int var3, float var4);

   public String getLabel() {
      if (this.label.isEmpty()) {
         this.label = this.setting.getLabel();
      }

      return this.label;
   }

   public Object getTooltipValue() {
      return null;
   }

   public void init() {
      if (this.background == null) {
         this.background = new Color(0, 0, 0, 25);
      }

      this.accent = ColorUtil.accent(255, this.owner.settings.indexOf(this));
   }

   public void reset() {
      this.label = "";
      this.description = "";
      this.descriptionValue = null;
      this.accent = null;
      this.background = null;
      this.hover = 0.0F;
   }

   public void keyPressed(KeyInput input) {
   }

   public void mouseClicked(Click click, boolean doubleClick) {
   }

   public void mouseReleased(Click click) {
   }

   public void mouseDragged(Click click, double deltaX, double deltaY) {
   }

   public boolean isHovered(double mouseX, double mouseY) {
      if (!this.owner.expanded) {
         return false;
      } else if (!(mouseY < this.getPanelY() + this.getModuleOffset() + this.owner.animatedHeight)) {
         return false;
      } else if (!(mouseY >= this.getPanelY() + this.owner.panel.getRowHeight())) {
         return false;
      } else if (!(mouseY < GuiScale.screenHeight())) {
         return false;
      } else if (!(mouseX > this.getX())) {
         return false;
      } else if (!(mouseX < this.getX() + this.getWidth())) {
         return false;
      } else {
         return !(mouseY > this.offsetY + this.getModuleOffset() + this.getPanelY())
            ? false
            : mouseY < this.offsetY + this.getModuleOffset() + this.getPanelY() + this.getHeight();
      }
   }

   private void updateHovered(double mouseX, double mouseY) {
      this.hovered = this.isHovered(mouseX, mouseY);
   }

   public void showTooltip(int mouseX, int mouseY) {
      if (this.isHovered(mouseX, mouseY) && !this.owner.panel.dragging) {
         Object value = this.getTooltipValue();
         if (this.description.isEmpty() || !Objects.equals(value, this.descriptionValue)) {
            this.description = this.setting.getDescription();
            this.descriptionValue = value;
         }

         ClickGuiScreen screen = SkiddyClient.skiddyClient.clickGuiScreen;
         StringBuilder text = new StringBuilder();
         text.append(this.getLabel());
         screen.showTooltip(text.append(this.description.isBlank() ? "" : DESCRIPTION_SEPARATOR + this.description).toString(), mouseX + 18, mouseY + 24);
      }
   }

   static {
      factories.put(BooleanSetting.class, BooleanSettingWidget::new);
      factories.put(NumberSetting.class, NumberSliderWidget::new);
      factories.put(EnumSetting.class, EnumSettingWidget::new);
      factories.put(KeybindSetting.class, KeybindSettingWidget::new);
      factories.put(StringSetting.class, StringSettingWidget::new);
      factories.put(StringListSetting.class, StringListSettingWidget::new);
      factories.put(NumberRangeSetting.class, RangeSettingWidget::new);
      factories.put(ItemSetting.class, ItemSettingWidget::new);
      factories.put(ItemSetSetting.class, ItemSetSettingWidget::new);
      factories.put(ItemColorMapSetting.class, ItemColorMapSettingWidget::new);
      factories.put(ChatMacroSetting.class, ChatMacroSettingWidget::new);
      factories.put(ColorPaletteSetting.class, ColorPaletteSettingWidget::new);
   }
}
