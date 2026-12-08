package dev.skiddy.gui;

import dev.skiddy.animation.Animations;
import dev.skiddy.module.impl.ClickGUI;
import dev.skiddy.render.color.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.KeyInput;

public abstract class Panel {
   public static final int CORNER_RADIUS = 6;
   public List<ModuleWidget> children = new ArrayList<>();
   public int x;
   public int y;
   public Color background;
   public boolean dragging;
   public boolean expanded;
   public ClickGuiScreen screen;
   public int width;
   private double contentHeight;
   private double scroll;
   private double totalHeight;
   public int renderX;
   public int renderY;
   public int dragOffsetX;
   public int dragOffsetY;
   public float hover = 0.0F;
   private double backgroundAlpha;
   private final Color backgroundColor = new Color(0, 0, 0, 0);
   private int lastAlpha = -1;
   private boolean backgroundDirty = true;

   public Panel(int x, ClickGuiScreen screen) {
      this.x = x;
      this.y = 50;
      this.width = 230;
      this.dragging = false;
      this.expanded = true;
      this.screen = screen;
      this.renderX = x;
      this.renderY = 50;
   }

   public void buildContent() {
      this.init();
   }

   public abstract void init();

   public abstract void renderHeader(GuiRenderer var1, float var2);

   public void drawHeaderIcon(GuiRenderer renderer, String icon, String title, Color iconColor) {
      double centerY = this.renderY + this.getRowHeight() / 2.0;
      renderer.drawIcon(icon, this.renderX + 10, centerY - 9.0, 18.0, iconColor);
      String trimmedTitle = renderer.trimText(title.toUpperCase(Locale.ROOT), this.width - 65);
      renderer.drawText(trimmedTitle, this.renderX + 32, renderer.centerTextY(this.renderY, this.getRowHeight()), Theme.TEXT);
      renderer.drawIcon(this.expanded ? "minus" : "plus", this.renderX + this.width - 15 - 6.0, centerY - 6.0, 12.0, Theme.TEXT_SECONDARY);
   }

   public abstract Color getAccent(int var1);

   public abstract int getRowHeight();

   public abstract int getContentOffset();

   public void renderBackgroundHover(GuiRenderer renderer, int mouseX, int mouseY, float delta) {
      int alpha = ClickGUI.windowAlpha.getInt();
      if (alpha != this.lastAlpha) {
         this.backgroundDirty = true;
         this.lastAlpha = alpha;
      }

      if (this.backgroundDirty) {
         Color target = new Color(25, 25, 30, alpha);
         if (this.background == null) {
            this.background = new Color(25, 25, 30, alpha);
            this.backgroundAlpha = alpha;
         } else {
            this.backgroundAlpha = Animations.approach(this.backgroundAlpha, alpha, 0.12);
            int animatedAlpha = (int)Math.round(this.backgroundAlpha);
            this.background.setA(animatedAlpha);
            if (Math.abs(this.background.getA() - alpha) < 2) {
               this.background = target;
               this.backgroundDirty = false;
            }
         }
      }

      float previousHover = this.hover;
      double hoverTarget = this.isOverHeader(mouseX, mouseY) && !this.dragging ? 1.0 : 0.0;
      this.hover = (float)Animations.approach(previousHover, hoverTarget, 0.12);
      if (this.expanded) {
         this.layOutOut(delta);
      }

      double height = this.getRowHeight();
      boolean anyOpen = false;
      if (this.expanded) {
         height = this.getContentOffset();

         for (ModuleWidget widget : this.children) {
            if (widget.isVisible()) {
               height += widget.animatedHeight;
               if (widget.expanded || widget.animatedHeight > this.getRowHeight() + 1) {
                  anyOpen = true;
               }
            }
         }
      }

      double screenLimit = GuiScale.screenHeight() - this.renderY - 8;
      double compactLimit = this.getRowHeight() + GuiScale.LAYOUT[1] * 6 + 10;
      height = Math.min(height, Math.max(this.getRowHeight(), anyOpen ? screenLimit : Math.min(screenLimit, compactLimit)));
      this.contentHeight = height;
      int left = this.renderX;
      int top = this.renderY;
      int right = this.renderX + this.width;
      double bottom = this.renderY + height;
      double radius = ClickGUI.roundness.getValue();
      Color color = ClickGUI.blur.isValue() ? Theme.window(this.backgroundColor, this.background.getA()) : Theme.window();
      double opacity = ClickGUI.blur.isValue() && this.background.getA() > 0 ? 1.0 : this.background.getA() / 255.0;
      renderer.drawGlassPanel(left, top, right, bottom, radius, color, opacity);
      if (this.hover > 0.001) {
         renderer.fillRoundedRect(
            new Color(255, 255, 255, (int)(14.0F * this.hover)),
            this.renderX + 1,
            this.renderY + 1,
            this.renderX + this.width - 1,
            this.renderY + this.getRowHeight(),
            6.0
         );
      }

      renderer.fillBox(
         this.renderX + 10, this.renderY + this.getRowHeight() - 1, this.renderX + this.width - 10, this.renderY + this.getRowHeight(), Theme.DIVIDER
      );
      this.renderHeader(renderer, delta);
      if (this.expanded) {
         this.renderVisibleModule(renderer, mouseX, mouseY, delta);
      }
   }

