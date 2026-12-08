package dev.skiddy.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import dev.skiddy.mixin.RenderPipelineBuilderAccessor;
import net.minecraft.client.gl.UniformType;
import net.minecraft.util.Identifier;

public class PipelineBuilder {
   private final Builder builder = RenderPipeline.builder();
   private boolean lineSmooth;

   public PipelineBuilder(Snippet[] snippets) {
      for (Snippet snippet : snippets) {
         ((RenderPipelineBuilderAccessor)this.builder).invokeWithSnippet(snippet);
      }
   }

   public PipelineBuilder lineSmooth() {
      this.lineSmooth = true;
      return this;
   }

   public PipelineBuilder location(Identifier location) {
      this.builder.withLocation(location);
      return this;
   }

   public PipelineBuilder vertexFormat(VertexFormat format, DrawMode drawMode) {
      this.builder.withVertexFormat(format, drawMode);
      return this;
   }

   public PipelineBuilder vertexShader(Identifier shader) {
      this.builder.withVertexShader(shader);
      return this;
   }

   public PipelineBuilder fragmentShader(Identifier shader) {
      this.builder.withFragmentShader(shader);
      return this;
   }

   public PipelineBuilder sampler(String sampler) {
      this.builder.withSampler(sampler);
      return this;
   }

   public PipelineBuilder uniform(String name, UniformType type) {
      this.builder.withUniform(name, type);
      return this;
   }

   public PipelineBuilder depthTest(DepthTestFunction function) {
      this.builder.withDepthTestFunction(function);
      return this;
   }

   public PipelineBuilder depthWrite(boolean depthWrite) {
      this.builder.withDepthWrite(depthWrite);
      return this;
   }

   public PipelineBuilder blend(BlendFunction blend) {
      this.builder.withBlend(blend);
      return this;
   }

   public PipelineBuilder cull(boolean cull) {
      this.builder.withCull(cull);
      return this;
   }

   public RenderPipeline build() {
      RenderPipeline pipeline = this.builder.build();
      ((LineSmoothRenderPipeline)pipeline).setLineSmooth(this.lineSmooth);
      return pipeline;
   }
}
