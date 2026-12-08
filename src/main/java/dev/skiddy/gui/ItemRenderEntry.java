package dev.skiddy.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.skiddy.SkiddyClient;
import dev.skiddy.render.GlobalScissorState;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.svg.SvgIconBaker;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

public class ItemRenderEntry {
   private static final int KIND_ICON = 1;
   private static final int KIND_ITEM = 2;
   private final Color iconColour = new Color();
   private int kind;
   private String iconName;
   private DrawContext drawContext;
   private ItemStack itemStack;
   private double x;
   private double y;
   private double iconSize;
   private int itemSize;
   private float itemScale;
   private boolean compensateGuiScale;
   private boolean centredItem;
   private boolean clipped;
   private double clipX;
   private double clipY;
   private double clipWidth;
   private double clipHeight;

   public void setClip(boolean clipped, double x, double y, double width, double height) {
      this.clipped = clipped;
      this.clipX = x;
      this.clipY = y;
      this.clipWidth = width;
      this.clipHeight = height;
   }

   public void setIcon(String icon, double x, double y, double size, Color color) {
      this.kind = 1;
      this.iconName = icon;
      this.x = x;
      this.y = y;
      this.iconSize = size;
      this.iconColour.set(color);
   }

   public void setItem(DrawContext context, ItemStack stack, int x, int y, int size, float scale, boolean compensateGuiScale, boolean centered) {
      this.kind = 2;
      this.drawContext = context;
      this.itemStack = stack;
      this.x = x;
      this.y = y;
      this.itemSize = size;
      this.itemScale = scale;
      this.compensateGuiScale = compensateGuiScale;
      this.centredItem = centered;
   }

   public void flush() {
      if (this.kind == 1) {
         this.drawIcon();
      } else {
         this.drawItem();
      }

      this.iconName = null;
      this.drawContext = null;
      this.itemStack = null;
   }

   private void drawIcon() {
      if (!this.clipped) {
         SvgIconBaker.draw(this.iconName, this.x, this.y, this.iconSize, this.iconColour);
      } else {
         GlobalScissorState scissorState = (GlobalScissorState)RenderSystem.getDevice();
         int framebufferHeight = SkiddyClient.minecraftClient.getWindow().getFramebufferHeight();
         double scale = GuiScale.pixelScale();
         int left = (int)Math.floor(this.clipX * scale);
         int top = (int)Math.floor(this.clipY * scale);
         int right = (int)Math.ceil((this.clipX + this.clipWidth) * scale);
         int bottom = (int)Math.ceil((this.clipY + this.clipHeight) * scale);
         scissorState.pushGlobalScissor(left, framebufferHeight - bottom, Math.max(0, right - left), Math.max(0, bottom - top));

         try {
            SvgIconBaker.draw(this.iconName, this.x, this.y, this.iconSize, this.iconColour);
         } finally {
            scissorState.popGlobalScissor();
         }
      }
   }

   private void drawItem() {
      if (this.clipped) {
         double scale = GuiScale.pixelScale() / SkiddyClient.minecraftClient.getWindow().getScaleFactor();
         int bottom = (int)Math.ceil((this.clipY + this.clipHeight) * scale);
         int right = (int)Math.ceil((this.clipX + this.clipWidth) * scale);
         int top = (int)Math.floor(this.clipY * scale);
         int left = (int)Math.floor(this.clipX * scale);
         this.drawContext.enableScissor(left, top, right, bottom);
      }

      try {
         if (this.centredItem) {
            GuiRenderer.drawItemCentered(this.drawContext, this.itemStack, (int)this.x, (int)this.y, this.itemSize, this.itemScale);
         } else {
            GuiRenderer.drawItem(this.drawContext, this.itemStack, (int)this.x, (int)this.y, this.itemScale, this.compensateGuiScale);
         }
      } finally {
         if (this.clipped) {
            this.drawContext.disableScissor();
         }
      }
   }
}
