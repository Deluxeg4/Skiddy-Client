package dev.skiddy.hud.element;

import dev.skiddy.SkiddyClient;
import dev.skiddy.gui.CustomGuiRenderer;
import dev.skiddy.render.color.Color;
import dev.skiddy.render.text.TextRenderer;
import dev.skiddy.render.text.VanillaTextRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;

public class ItemCountLabels {
   private static final String[] NUMBER_LABELS = new String[100];
   private static final String[] labels = new String[128];
   private static final double[] transforms = new double[896];
   private static final Color WHITE = new Color(255, 255, 255);
   private static int labelCount;

   private ItemCountLabels() {
   }

   public static String queueCount(ItemStack stack, double x, double y, double scale) {
      return queueCount(stack, x, y, scale, 0.0, 0.0, 0.0, 0.0);
   }

   public static String queueCount(ItemStack itemStack, double value1, double value2, double value3, double value4, double value6, double value7, double value8) {
      int count = itemStack.getCount();
      if (count != 1 && labelCount != 128 && isActive()) {
         int index = labelCount++;
         int offset = index * 7;
         labels[index] = count < NUMBER_LABELS.length ? NUMBER_LABELS[count] : Integer.toString(count);
         transforms[offset] = value1;
         transforms[offset + 1] = value2;
         transforms[offset + 2] = value3;
         transforms[offset + 3] = value4;
         transforms[offset + 4] = value6;
         transforms[offset + 5] = value7;
         transforms[offset + 6] = value8;
         return "";
      } else {
         return null;
      }
   }

   private static boolean isActive() {
      if (TextRenderer.get() instanceof VanillaTextRenderer) {
         return false;
      }

      MinecraftClient client = SkiddyClient.minecraftClient;
      return client.currentScreen == null ? true : SkiddyClient.minecraftClient.currentScreen instanceof CustomGuiRenderer;
   }

   public static boolean hasPending() {
      return false;
   }

   public static void reset() {
      labelCount = 0;
   }

   static {
      for (int i = 0; i < NUMBER_LABELS.length; i++) {
         NUMBER_LABELS[i] = Integer.toString(i);
      }
   }
}
