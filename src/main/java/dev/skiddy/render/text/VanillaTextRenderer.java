package dev.skiddy.render.text;

import dev.skiddy.SkiddyClient;
import dev.skiddy.gui.GuiScale;
import dev.skiddy.render.color.Color;
import net.minecraft.client.font.TextRenderer.TextLayerType;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.client.util.math.MatrixStack;

public class VanillaTextRenderer implements TextRenderer {
   public static final VanillaTextRenderer INSTANCE = new VanillaTextRenderer();
   private final BufferAllocator allocator = new BufferAllocator(2048);
   private final Immediate consumers = VertexConsumerProvider.immediate(this.allocator);
   private final MatrixStack matrices = new MatrixStack();
   public double scale = 2.0;
   public boolean perGlyphMatrix;
   private boolean building;
   private double alpha = 1.0;

   private VanillaTextRenderer() {
   }

   @Override
   public void setAlpha(double alpha) {
      this.alpha = alpha;
   }

   @Override
   public double getWidth(String text, int length, boolean shadow) {
      if (text.isEmpty()) {
         return 0.0;
      }

      if (length != text.length()) {
         text = text.substring(0, length);
      }

      return (SkiddyClient.minecraftClient.textRenderer.getWidth(text) + (shadow ? 1 : 0)) * this.scale;
   }

   @Override
   public double getHeight(boolean shadow) {
      return (9 + (shadow ? 1 : 0)) * this.scale;
   }

   @Override
   public void begin(double scale) {
      if (this.building) {
         throw new RuntimeException("VanillaTextRenderer.begin() called twice");
      }

      this.scale = scale * 2.0;
      this.building = true;
   }

   @Override
   public double getWidth(String text, boolean shadow, double scale) {
      return (SkiddyClient.minecraftClient.textRenderer.getWidth(text) + (shadow ? 1 : 0)) * 2 * scale;
   }

   @Override
   public double getHeight(boolean shadow, double scale) {
      return (9 + (shadow ? 1 : 0)) * 2 * scale;
   }

   @Override
   public double centerOffset(String text, double scale) {
      int top = 2;
      int bottom = 7;

      for (int index = 0; index < text.length(); index++) {
         char ch = text.charAt(index);
         if (ch != ' ') {
            if ("gjpqy,;_".indexOf(ch) >= 0) {
               bottom = 8;
            }

            if ("acegmnopqrsuvwxyz".indexOf(ch) < 0) {
               top = 0;
            }
         }
      }

      return (top + bottom) * scale;
   }

   @Override
   public double draw(String text, double x, double y, Color color, boolean shadow) {
      return this.draw(text, x, y, color, shadow, this.scale / 2.0);
   }

   @Override
   public double draw(String text, double x, double y, Color color, boolean shadow, double scale) {
      if (!(scale <= 0.0) && color.a > 0) {
         boolean openedHere = !this.building;
         if (openedHere) {
            this.begin();
         }

         double matrixScale = 2.0 * scale;
         this.matrices.push();

         double result;
         try {
            this.matrices.scale((float)matrixScale, (float)matrixScale, 1.0F);
            int argb = color.pack() & 16777215 | (int)(color.a * this.alpha) << 24;
            double roundFactor = GuiScale.pixelScale();
            SkiddyClient.minecraftClient
               .textRenderer
               .draw(
                  text,
                  (float)(Math.round(x * roundFactor) / roundFactor / matrixScale),
                  (float)(Math.round(y * roundFactor) / roundFactor / matrixScale),
                  argb,
                  shadow,
                  this.matrices.peek().getPositionMatrix(),
                  this.consumers,
                  TextLayerType.NORMAL,
                  0,
                  15728880
               );
            result = x + this.getWidth(text, shadow, scale);
         } catch (Throwable exception) {
            this.matrices.pop();
            if (openedHere) {
               this.end();
            }

            throw exception;
         }

         this.matrices.pop();
         if (openedHere) {
            this.end();
         }

         return result;
      } else {
         return x;
      }
   }

   @Override
   public boolean isBuilding() {
      return this.building;
   }

   @Override
   public void end() {
      if (!this.building) {
         throw new IllegalStateException("Text batch is not open");
      }

      try {
         this.consumers.draw();
      } finally {
         this.scale = 2.0;
         this.building = false;
      }
   }
}
