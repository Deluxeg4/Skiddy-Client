package dev.skiddy.module.impl;

import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.BlockEspMode;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.ColorPaletteSetting;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.render.state.OutlineRenderState;
import net.minecraft.client.render.state.WorldRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public class BlockOutline extends Module {
   private static BlockOutline blockOutline;
   private EnumSetting<BlockEspMode> style;
   private ColorPaletteSetting color;
   private NumberSetting width;
   private BooleanSetting rainbow;
   private NumberSetting rainbowSpeed;
   private BooleanSetting pulse;
   private BooleanSetting fill;
   private ColorPaletteSetting fillPalette;
   private BooleanSetting fillFollowsColor;
   private BooleanSetting smooth;
   private final Color lineColor = new Color();
   private final Color fillColor = new Color();
   private final Vector3f normal = new Vector3f();
   private double x;
   private double y;
   private double z;
   private double progress;
   private VoxelShape voxelShape = VoxelShapes.empty();
   private BlockPos blockPos;
   private Direction direction = Direction.UP;
   private boolean translucent;
   private long lastFrame;

   public static BlockOutline getBlockOutline() {
      return blockOutline;
   }

   @Override
   public void init() {
      blockOutline = this;
      this.setModuleInfo(190, -1, ModuleCategory.RENDER);
      this.style = new EnumSetting<>(41, BlockEspMode.Shape, BlockEspMode.class);
      this.color = new ColorPaletteSetting(138, 255, 255, 255, 200);
      this.width = new NumberSetting(235, 1.0, 10.0, 2.5, 0.5);
      this.rainbow = new BooleanSetting(76, false);
      this.rainbowSpeed = new NumberSetting(173, 1.0, 10.0, 3.0, 1.0);
      this.pulse = new BooleanSetting(14, false);
      this.fill = new BooleanSetting(111, false);
      this.fillPalette = new ColorPaletteSetting(208, 255, 255, 255, 40);
      this.fillFollowsColor = new BooleanSetting(49, true);
      this.smooth = new BooleanSetting(146, true);
      Setting[] settings = new Setting[]{
         this.style, this.color, this.width, this.rainbow, this.rainbowSpeed, this.pulse, this.fill, this.fillPalette, this.fillFollowsColor, this.smooth
      };
      this.addSettings(settings);
      this.rainbowSpeed.setVisibility(this.rainbow::isValue);
      this.fillPalette.setVisibility(this.fill::isValue);
      this.fillFollowsColor.setVisibility(this.fill::isValue);
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.blockPos = null;
      this.progress = 0.0;
      this.voxelShape = VoxelShapes.empty();
   }

   public void render(Immediate immediate, MatrixStack matrices, boolean translucent, OutlineRenderState outlineState, Vec3d cameraPos) {
      if (!translucent) {
         this.update(outlineState);
      }

      if (!(this.progress <= 0.0) && !this.voxelShape.isEmpty() && this.translucent == translucent) {
         float alpha = (float)this.progress;
         if (this.pulse.isValue()) {
            alpha *= (float)(0.65 + 0.35 * Math.sin(System.currentTimeMillis() / 350.0));
         }

         this.updateOutlineColor(alpha);
         double offsetX = this.x - cameraPos.x;
         double offsetY = this.y - cameraPos.y;
         double offsetZ = this.z - cameraPos.z;
         BlockEspMode mode = this.style.getValue();
         VoxelShape shape = mode == BlockEspMode.Block ? VoxelShapes.fullCube() : this.voxelShape;
         Box box = shape.getBoundingBox();
         if (this.fill.isValue() && this.fillColor.a > 0) {
            VertexConsumer fillConsumer = immediate.getBuffer(RenderLayers.debugFilledBox());
            Entry entry = matrices.peek();
            int fillColor = this.fillColor.pack();
            if (mode == BlockEspMode.Face) {
               fillFace(fillConsumer, entry, box, this.direction, offsetX, offsetY, offsetZ, fillColor);
            } else {
               shape.forEachBox(
                  (minX, minY, minZ, maxX, maxY, maxZ) -> fillBox(fillConsumer, entry, offsetX, offsetY, offsetZ, fillColor, minX, minY, minZ, maxX, maxY, maxZ)
               );
            }
         }

         if (this.lineColor.a > 0) {
            VertexConsumer lineConsumer = immediate.getBuffer(RenderLayers.lines());
            float lineWidth = this.width.getFloat() * Math.max(1.0F, this.client.getWindow().getFramebufferWidth() / 1920.0F);
            if (mode == BlockEspMode.Face) {
               int lineColor = this.lineColor.pack();
               Entry entry = matrices.peek();
               this.outlineFace(lineConsumer, entry, box, this.direction, offsetX, offsetY, offsetZ, lineColor, lineWidth);
            } else {
               int lineColor = this.lineColor.pack();
               VertexRendering.drawOutline(matrices, lineConsumer, shape, offsetX, offsetY, offsetZ, lineColor, lineWidth);
            }
         }

         immediate.drawCurrentLayer();
      }
   }

   private void update(OutlineRenderState outlineState) {
      long now = System.nanoTime();
      double deltaSeconds = this.lastFrame == 0L ? 0.016666666666666666 : Math.min(0.1, (now - this.lastFrame) / 1.0E9);
      this.lastFrame = now;
      BlockPos pos = outlineState != null ? outlineState.pos() : null;
      if (pos != null) {
         if (this.blockPos == null || pos.getSquaredDistance(this.x, this.y, this.z) > 6.25) {
            this.x = pos.getX();
            this.y = pos.getY();
            this.z = pos.getZ();
         }

         this.blockPos = pos;
         this.voxelShape = outlineState.shape();
         this.translucent = outlineState.isTranslucent();
         if (this.client.crosshairTarget instanceof BlockHitResult blockHitResult) {
            this.direction = blockHitResult.getSide();
         }
      } else {
         this.blockPos = null;
      }

      if (!this.smooth.isValue()) {
         if (pos != null) {
            this.x = pos.getX();
            this.y = pos.getY();
            this.z = pos.getZ();
         }

         this.progress = pos != null ? 1.0 : 0.0;
      } else {
         if (pos != null) {
            double factor = -Math.expm1(-deltaSeconds * 22.0);
            this.x = this.x + (pos.getX() - this.x) * factor;
            this.y = this.y + (pos.getY() - this.y) * factor;
            this.z = this.z + (pos.getZ() - this.z) * factor;
         }

         double targetFade = pos != null ? 1.0 : 0.0;
         this.progress = this.progress + (targetFade - this.progress) * -Math.expm1(-deltaSeconds * 16.0);
         if (Math.abs(this.progress - targetFade) < 0.01) {
            this.progress = targetFade;
         }
      }
   }

   private void updateOutlineColor(float fade) {
      Color outlineBase = this.color.getColor();
      if (this.rainbow.isValue()) {
         float hue = (float)(System.currentTimeMillis() % 20000L) * this.rainbowSpeed.getFloat() / 20000.0F % 1.0F;
         int rgb = Color.hsbToRgb(hue, 0.75F, 1.0F);
         this.lineColor.set(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, outlineBase.a);
      } else {
         this.lineColor.set(outlineBase);
      }

      this.lineColor.setA((int)(this.lineColor.a * fade));
      Color fillBase = this.fillPalette.getColor();
      if (this.fillFollowsColor.isValue()) {
         this.fillColor.set(this.lineColor.r, this.lineColor.g, this.lineColor.b, fillBase.a);
      } else {
         this.fillColor.set(fillBase);
      }

      this.fillColor.setA((int)(this.fillColor.a * fade));
   }

   private static void fillFace(VertexConsumer consumer, Entry entry, Box box, Direction direction, double offsetX, double offsetY, double offsetZ, int color) {
      float minX = (float)(box.minX + offsetX);
      float minY = (float)(box.minY + offsetY);
      float minZ = (float)(box.minZ + offsetZ);
      float maxX = (float)(box.maxX + offsetX);
      float maxY = (float)(box.maxY + offsetY);
      float maxZ = (float)(box.maxZ + offsetZ);
      switch (direction) {
         case EAST:
            quad(consumer, entry, color, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, maxX, minY, maxZ);
            break;
         case WEST:
            quad(consumer, entry, color, minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ);
            break;
         case NORTH:
            quad(consumer, entry, color, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ, maxX, minY, minZ);
            break;
         case SOUTH:
            quad(consumer, entry, color, minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ);
            break;
         case UP:
            quad(consumer, entry, color, minX, maxY, minZ, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ);
            break;
         case DOWN:
            quad(consumer, entry, color, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ);
      }
   }

   private static void quad(
      VertexConsumer consumer,
      Entry entry,
      int color,
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      float x3,
      float y3,
      float z3,
      float x4,
      float y4,
      float z4
   ) {
      consumer.vertex(entry, x1, y1, z1).color(color);
      consumer.vertex(entry, x2, y2, z2).color(color);
      consumer.vertex(entry, x3, y3, z3).color(color);
      consumer.vertex(entry, x4, y4, z4).color(color);
   }

   private void outlineFace(
      VertexConsumer consumer, Entry entry, Box box, Direction direction, double offsetX, double offsetY, double offsetZ, int color, float lineWidth
   ) {
      float minX = (float)(box.minX + offsetX);
      float minY = (float)(box.minY + offsetY);
      float minZ = (float)(box.minZ + offsetZ);
      float maxX = (float)(box.maxX + offsetX);
      float maxY = (float)(box.maxY + offsetY);
      float maxZ = (float)(box.maxZ + offsetZ);

      float[] corners = switch (direction) {
         case EAST -> new float[]{maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, maxX, minY, maxZ};
         case WEST -> new float[]{minX, minY, minZ, minX, maxY, minZ, minX, maxY, maxZ, minX, minY, maxZ};
         case NORTH -> new float[]{minX, minY, minZ, maxX, minY, minZ, maxX, maxY, minZ, minX, maxY, minZ};
         case SOUTH -> new float[]{minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ};
         case UP -> new float[]{minX, maxY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, minX, maxY, maxZ};
         case DOWN -> new float[]{minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ};
      };

      for (int i = 0; i < 4; i++) {
         int from = i * 3;
         int to = (i + 1) % 4 * 3;
         this.line(consumer, entry, corners[from], corners[from + 1], corners[from + 2], corners[to], corners[to + 1], corners[to + 2], color, lineWidth);
      }
   }

   private void line(VertexConsumer consumer, Entry entry, float x1, float y1, float z1, float x2, float y2, float z2, int color, float lineWidth) {
      this.normal.set(x2 - x1, y2 - y1, z2 - z1).normalize();
      consumer.vertex(entry, x1, y1, z1).color(color).normal(entry, this.normal).lineWidth(lineWidth);
      consumer.vertex(entry, x2, y2, z2).color(color).normal(entry, this.normal).lineWidth(lineWidth);
   }

   public static void onDrawBlockOutline(Immediate immediate, MatrixStack matrices, boolean translucent, WorldRenderState worldRenderState, CallbackInfo ci) {
      BlockOutline module = getBlockOutline();
      if (module != null && module.isEnabled()) {
         module.render(immediate, matrices, translucent, worldRenderState.outlineRenderState, worldRenderState.cameraRenderState.pos);
         ci.cancel();
      }
   }

   private static void fillBox(
      VertexConsumer consumer,
      Entry entry,
      double offsetX,
      double offsetY,
      double offsetZ,
      int color,
      double minX,
      double minY,
      double minZ,
      double maxX,
      double maxY,
      double maxZ
   ) {
      Box box = new Box(minX, minY, minZ, maxX, maxY, maxZ);
      Direction[] directions = Direction.values();
      int count = directions.length;

      for (int i = 0; i < count; i++) {
         fillFace(consumer, entry, box, directions[i], offsetX, offsetY, offsetZ, color);
      }
   }
}
