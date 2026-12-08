package dev.skiddy.gui.setting;

import dev.skiddy.animation.Animations;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.ModuleWidget;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.KeybindSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.KeyUtils;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.KeyInput;

public class KeybindSettingWidget extends SettingWidget {
   private static final Color BOX = new Color(30, 30, 35, 200);
   private static final Color BOX_HOVERED = new Color(40, 40, 48, 220);
   private static final Color BOX_LISTENING = new Color(45, 40, 55, 230);
   private static final Color BOX_BORDER = new Color(255, 255, 255, 30);
   private final KeybindSetting keybindSetting;
   private float hoverProgress = 0.0F;
   private int cachedKey = Integer.MIN_VALUE;
   private String keyName = "";

   public KeybindSettingWidget(ModuleWidget owner, Setting setting, int offsetY) {
      super(owner, setting, offsetY);
      this.keybindSetting = (KeybindSetting)setting;
   }

   private String getKeyName() {
      int keyCode = this.keybindSetting.getKey();
      if (keyCode != this.cachedKey) {
         this.cachedKey = keyCode;
         this.keyName = KeyUtils.getKeyName(keyCode);
      }

      return this.keyName;
   }

   @Override
   public void renderContent(GuiRenderer renderer, int mouseX, int mouseY, float delta) {
      float listenTarget = this.keybindSetting.isListening() ? 1.0F : 0.0F;
      this.hoverProgress = (float)Animations.approach(this.hoverProgress, listenTarget, 0.1);
      int top = this.getPanelY() + this.getModuleOffset() + this.offsetY;
      float fontHeight = (float)renderer.fontHeight();
      String label = this.keybindSetting.isListening() ? "Listening.." : this.getKeyName();
      float boxWidth = this.boxWidth(renderer, label);
      float boxHeight = fontHeight + 8.0F;
      float boxX = this.getX() + this.getWidth() - boxWidth - 10.0F;
      float boxY = top + (this.getHeight() - boxHeight) / 2.0F;
      float nameMaxWidth = boxX - this.getX() - 20.0F;
      String name = this.getLabel();
      renderer.drawText(renderer.trimText(name, nameMaxWidth), this.getX() + 10, renderer.centerTextY(top, this.getHeight()), TEXT);
      boolean boxHovered = this.inside(mouseX, mouseY, boxX, boxY, boxWidth, boxHeight);
      boolean listening = this.keybindSetting.isListening();
      Color boxColor = listening ? BOX_LISTENING : (boxHovered ? BOX_HOVERED : BOX);
      renderer.drawGlassRect(BOX_BORDER, boxX, boxY, boxX + boxWidth, boxY + boxHeight, 5.0);
      renderer.drawGlassRect(boxColor, boxX + 1.0F, boxY + 1.0F, boxX + boxWidth - 1.0F, boxY + boxHeight - 1.0F, 4.0);
      if (this.hoverProgress > 0.01F) {
         float pulse = (float)Math.abs(Math.sin(System.currentTimeMillis() / 500.0)) * 0.2F * this.hoverProgress;
         Color glow = new Color(this.accent.getR(), this.accent.getG(), this.accent.getB(), (int)(255.0F * pulse));
         renderer.drawGlassRect(glow, boxX, boxY, boxX + boxWidth, boxY + boxHeight, 5.0);
      }

      double textY = renderer.centerTextY(boxY, boxHeight);
      String keyText = renderer.trimText(label, boxWidth - 20.0F);
      double keyTextX = boxX + (boxWidth - renderer.textWidth(keyText)) / 2.0;
      renderer.drawText(keyText, keyTextX, textY, listening ? Color.WHITE : this.accent);
   }

   private float boxWidth(GuiRenderer renderer, String label) {
      return Math.min(this.getWidth() * 0.56F, Math.max((float)Math.ceil(renderer.textWidth(label)) + 20.0F, 60.0F));
   }

   private boolean inside(double mouseX, double mouseY, float x, float y, float width, float height) {
      if (!(mouseX >= x)) {
         return false;
      } else if (!(mouseX <= x + width)) {
         return false;
      } else {
         return !(mouseY >= y) ? false : mouseY <= y + height;
      }
   }

   public boolean onMouseButton(int button) {
      if (!this.keybindSetting.isListening()) {
         return false;
      }

      this.keybindSetting.setKey(button);
      this.keybindSetting.setListening(false);
      return true;
   }

   public boolean onKey(KeyInput input) {
      if (!this.keybindSetting.isListening()) {
         return false;
      } else if (input.getKeycode() == 256) {
         this.keybindSetting.setListening(false);
         return true;
      } else if (input.getKeycode() == 259) {
         this.keybindSetting.setKey(-1);
         this.keybindSetting.setListening(false);
         return true;
      } else {
         this.keybindSetting.setKey(input.getKeycode());
         this.keybindSetting.setListening(false);
         return true;
      }
   }

   @Override
   public void mouseClicked(Click click, boolean doubleClick) {
      if (this.onMouseButton(click.button())) {
         super.mouseClicked(click, doubleClick);
      } else {
         int top = this.getPanelY() + this.getModuleOffset() + this.offsetY;
         float fontHeight = (float)GuiRenderer.INSTANCE.fontHeight();
         String label = this.keybindSetting.isListening() ? "Listening.." : this.getKeyName();
         float boxWidth = this.boxWidth(GuiRenderer.INSTANCE, label);
         float boxHeight = fontHeight + 8.0F;
         float boxX = this.getX() + this.getWidth() - boxWidth - 10.0F;
         float boxY = top + (this.getHeight() - boxHeight) / 2.0F;
         if (this.isHovered(click.x(), click.y()) && this.inside(click.x(), click.y(), boxX, boxY, boxWidth, boxHeight) && click.button() == 0) {
            this.keybindSetting.setListening(true);
         }

         super.mouseClicked(click, doubleClick);
      }
   }

   @Override
   public void keyPressed(KeyInput input) {
      if (!this.onKey(input)) {
         super.keyPressed(input);
      }
   }

   @Override
   public void reset() {
      super.reset();
      this.keybindSetting.setListening(false);
      this.hoverProgress = 0.0F;
   }
}
