package dev.skiddy.module.impl;

import dev.skiddy.SkiddyClient;
import dev.skiddy.event.HudRenderEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.gui.PanelRenderer;
import dev.skiddy.hud.HudEditorRegistry;
import dev.skiddy.hud.HudSettingsPanel;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.render.Renderer2D;
import dev.skiddy.render.Renderer3D;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.svg.SvgIconBaker;
import dev.skiddy.render.text.FontManager;
import dev.skiddy.render.text.TextRenderer;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.ColorPaletteSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.PositionSetting;
import dev.skiddy.setting.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.Window;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import org.joml.Matrix3x2fStack;

public class InventoryHUD extends Module {
   private static final Color iconBackground = new Color();
   private static final Color divider = new Color(255, 255, 255, 15);
   private static final Color emptyCell = new Color(255, 255, 255, 9);
   private static final Color filledCell = new Color();
   private ColorPaletteSetting accentColor;
   private NumberSetting scale;
   private BooleanSetting hotbar;
   private PositionSetting inventoryPosition;
   private long fontId = -1L;
   private float titleWidth;

   @Override
   public void init() {
      this.setModuleInfo(44, -1, ModuleCategory.RENDER);
      this.accentColor = new ColorPaletteSetting(41, 155, 100, 255);
      this.scale = new NumberSetting(29, 0.5, 3.0, 1.25, 0.05);
      this.hotbar = new BooleanSetting(116, false);
      this.inventoryPosition = new PositionSetting(62);
      Setting[] settings = new Setting[]{this.scale, this.hotbar, this.inventoryPosition, this.accentColor};
      this.addSettings(settings);
      HudSettingsPanel.register("Inventory", this);
      HudEditorRegistry.setListener("Inventory", this.inventoryPosition::set);
   }

