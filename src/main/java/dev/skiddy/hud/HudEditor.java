package dev.skiddy.hud;

import dev.skiddy.SkiddyClient;
import dev.skiddy.gui.Theme;
import dev.skiddy.render.color.Color;
import java.util.Map;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import org.lwjgl.glfw.GLFW;

public class HudEditor {
   private static String draggedElement;
   private static int dragOffsetX;
   private static int dragOffsetY;
   private static boolean wasDown;
   private static double pressX;
   private static double pressY;
   private static boolean dragMoved;
   private static int snapGuideX = Integer.MIN_VALUE;
   private static int snapGuideY = Integer.MIN_VALUE;
   private static boolean panelClickActive;

   public static boolean onMouseButton(double x, double y, int button, int action) {
      if (isActive() && !SkiddyClient.minecraftClient.options.hudHidden) {
         double scale = SkiddyClient.minecraftClient.getWindow().getScaleFactor();
         double scaledX = x * scale;
         double scaledY = y * scale;
         if (button == 1 && action == 1) {
            if (HudSettingsPanel.isOver(scaledX, scaledY)) {
               return HudSettingsPanel.mouseButton(scaledX, scaledY, button, action);
            }

            String hovered = elementAt(x, y);
            boolean overlayHit = HudSettingsPanel.isOpen();
            if (hovered != null) {
               HudSettingsPanel.open(hovered, scaledX, scaledY);
            } else {
               HudSettingsPanel.close();
            }

            draggedElement = null;
            clearGuides();
            return overlayHit || hovered != null;
         } else if (HudSettingsPanel.isOpen()) {
            panelClickActive = true;
            return HudSettingsPanel.mouseButton(scaledX, scaledY, button, action);
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static String elementAt(double x, double y) {
      String hovered = null;

      for (String name : HudEditorRegistry.visibleElements()) {
         int[] position = HudEditorRegistry.positions().get(name);
         int[] size = HudEditorRegistry.sizes().get(name);
         if (position != null && size != null && x >= position[0] && x < position[0] + size[0] && y >= position[1] && y < position[1] + size[1]) {
            hovered = name;
         }
      }

      return hovered;
   }

   public static boolean isActive() {
      return SkiddyClient.minecraftClient.currentScreen instanceof ChatScreen
         && SkiddyClient.minecraftClient.isWindowFocused()
         && !SkiddyClient.minecraftClient.mouse.isCursorLocked();
   }

   public static void render(DrawContext context) {
      if (!isActive()) {
         draggedElement = null;
         wasDown = false;
         panelClickActive = false;
         clearGuides();
         HudSettingsPanel.close();
      } else {
         int screenWidth = SkiddyClient.minecraftClient.getWindow().getScaledWidth();
         int screenHeight = SkiddyClient.minecraftClient.getWindow().getScaledHeight();
         double mouseX = SkiddyClient.minecraftClient.mouse.getScaledX(SkiddyClient.minecraftClient.getWindow());
         double mouseY = SkiddyClient.minecraftClient.mouse.getScaledY(SkiddyClient.minecraftClient.getWindow());
         boolean down = GLFW.glfwGetMouseButton(SkiddyClient.minecraftClient.getWindow().getHandle(), 0) == 1;
         double scale = SkiddyClient.minecraftClient.getWindow().getScaleFactor();
         HudSettingsPanel.mouseMoved(mouseX * scale, mouseY * scale, down);
         if (HudSettingsPanel.isOpen()) {
            draggedElement = null;
            clearGuides();
            wasDown = down;
         } else if (panelClickActive) {
            clearGuides();
            if (!down) {
               panelClickActive = false;
            }

            wasDown = down;
         } else {
            updateDrag(mouseX, mouseY, down, screenWidth, screenHeight);
            drawGuides(context, mouseX, mouseY, screenWidth, screenHeight);
         }
      }
   }

   private static void drawGuides(DrawContext context, double mouseX, double mouseY, int screenWidth, int screenHeight) {
      Color accent = Theme.accent();
      int rgb = accent.r << 16 | accent.g << 8 | accent.b;
      String hovered = draggedElement == null ? elementAt(mouseX, mouseY) : null;
      if (hovered != null) {
         int[] position = HudEditorRegistry.positions().get(hovered);
         int[] size = HudEditorRegistry.sizes().get(hovered);
         if (position != null && size != null) {
            context.fill(position[0], position[1], position[0] + size[0], position[1] + size[1], 335544320 | rgb);
         }
      }

      if (snapGuideX != Integer.MIN_VALUE) {
         context.fill(snapGuideX, 0, snapGuideX + 1, screenHeight, -1778384896 | rgb);
      }

      if (snapGuideY != Integer.MIN_VALUE) {
         context.fill(0, snapGuideY, screenWidth, snapGuideY + 1, -1778384896 | rgb);
      }
   }

   private static void clearGuides() {
      snapGuideX = Integer.MIN_VALUE;
      snapGuideY = Integer.MIN_VALUE;
   }

   private static void updateDrag(double mouseX, double mouseY, boolean down, int screenWidth, int screenHeight) {
      clearGuides();
      Map<String, int[]> positions = HudEditorRegistry.positions();
      Map<String, int[]> sizes = HudEditorRegistry.sizes();
      if (down && !wasDown && draggedElement == null && !HudEditorRegistry.isOverElement(mouseX, mouseY)) {
         String hovered = elementAt(mouseX, mouseY);
         if (hovered != null) {
            draggedElement = hovered;
            pressX = mouseX;
            pressY = mouseY;
            dragMoved = false;
            int[] position = positions.get(hovered);
            dragOffsetX = (int)mouseX - position[0];
            dragOffsetY = (int)mouseY - position[1];
         }
      }

      if (draggedElement != null && !HudEditorRegistry.isVisible(draggedElement)) {
         draggedElement = null;
      }

      if (!down) {
         draggedElement = null;
      }

      if (draggedElement != null && down && Math.hypot(mouseX - pressX, mouseY - pressY) >= 2.0) {
         dragMoved = true;
      }

      if (draggedElement != null && down && dragMoved) {
         int[] draggedSize = sizes.get(draggedElement);
         int width = draggedSize != null ? draggedSize[0] : 50;
         int height = draggedSize != null ? draggedSize[1] : 30;
         int newX = Math.max(0, Math.min(screenWidth - width, (int)mouseX - dragOffsetX));
         int newY = Math.max(0, Math.min(screenHeight - height, (int)mouseY - dragOffsetY));
         int unsnappedX = newX;
         int unsnappedY = newY;
         int centerX = screenWidth / 2;
         int centerY = screenHeight / 2;
         if (Math.abs(newX + width / 2 - centerX) <= 5) {
            newX = centerX - width / 2;
            snapGuideX = centerX;
         } else if (newX <= 5) {
            newX = 0;
            snapGuideX = 0;
         } else if (Math.abs(newX + width - screenWidth) <= 5) {
            newX = screenWidth - width;
            snapGuideX = screenWidth;
         }

         if (Math.abs(newY + height / 2 - centerY) <= 5) {
            newY = centerY - height / 2;
            snapGuideY = centerY;
         } else if (newY <= 5) {
            newY = 0;
            snapGuideY = 0;
         } else if (Math.abs(newY + height - screenHeight) <= 5) {
            newY = screenHeight - height;
            snapGuideY = screenHeight;
         }

         for (String name : HudEditorRegistry.visibleElements()) {
            if (!name.equals(draggedElement)) {
               int[] position = positions.get(name);
               int[] size = sizes.get(name);
               if (position != null && size != null) {
                  if (snapGuideX == Integer.MIN_VALUE) {
                     if (Math.abs(newX - position[0]) <= 5) {
                        newX = position[0];
                        snapGuideX = position[0];
                     } else if (Math.abs(newX + width - (position[0] + size[0])) <= 5) {
                        newX = position[0] + size[0] - width;
                        snapGuideX = position[0] + size[0];
                     }
                  }

                  if (snapGuideY == Integer.MIN_VALUE) {
                     if (Math.abs(newY - position[1]) <= 5) {
                        newY = position[1];
                        snapGuideY = position[1];
                     } else if (Math.abs(newY + height - (position[1] + size[1])) <= 5) {
                        newY = position[1] + size[1] - height;
                        snapGuideY = position[1] + size[1];
                     }
                  }

                  if (snapGuideX != Integer.MIN_VALUE && snapGuideY != Integer.MIN_VALUE) {
                     break;
                  }
               }
            }
         }

         if (newX < 0 || newX > Math.max(0, screenWidth - width)) {
            newX = unsnappedX;
            snapGuideX = Integer.MIN_VALUE;
         }

         if (newY < 0 || newY > Math.max(0, screenHeight - height)) {
            newY = unsnappedY;
            snapGuideY = Integer.MIN_VALUE;
         }

         HudEditorRegistry.move(draggedElement, newX, newY);
      }

      wasDown = down;
   }
}
