package dev.skiddy.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.skiddy.SkiddyClient;
import dev.skiddy.gui.GuiScale;
import dev.skiddy.mixin.ProjectionMatrix2Accessor;
import dev.skiddy.render.color.Color;
import dev.skiddy.util.world.DirectionMask;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.ProjectionMatrix2;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public class Renderer3D {
   public static final Matrix4f projectionMatrix = new Matrix4f();
   private static ProjectionMatrix2 projection;
   private static final Matrix4f framebufferProjection = new Matrix4f();
   private static final Matrix4f scaledProjection = new Matrix4f();
   private static float framebufferWidth = -1.0F;
   private static float framebufferHeight = -1.0F;
   private static float scaledWidth = -1.0F;
   private static float scaledHeight = -1.0F;
   private static final FrustumIntersection frustum = new FrustumIntersection();
   private static final Matrix4f viewProjection = new Matrix4f();
   private static boolean rendering3D;
   private static final Matrix4f worldView = new Matrix4f();
   private static final Matrix4f worldProjection = new Matrix4f();
   private static final Vector4f projectionVector = new Vector4f();
   public static Vec3d cameraOrigin;
   public static boolean worldProjectionActive = true;
   public final MeshBuilder lines;
   public final MeshBuilder triangles;
   private final RenderPipeline linesPipeline;
   private final RenderPipeline trianglesPipeline;
   private static final String PROJECTION_NAME = "skiddy-projection-matrix";

   private static ProjectionMatrix2 projection() {
      if (projection == null) {
         projection = new ProjectionMatrix2("skiddy-projection-matrix", -10.0F, 100.0F, true);
      }

      return projection;
   }

   public Renderer3D(RenderPipeline linesPipeline, RenderPipeline trianglesPipeline) {
      this.lines = new MeshBuilder(linesPipeline);
      this.triangles = new MeshBuilder(trianglesPipeline);
      this.linesPipeline = linesPipeline;
      this.trianglesPipeline = trianglesPipeline;
   }

   public static void useFramebufferProjection() {
      float width = (float)(SkiddyClient.minecraftClient.getWindow().getFramebufferWidth() / GuiScale.pixelScale());
      float height = (float)(SkiddyClient.minecraftClient.getWindow().getFramebufferHeight() / GuiScale.pixelScale());
      if (Renderer2D.COLORED != null) {
         Renderer2D.COLORED.flush();
      }

      RenderSystem.setProjectionMatrix(projection().set(width, height), ProjectionType.PERSPECTIVE);
      if (width != framebufferWidth || height != framebufferHeight) {
         framebufferProjection.set(((ProjectionMatrix2Accessor)projection()).skiddy$callGetMatrix(width, height));
         framebufferWidth = width;
         framebufferHeight = height;
      }

      projectionMatrix.set(framebufferProjection);
      worldProjectionActive = false;
   }

   public static void useScaledProjection() {
      float width = SkiddyClient.minecraftClient.getWindow().getFramebufferWidth() / SkiddyClient.minecraftClient.getWindow().getScaleFactor();
      float height = SkiddyClient.minecraftClient.getWindow().getFramebufferHeight() / SkiddyClient.minecraftClient.getWindow().getScaleFactor();
      if (Renderer2D.COLORED != null) {
         Renderer2D.COLORED.flush();
      }

      RenderSystem.setProjectionMatrix(projection().set(width, height), ProjectionType.PERSPECTIVE);
      if (width != scaledWidth || height != scaledHeight) {
         scaledProjection.set(((ProjectionMatrix2Accessor)projection()).skiddy$callGetMatrix(width, height));
         scaledWidth = width;
         scaledHeight = height;
      }

      projectionMatrix.set(scaledProjection);
      worldProjectionActive = true;
   }

   public static Vector3f project(double x, double y, double z) {
      Vector3f result = new Vector3f();
      return project(x, y, z, result) ? result : null;
   }

   public static boolean project(double x, double y, double z, Vector3f vector3f) {
      Vec3d camera = SkiddyClient.minecraftClient.gameRenderer.getCamera().getCameraPos();
      projectionVector.set((float)(x - camera.x), (float)(y - camera.y), (float)(z - camera.z), 1.0F);
      projectionVector.mul(viewProjection);
      if (projectionVector.w <= 0.0F) {
         return false;
      }

      float scale = 1.0F / projectionVector.w;
      float ndcX = projectionVector.x * scale;
      float ndcY = projectionVector.y * scale;
      float guiScale = SkiddyClient.minecraftClient.getWindow().getScaleFactor();
      float screenX = (ndcX * 0.5F + 0.5F) * SkiddyClient.minecraftClient.getWindow().getFramebufferWidth() / guiScale;
      float screenY = (1.0F - (ndcY * 0.5F + 0.5F)) * SkiddyClient.minecraftClient.getWindow().getFramebufferHeight() / guiScale;
      vector3f.set(screenX, screenY, projectionVector.z * scale);
      return true;
   }

   public static void updateMatrices(Matrix4f projection, Matrix4f view) {
      projectionMatrix.set(projection);
      worldProjection.set(projection);
      worldView.set(view);
      frustum.set(projection.mul(view, viewProjection));
      rendering3D = true;
      worldProjectionActive = true;
      Matrix4f inverseProjection = new Matrix4f(projection).invert();
      Matrix4f inverseView = new Matrix4f(view).invert();
      Vector4f origin = new Vector4f(0.0F, 0.0F, 0.0F, 1.0F).mul(inverseProjection).mul(inverseView);
      float w = origin.w;
      origin.div(w);
      Vec3d camera = SkiddyClient.minecraftClient.gameRenderer.getCamera().getCameraPos();
      cameraOrigin = new Vec3d(camera.x + origin.x, camera.y + origin.y, camera.z + origin.z);
   }

   public void begin() {
      this.lines.begin();
      this.triangles.begin();
   }

   public void render(MatrixStack matrices) {
      MeshRenderer.begin().attachments(MinecraftClient.getInstance().getFramebuffer()).pipeline(this.linesPipeline).mesh(this.lines, matrices).end();
      MeshRenderer.begin().attachments(MinecraftClient.getInstance().getFramebuffer()).pipeline(this.trianglesPipeline).mesh(this.triangles, matrices).end();
   }

   public void gradientLine(double x1, double y1, double z1, double x2, double y2, double z2, Color startColor, Color endColor) {
      this.lines.reserveLine();
      int start = this.lines.vec3(x1, y1, z1).color(startColor).next();
      int end = this.lines.vec3(x2, y2, z2).color(endColor).next();
      this.lines.line(start, end);
   }

   public void line(double x1, double y1, double z1, double x2, double y2, double z2, Color color) {
      this.gradientLine(x1, y1, z1, x2, y2, z2, color, color);
   }

   public void boxOutline(double x1, double y1, double z1, double x2, double y2, double z2, Color color, int mask) {
      if (color.a > 0 && isVisible(x1, y1, z1, x2, y2, z2)) {
         this.boxOutlineVertices(x1, y1, z1, x2, y2, z2, color, mask);
      }
   }

   private void boxOutlineVertices(double x1, double y1, double z1, double x2, double y2, double z2, Color color, int mask) {
      this.lines.reserve(8, 24);
      int v000 = this.lines.vec3(x1, y1, z1).color(color).next();
      int v001 = this.lines.vec3(x1, y1, z2).color(color).next();
      int v100 = this.lines.vec3(x2, y1, z1).color(color).next();
      int v101 = this.lines.vec3(x2, y1, z2).color(color).next();
      int v010 = this.lines.vec3(x1, y2, z1).color(color).next();
      int v011 = this.lines.vec3(x1, y2, z2).color(color).next();
      int v110 = this.lines.vec3(x2, y2, z1).color(color).next();
      int v111 = this.lines.vec3(x2, y2, z2).color(color).next();
      if (mask == 0) {
         this.lines.line(v000, v010);
         this.lines.line(v001, v011);
         this.lines.line(v100, v110);
         this.lines.line(v101, v111);
         this.lines.line(v000, v001);
         this.lines.line(v100, v101);
         this.lines.line(v000, v100);
         this.lines.line(v001, v101);
         this.lines.line(v010, v011);
         this.lines.line(v110, v111);
         this.lines.line(v010, v110);
         this.lines.line(v011, v111);
      } else {
         if (DirectionMask.isMissingAny(mask, 32) && DirectionMask.isMissingAny(mask, 8)) {
            this.lines.line(v000, v010);
         }

         if (DirectionMask.isMissingAny(mask, 32) && DirectionMask.isMissingAny(mask, 16)) {
            this.lines.line(v001, v011);
         }

         if (DirectionMask.isMissingAny(mask, 64) && DirectionMask.isMissingAny(mask, 8)) {
            this.lines.line(v100, v110);
         }

         if (DirectionMask.isMissingAny(mask, 64) && DirectionMask.isMissingAny(mask, 16)) {
            this.lines.line(v101, v111);
         }

         if (DirectionMask.isMissingAny(mask, 32) && DirectionMask.isMissingAny(mask, 4)) {
            this.lines.line(v000, v001);
         }

         if (DirectionMask.isMissingAny(mask, 64) && DirectionMask.isMissingAny(mask, 4)) {
            this.lines.line(v100, v101);
         }

         if (DirectionMask.isMissingAny(mask, 8) && DirectionMask.isMissingAny(mask, 4)) {
            this.lines.line(v000, v100);
         }

         if (DirectionMask.isMissingAny(mask, 16) && DirectionMask.isMissingAny(mask, 4)) {
            this.lines.line(v001, v101);
         }

         if (DirectionMask.isMissingAny(mask, 32) && DirectionMask.isMissingAny(mask, 2)) {
            this.lines.line(v010, v011);
         }

         if (DirectionMask.isMissingAny(mask, 64) && DirectionMask.isMissingAny(mask, 2)) {
            this.lines.line(v110, v111);
         }

         if (DirectionMask.isMissingAny(mask, 8) && DirectionMask.isMissingAny(mask, 2)) {
            this.lines.line(v010, v110);
         }

         if (DirectionMask.isMissingAny(mask, 16) && DirectionMask.isMissingAny(mask, 2)) {
            this.lines.line(v011, v111);
         }
      }
   }

   public void blockOutline(int x, int y, int z, Color color, int mask) {
      this.boxOutline(x, y, z, x + 1, y + 1, z + 1, color, mask);
   }

   public void gradientQuad(
      double x1,
      double y1,
      double z1,
      double x2,
      double y2,
      double z2,
      double x3,
      double y3,
      double z3,
      double x4,
      double y4,
      double z4,
      Color color1,
      Color color2,
      Color color3,
      Color color4
   ) {
      this.triangles.reserveQuad();
      int first = this.triangles.vec3(x1, y1, z1).color(color4).next();
      int second = this.triangles.vec3(x2, y2, z2).color(color1).next();
      int third = this.triangles.vec3(x3, y3, z3).color(color2).next();
      int fourth = this.triangles.vec3(x4, y4, z4).color(color3).next();
      this.triangles.quad(first, second, third, fourth);
   }

   public void quad(
      double x1, double y1, double z1, double x2, double y2, double z2, double x3, double y3, double z3, double x4, double y4, double z4, Color color
   ) {
      this.gradientQuad(x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, color, color, color, color);
   }

   public void verticalQuad(double x1, double y1, double z1, double x2, double y2, double z2, Color color) {
      this.quad(x1, y1, z1, x1, y2, z1, x2, y2, z2, x2, y1, z2, color);
   }

   public void horizontalQuad(double x1, double y1, double z1, double x2, double z2, Color color) {
      this.quad(x1, y1, z1, x1, y1, z2, x2, y1, z2, x2, y1, z1, color);
   }

   public void verticalGradientQuad(double x1, double y1, double z1, double x2, double y2, double z2, Color bottomColor, Color topColor) {
      this.gradientQuad(x1, y1, z1, x1, y2, z1, x2, y2, z2, x2, y1, z2, bottomColor, bottomColor, topColor, topColor);
   }

   public void quad(
      double x1,
      double y1,
      double z1,
      double x2,
      double y2,
      double z2,
      double x3,
      double y3,
      double z3,
      double x4,
      double y4,
      double z4,
      Color fillColor,
      Color lineColor,
      BoxRenderMode mode
   ) {
      if (mode.hasLines()) {
         this.lines.reserve(4, 8);
         int first = this.lines.vec3(x1, y1, z1).color(lineColor).next();
         int second = this.lines.vec3(x2, y2, z2).color(lineColor).next();
         int third = this.lines.vec3(x3, y3, z3).color(lineColor).next();
         int fourth = this.lines.vec3(x4, y4, z4).color(lineColor).next();
         this.lines.line(first, second);
         this.lines.line(second, third);
         this.lines.line(third, fourth);
         this.lines.line(fourth, first);
      }

      if (mode.hasSides()) {
         this.quad(x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, fillColor);
      }
   }

   public void verticalQuad(double x1, double y1, double z1, double x2, double y2, double z2, Color fillColor, Color lineColor, BoxRenderMode mode) {
      this.quad(x1, y1, z1, x1, y2, z1, x2, y2, z2, x2, y1, z2, fillColor, lineColor, mode);
   }

   public void horizontalQuad(double x1, double y1, double z1, double x2, double z2, Color fillColor, Color lineColor, BoxRenderMode mode) {
      this.quad(x1, y1, z1, x1, y1, z2, x2, y1, z2, x2, y1, z1, fillColor, lineColor, mode);
   }

   public void filledBox(double x1, double y1, double z1, double x2, double y2, double z2, Color color, int mask) {
      if (color.a > 0 && isVisible(x1, y1, z1, x2, y2, z2)) {
         this.filledBoxVertices(x1, y1, z1, x2, y2, z2, color, mask);
      }
   }

   private void filledBoxVertices(double x1, double y1, double z1, double x2, double y2, double z2, Color color, int mask) {
      this.triangles.reserve(8, 36);
      int v000 = this.triangles.vec3(x1, y1, z1).color(color).next();
      int v001 = this.triangles.vec3(x1, y1, z2).color(color).next();
      int v100 = this.triangles.vec3(x2, y1, z1).color(color).next();
      int v101 = this.triangles.vec3(x2, y1, z2).color(color).next();
      int v010 = this.triangles.vec3(x1, y2, z1).color(color).next();
      int v011 = this.triangles.vec3(x1, y2, z2).color(color).next();
      int v110 = this.triangles.vec3(x2, y2, z1).color(color).next();
      int v111 = this.triangles.vec3(x2, y2, z2).color(color).next();
      if (mask == 0) {
         this.triangles.quad(v000, v001, v011, v010);
         this.triangles.quad(v100, v110, v111, v101);
         this.triangles.quad(v000, v010, v110, v100);
         this.triangles.quad(v001, v101, v111, v011);
         this.triangles.quad(v000, v100, v101, v001);
         this.triangles.quad(v010, v011, v111, v110);
      } else {
         if (DirectionMask.isMissingAny(mask, 32)) {
            this.triangles.quad(v000, v001, v011, v010);
         }

         if (DirectionMask.isMissingAny(mask, 64)) {
            this.triangles.quad(v100, v110, v111, v101);
         }

         if (DirectionMask.isMissingAny(mask, 8)) {
            this.triangles.quad(v000, v010, v110, v100);
         }

         if (DirectionMask.isMissingAny(mask, 16)) {
            this.triangles.quad(v001, v101, v111, v011);
         }

         if (DirectionMask.isMissingAny(mask, 4)) {
            this.triangles.quad(v000, v100, v101, v001);
         }

         if (DirectionMask.isMissingAny(mask, 2)) {
            this.triangles.quad(v010, v011, v111, v110);
         }
      }
   }

   public void filledBlock(int x, int y, int z, Color color, int mask) {
      this.filledBox(x, y, z, x + 1, y + 1, z + 1, color, mask);
   }

   public void box(double x1, double y1, double z1, double x2, double y2, double z2, Color fillColor, Color lineColor, BoxRenderMode mode, int mask) {
      if (isVisible(x1, y1, z1, x2, y2, z2)) {
         if (mode.hasLines() && lineColor.a > 0) {
            this.boxOutlineVertices(x1, y1, z1, x2, y2, z2, lineColor, mask);
         }

         if (mode.hasSides() && fillColor.a > 0) {
            this.filledBoxVertices(x1, y1, z1, x2, y2, z2, fillColor, mask);
         }
      }
   }

   public void block(BlockPos pos, Color fillColor, Color lineColor, BoxRenderMode mode) {
      this.box(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1, fillColor, lineColor, mode, 0);
   }

   public void box(Box box, Color fillColor, Color lineColor, BoxRenderMode mode, int mask) {
      this.box(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, fillColor, lineColor, mode, mask);
   }

   public static boolean isVisible(double x1, double y1, double z1, double x2, double y2, double z2) {
      if (rendering3D && worldProjectionActive && SkiddyClient.minecraftClient.world != null && Double.isFinite(x1 + y1 + z1 + x2 + y2 + z2)) {
         Vec3d camera = SkiddyClient.minecraftClient.gameRenderer.getCamera().getCameraPos();
         return frustum.testAab(
            (float)(Math.min(x1, x2) - camera.x),
            (float)(Math.min(y1, y2) - camera.y),
            (float)(Math.min(z1, z2) - camera.z),
            (float)(Math.max(x1, x2) - camera.x),
            (float)(Math.max(y1, y2) - camera.y),
            (float)(Math.max(z1, z2) - camera.z)
         );
      } else {
         return true;
      }
   }
}
