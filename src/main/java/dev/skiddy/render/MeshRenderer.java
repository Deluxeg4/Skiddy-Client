package dev.skiddy.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexFormat.IndexType;
import dev.skiddy.SkiddyClient;
import dev.skiddy.render.color.Color;
import java.util.HashMap;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.GpuSampler;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Pair;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class MeshRenderer {
   private static final MeshRenderer INSTANCE = new MeshRenderer();
   private static boolean taken;
   private final HashMap<String, GpuBufferSlice> uniforms = new HashMap<>();
   private final HashMap<String, Pair<GpuTextureView, GpuSampler>> samplers = new HashMap<>();
   private GpuTextureView colorAttachment;
   private GpuTextureView depthAttachment;
   private Color clearColor;
   private RenderPipeline pipeline;
   private MeshBuilder mesh;
   private GpuBuffer vertexBuffer;
   private GpuBuffer indexBuffer;
   private Matrix4f matrix;
   private static final long INDEX_SIZE = 4L;

   private MeshRenderer() {
   }

   public static MeshRenderer begin() {
      if (taken) {
         throw new IllegalStateException("Previous instance of MeshRenderer was not ended");
      }

      taken = true;
      return INSTANCE;
   }

   private static void applyCameraPosition() {
      Vec3d cameraPos = SkiddyClient.minecraftClient.gameRenderer.getCamera().getCameraPos();
      RenderSystem.getModelViewStack().translate(0.0F, (float)(-cameraPos.y), 0.0F);
   }

   public MeshRenderer attachments(GpuTextureView colorView, GpuTextureView depthView) {
      this.colorAttachment = colorView;
      this.depthAttachment = depthView;
      return this;
   }

   public MeshRenderer attachments(Framebuffer framebuffer) {
      this.colorAttachment = framebuffer.getColorAttachmentView();
      this.depthAttachment = framebuffer.getDepthAttachmentView();
      return this;
   }

   public MeshRenderer clearColor(Color color) {
      this.clearColor = color;
      return this;
   }

   public MeshRenderer pipeline(RenderPipeline pipeline) {
      this.pipeline = pipeline;
      return this;
   }

   public MeshRenderer buffers(GpuBuffer vertexBuffer, GpuBuffer indexBuffer) {
      this.vertexBuffer = vertexBuffer;
      this.indexBuffer = indexBuffer;
      return this;
   }

   public MeshRenderer mesh(MeshBuilder mesh) {
      this.mesh = mesh;
      return this;
   }

   public MeshRenderer mesh(MeshBuilder mesh, Matrix4f matrix) {
      this.mesh = mesh;
      return this.transform(matrix);
   }

   public MeshRenderer mesh(MeshBuilder mesh, MatrixStack matrices) {
      this.mesh = mesh;
      return this.transform(matrices);
   }

   public MeshRenderer transform(Matrix4f matrix) {
      this.matrix = matrix;
      return this;
   }

   public MeshRenderer transform(MatrixStack matrices) {
      this.matrix = matrices.peek().getPositionMatrix();
      return this;
   }

   public MeshRenderer fullscreen() {
      return this.buffers(FullscreenQuad.vertices, FullscreenQuad.indices);
   }

   public MeshRenderer uniform(String name, GpuBufferSlice value) {
      this.uniforms.put(name, value);
      return this;
   }

   public MeshRenderer sampler(String name, GpuTextureView texture, GpuSampler sampler) {
      if (name != null && texture != null && sampler != null) {
         this.samplers.put(name, new Pair<>(texture, sampler));
      }

      return this;
   }

   public void end() {
      boolean pushedMatrix = false;

      try {
         if (this.mesh != null && this.mesh.isBuilding()) {
            this.mesh.end();
         }

         int indexCount;
         if (this.mesh != null) {
            indexCount = this.mesh.getIndicesCount();
         } else if (this.indexBuffer == null) {
            indexCount = 0;
         } else {
            indexCount = (int)(this.indexBuffer.size() / 4L);
         }

         if (indexCount <= 0) {
            return;
         }

         if (this.pipeline == null || this.colorAttachment == null) {
            throw new IllegalStateException("Missing render pipeline or attachment");
         }

         if (Renderer3D.worldProjectionActive || this.matrix != null) {
            RenderSystem.getModelViewStack().pushMatrix();
            pushedMatrix = true;
         }

         if (this.matrix != null) {
            RenderSystem.getModelViewStack().mul(this.matrix);
         }

         if (Renderer3D.worldProjectionActive) {
            applyCameraPosition();
         }

         GpuBuffer vertices = this.mesh != null ? this.mesh.getVertexBuffer() : this.vertexBuffer;
         GpuBuffer indices = this.mesh != null ? this.mesh.getIndexBuffer() : this.indexBuffer;
         OptionalInt clear = this.clearColor == null ? OptionalInt.empty() : OptionalInt.of(this.clearColor.pack());
         GpuBufferSlice meshData = MeshUniformBuffer.write(Renderer3D.projectionMatrix, RenderSystem.getModelViewStack());

         try (RenderPass renderPass = this.depthAttachment != null && this.pipeline.wantsDepthTexture()
               ? RenderSystem.getDevice()
                  .createCommandEncoder()
                  .createRenderPass(() -> passLabel(), this.colorAttachment, clear, this.depthAttachment, OptionalDouble.empty())
               : RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> passLabel(), this.colorAttachment, clear)) {
            renderPass.setPipeline(this.pipeline);
            renderPass.setUniform("MeshData", meshData);
            this.uniforms.forEach(renderPass::setUniform);
            this.samplers.forEach((name, textureAndSampler) -> bindTexture(renderPass, name, (Pair<GpuTextureView, GpuSampler>)textureAndSampler));
            renderPass.setVertexBuffer(0, vertices);
            renderPass.setIndexBuffer(indices, IndexType.INT);
            renderPass.drawIndexed(0, 0, indexCount, 1);
         }
      } finally {
         if (pushedMatrix) {
            RenderSystem.getModelViewStack().popMatrix();
         }

         this.colorAttachment = null;
         this.depthAttachment = null;
         this.clearColor = null;
         this.pipeline = null;
         this.mesh = null;
         this.vertexBuffer = null;
         this.indexBuffer = null;
         this.matrix = null;
         this.uniforms.clear();
         this.samplers.clear();
         taken = false;
      }
   }

   private static void bindTexture(RenderPass renderPass, String name, Pair<GpuTextureView, GpuSampler> textureAndSampler) {
      renderPass.bindTexture(name, textureAndSampler.getLeft(), textureAndSampler.getRight());
   }

   private static String passLabel() {
      return "Skiddy mesh";
   }
}