   @Subscribe
   public void onHudRender(HudRenderEvent event) {
      if (this.client.player != null && this.client.world != null) {
         if (this.client.currentScreen != SkiddyClient.skiddyClient.clickGuiScreen) {
            DrawContext context = event.context;
            double scale = this.client.getWindow().getScaleFactor();
            int rows = 3 + (this.hotbar.isValue() ? 1 : 0);
            float maxSlotWidth = (this.client.getWindow().getFramebufferWidth() - 24.0F - 24.0F) / 9.0F - 4.0F;
            float maxSlotHeight = (this.client.getWindow().getFramebufferHeight() - 34.0F - 20.0F - (rows - 1) * 3.0F) / rows - 4.0F;
            float slotSize = Math.max(8.0F, Math.min(Math.round(20.0F * this.scale.getFloat()), Math.min(maxSlotWidth, maxSlotHeight)));
            float cellSize = slotSize + 4.0F;
            float gridWidth = 9.0F * cellSize + 24.0F;
            float gridHeight = rows * cellSize + (rows - 1) * 3.0F;
            String title = "Inventory";
            long fontId = FontManager.getGeneration();
            if (fontId != this.fontId) {
               this.fontId = fontId;
               this.titleWidth = (float)TextRenderer.get().getWidth(title);
            }

            float panelWidth = Math.max(24.0F + gridWidth, 52.0F + this.titleWidth);
            float bodyHeight = gridHeight + 12.0F;
            float panelHeight = 37.0F + bodyHeight;
            int framebufferWidth = this.client.getWindow().getFramebufferWidth();
            int framebufferHeight = this.client.getWindow().getFramebufferHeight();
            Window window = this.client.getWindow();
            float x;
            if (this.inventoryPosition.isSet()) {
               x = (float)(this.inventoryPosition.resolveX(panelWidth / scale, window.getScaledWidth()) * scale);
            } else {
               x = framebufferWidth - panelWidth - 10.0F;
            }

            float y;
            if (this.inventoryPosition.isSet()) {
               y = (float)(this.inventoryPosition.resolveY(panelHeight / scale, window.getScaledHeight()) * scale);
            } else {
               y = framebufferHeight - panelHeight - 10.0F;
            }

            float left = Math.max(0.0F, Math.min(x, framebufferWidth - panelWidth));
            float top = Math.max(0.0F, Math.min(y, framebufferHeight - panelHeight));
            HudEditorRegistry.register(
               "Inventory",
               Math.round(left / (float)scale),
               Math.round(top / (float)scale),
               Math.round(panelWidth / (float)scale),
               Math.round(panelHeight / (float)scale)
            );
            Color hudColor = HUD.panelColor();
            Color accent = this.accentColor.getColor();
            Renderer3D.useFramebufferProjection();
            TextRenderer.get().begin();
            Renderer2D.COLORED.beginBatch();
            PlayerInventory inventory = this.client.player.getInventory();
            PanelRenderer.drawGlass(left, top, left + panelWidth, top + panelHeight, 20.0, hudColor);
            float headerCenterY = top + 17.0F;
            Renderer2D.fillRoundedRect(
               iconBackground.set(accent).setA(28), left + 12.0F - 3.0F, headerCenterY - 11.0F, left + 12.0F + 19.0F, headerCenterY + 11.0F, 6.0
            );
            SvgIconBaker.draw("inventory", left + 12.0F, headerCenterY - 8.0F, 16.0, accent);
            TextRenderer.get().draw(title, left + 12.0F + 28.0F, headerCenterY - TextRenderer.get().getHeight() / 2.0, Color.WHITE, false);
            Renderer2D.fillBox(left + 12.0F, top + 34.0F, left + panelWidth - 12.0F, top + 34.0F + 1.0F, divider);
            float gridLeft = left + (panelWidth - gridWidth) / 2.0F;
            float gridTop = top + 34.0F + 6.0F;

            for (int row = 0; row < rows; row++) {
               for (int column = 0; column < 9; column++) {
                  float cellX = gridLeft + column * (cellSize + 3.0F);
                  float cellY = gridTop + row * (cellSize + 3.0F);
                  int slot = row < 3 ? 9 + row * 9 + column : column;
                  Color cellColor;
                  if (!inventory.getStack(slot).isEmpty()) {
                     cellColor = filledCell.set(accent).setA(22);
                  } else {
                     cellColor = emptyCell;
                  }

                  Renderer2D.fillRoundedRect(cellColor, cellX, cellY, cellX + cellSize, cellY + cellSize, Math.min(7.0F, cellSize / 4.0F));
               }
            }

            Renderer2D.COLORED.endBatch();
            TextRenderer.get().end();
            Matrix3x2fStack matrices = context.getMatrices();
            ItemCooldownManager cooldowns = this.client.player.getItemCooldownManager();
            float tickProgress = this.client.getRenderTickCounter().getTickProgress(true);

            for (int row = 0; row < rows; row++) {
               for (int column = 0; column < 9; column++) {
                  ItemStack stack = inventory.getStack(row < 3 ? 9 + row * 9 + column : column);
                  if (!stack.isEmpty()) {
                     float itemX = gridLeft + column * (cellSize + 3.0F) + 2.0F;
                     float itemY = gridTop + row * (cellSize + 3.0F) + 2.0F;
                     matrices.pushMatrix();
                     matrices.translate((float)(itemX / scale), (float)(itemY / scale));
                     matrices.scale((float)(slotSize / 16.0F / scale), (float)(slotSize / 16.0F / scale));
                     context.drawItem(stack, 0, 0);
                     if (stack.getCount() != 1 || stack.isItemBarVisible() || cooldowns.getCooldownProgress(stack, tickProgress) > 0.0F) {
                        context.drawStackOverlay(this.client.textRenderer, stack, 0, 0);
                     }

                     matrices.popMatrix();
                  }
               }
            }

            Renderer3D.useScaledProjection();
         }
      }
   }
}