   public void renderVisibleModule(GuiRenderer renderer, int mouseX, int mouseY, float delta) {
      int clipX = this.renderX;
      int clipY = this.renderY + this.getRowHeight();
      int clipWidth = this.width;
      int clipHeight = (int)Math.max(0.0, Math.min(this.contentHeight - this.getRowHeight(), GuiScale.screenHeight() - clipY));
      if (clipHeight > 0) {
         renderer.pushScissorRectangle(clipX, clipY, clipWidth, clipHeight);

         for (ModuleWidget widget : this.children) {
            if (widget.isVisible() && this.renderY + widget.offsetY < clipY + clipHeight && this.renderY + widget.offsetY + widget.animatedHeight > clipY) {
               widget.renderRow(renderer, mouseX, mouseY, delta);
            }
         }

         renderer.popScissorRectangle();
      }
   }

   public void layOutOut(float delta) {
      int offset = this.getContentOffset();

      for (ModuleWidget widget : this.children) {
         if (widget.isVisible()) {
            widget.collapseAll();
            double targetHeight = widget.expanded ? widget.expandedHeight : this.getRowHeight();
            if (ClickGUI.animations.is(AnimationMode.Off)) {
               widget.animatedHeight = targetHeight;
            } else {
               widget.animatedHeight = Animations.approach(widget.animatedHeight, targetHeight, 0.12);
            }

            double rowHeight = widget.animatedHeight;
            widget.offsetY = offset - (int)this.scroll;
            offset += (int)rowHeight;
         }
      }

      this.totalHeight = offset;
      double maxScroll = Math.max(0.0, this.totalHeight - this.contentHeight);
      if (this.scroll > maxScroll) {
         this.scroll = maxScroll;
      }
   }

   public boolean scrollBy(double mouseX, double mouseY, double amount) {
      if (this.expanded && this.getContentOffset() == this.getRowHeight()) {
         double maxScroll = Math.max(0.0, this.totalHeight - this.contentHeight);
         if (maxScroll <= 0.5) {
            return false;
         } else if (!(mouseX < this.renderX)
            && !(mouseX > this.renderX + this.width)
            && !(mouseY < this.renderY + this.getRowHeight())
            && !(mouseY > this.renderY + this.contentHeight)) {
            this.scroll = Math.max(0.0, Math.min(maxScroll, this.scroll - amount * 24.0));
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public void keyPressed(KeyInput keyInput) {
      if (this.expanded) {
         for (ModuleWidget widget : this.children) {
            if (widget.isVisible()) {
               widget.keyPressed(keyInput);
            }
         }
      }
   }

   public void reset() {
      this.background = null;
      this.backgroundDirty = true;
      this.lastAlpha = -1;

      for (ModuleWidget element : this.children) {
         element.reset();
      }

      this.dragging = false;
   }

   public void mouseClicked(Click click, boolean doubled) {
      if (this.isOverHeader(click.x(), click.y())) {
         int toggleX = this.renderX + this.width - 20;
         int toggleY = this.renderY;
         boolean onToggle = click.x() >= toggleX && click.x() <= toggleX + 15 && click.y() >= toggleY && click.y() <= toggleY + this.getRowHeight();
         switch (click.button()) {
            case 0:
               if (onToggle) {
                  this.expanded = !this.expanded;
               } else if (!this.screen.isDraggingPanel()) {
                  this.dragging = true;
                  this.dragOffsetX = (int)(click.x() - this.x);
                  this.dragOffsetY = (int)(click.y() - this.y);
               }
               break;
            case 1:
               if (!this.dragging) {
                  this.expanded = !this.expanded;
               }
         }
      }

      if (this.expanded) {
         for (ModuleWidget widget : this.children) {
            if (widget.isVisible()) {
               widget.mouseClicked(click, doubled);
            }
         }
      }
   }

   public void mouseDragged(Click click, double deltaX, double deltaY) {
      if (this.expanded) {
         for (ModuleWidget widget : this.children) {
            if (widget.isVisible()) {
               widget.mouseDragged(click, deltaX, deltaY);
            }
         }
      }
   }

   public void mouseReleased(Click click) {
      if (click.button() == 0 && this.dragging) {
         this.dragging = false;
      }

      for (ModuleWidget widget : this.children) {
         if (widget.isVisible()) {
            widget.mouseReleased(click);
         }
      }
   }

   public void render(double progress) {
      this.renderX = this.x;
      this.renderY = this.y;
      this.renderY = (int)(this.renderY + progress * 20.0);
      this.setY((int)(this.y + progress * 20.0));
   }

   public void mouseMoved(double mouseX, double mouseY) {
      if (this.dragging) {
         this.x = (int)Math.round(mouseX - this.dragOffsetX);
         this.y = (int)Math.round(mouseY - this.dragOffsetY);
      }

      this.renderX = this.x;
      this.renderY = this.y;
   }

   public boolean isInside(double mouseX, double mouseY) {
      if (!(mouseX >= this.renderX)) {
         return false;
      }

      if (!(mouseX < this.renderX + this.width)) {
         return false;
      }

      if (!(mouseY >= Math.max(0, this.renderY))) {
         return false;
      }

      int screenHeight = GuiScale.screenHeight();
      return mouseY < Math.min(screenHeight, this.renderY + Math.max(this.getRowHeight(), this.contentHeight));
   }

   public int getRenderX() {
      return this.renderX;
   }

   public void setX(int x) {
      this.x = x;
   }

   public int getRenderY() {
      return this.renderY;
   }

   public void setY(int y) {
      this.y = y;
   }

   public int getWidth() {
      return this.width;
   }

   public int getHeaderHeight() {
      return this.getRowHeight();
   }

   public boolean isOverHeader(double mouseX, double mouseY) {
      if (!(mouseX > this.renderX)) {
         return false;
      } else if (!(mouseX < this.renderX + this.width)) {
         return false;
      } else {
         return !(mouseY > this.renderY) ? false : mouseY < this.renderY + this.getRowHeight();
      }
   }

   public boolean isOverHeaderToggle(double mouseX, double mouseY) {
      if (!(mouseX > this.renderX)) {
         return false;
      } else if (!(mouseX < this.renderX + this.width)) {
         return false;
      } else {
         return !(mouseY > this.renderY) ? false : mouseY < this.renderY + this.getRowHeight();
      }
   }
}
