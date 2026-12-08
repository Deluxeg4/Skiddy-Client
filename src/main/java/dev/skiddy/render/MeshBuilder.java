package dev.skiddy.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import dev.skiddy.SkiddyClient;
import dev.skiddy.render.color.Color;
import java.nio.ByteBuffer;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryUtil;

public class MeshBuilder {
   private final VertexFormat format;
   private final int primitiveVerticesSize;
   public double alpha = 1.0;
   private ByteBuffer vertices = null;
   private long verticesPointerStart;
   private long verticesPointer;
   private ByteBuffer indices = null;
   private long indicesPointer;
   private int vertexIndex;
   private int indicesCount;
   private boolean building;
   private double cameraX;
   private double cameraZ;

   public MeshBuilder(RenderPipeline pipeline) {
      this(pipeline.getVertexFormat(), pipeline.getVertexFormatMode());
   }

   public MeshBuilder(VertexFormat format, DrawMode drawMode) {
      this.format = format;
      this.primitiveVerticesSize = format.getVertexSize();
   }

   public MeshBuilder(VertexFormat format, DrawMode drawMode, int vertexCapacity, int indexCapacity) {
      this(format, drawMode);
      this.allocate(vertexCapacity, indexCapacity);
   }

   public void begin() {
      if (this.building) {
         throw new IllegalStateException("Mesh.begin() called while already building.");
      }

      this.verticesPointer = this.verticesPointerStart;
      this.vertexIndex = 0;
      this.indicesCount = 0;
      this.building = true;
      if (Renderer3D.worldProjectionActive) {
         Vec3d cameraPos = SkiddyClient.minecraftClient.gameRenderer.getCamera().getCameraPos();
         this.cameraX = cameraPos.x;
         this.cameraZ = cameraPos.z;
      } else {
         this.cameraX = 0.0;
         this.cameraZ = 0.0;
      }
   }

   public MeshBuilder vec3(double x, double y, double z) {
      long pointer = this.verticesPointer;
      MemoryUtil.memPutFloat(pointer, (float)(x - this.cameraX));
      MemoryUtil.memPutFloat(pointer + 4L, (float)y);
      MemoryUtil.memPutFloat(pointer + 8L, (float)(z - this.cameraZ));
      this.verticesPointer += 12L;
      return this;
   }

   public MeshBuilder vec2(double x, double y) {
      long pointer = this.verticesPointer;
      MemoryUtil.memPutFloat(pointer, (float)x);
      MemoryUtil.memPutFloat(pointer + 4L, (float)y);
      this.verticesPointer += 8L;
      return this;
   }

   public MeshBuilder float4(float first, float second, float third, float fourth) {
      long pointer = this.verticesPointer;
      MemoryUtil.memPutFloat(pointer, first);
      MemoryUtil.memPutFloat(pointer + 4L, second);
      MemoryUtil.memPutFloat(pointer + 8L, third);
      MemoryUtil.memPutFloat(pointer + 12L, fourth);
      this.verticesPointer += 16L;
      return this;
   }

   public MeshBuilder float1(float value) {
      MemoryUtil.memPutFloat(this.verticesPointer, value);
      this.verticesPointer += 4L;
      return this;
   }

   public MeshBuilder float2(float first, float second) {
      long pointer = this.verticesPointer;
      MemoryUtil.memPutFloat(pointer, first);
      MemoryUtil.memPutFloat(pointer + 4L, second);
      this.verticesPointer += 8L;
      return this;
   }

   public MeshBuilder color(Color color) {
      long pointer = this.verticesPointer;
      MemoryUtil.memPutByte(pointer, (byte)color.r);
      MemoryUtil.memPutByte(pointer + 1L, (byte)color.g);
      MemoryUtil.memPutByte(pointer + 2L, (byte)color.b);
      MemoryUtil.memPutByte(pointer + 3L, (byte)(color.a * (float)this.alpha));
      this.verticesPointer += 4L;
      return this;
   }

   public int next() {
      return this.vertexIndex++;
   }

   public void line(int first, int second) {
      long pointer = this.indicesPointer + this.indicesCount * 4L;
      MemoryUtil.memPutInt(pointer, first);
      MemoryUtil.memPutInt(pointer + 4L, second);
      this.indicesCount += 2;
   }

   public void quad(int first, int second, int third, int fourth) {
      long pointer = this.indicesPointer + this.indicesCount * 4L;
      MemoryUtil.memPutInt(pointer, first);
      MemoryUtil.memPutInt(pointer + 4L, second);
      MemoryUtil.memPutInt(pointer + 8L, third);
      MemoryUtil.memPutInt(pointer + 12L, third);
      MemoryUtil.memPutInt(pointer + 16L, fourth);
      MemoryUtil.memPutInt(pointer + 20L, first);
      this.indicesCount += 6;
   }

   public void triangle(int v1, int v2, int v3) {
      long pointer = this.indicesPointer + this.indicesCount * 4L;
      MemoryUtil.memPutInt(pointer, v1);
      MemoryUtil.memPutInt(pointer + 4L, v2);
      MemoryUtil.memPutInt(pointer + 8L, v3);
      this.indicesCount += 3;
   }

   public void reserveQuad() {
      this.reserve(4, 6);
   }

   public void reserveTriangle() {
      this.reserve(3, 3);
   }

   public void reserveLine() {
      this.reserve(2, 2);
   }

   public void reserve(int vertexCount, int indexCount) {
      if (vertexCount >= 0 && indexCount >= 0) {
         int requiredVertexBytes = Math.multiplyExact(Math.addExact(this.vertexIndex, vertexCount), this.primitiveVerticesSize);
         int requiredIndexBytes = Math.multiplyExact(Math.addExact(this.indicesCount, indexCount), 4);
         if (this.vertices != null && this.indices != null) {
            if (requiredVertexBytes > this.vertices.capacity()) {
               int usedBytes = this.vertexBytes();
               int newCapacity = (int)Math.min(2147483647L, Math.max(this.vertices.capacity() * 2L, requiredVertexBytes));
               ByteBuffer grown = BufferUtils.createByteBuffer(newCapacity);
               MemoryUtil.memCopy(MemoryUtil.memAddress0(this.vertices), MemoryUtil.memAddress0(grown), usedBytes);
               this.vertices = grown;
               this.verticesPointerStart = MemoryUtil.memAddress0(this.vertices);
               this.verticesPointer = this.verticesPointerStart + usedBytes;
            }

            if (requiredIndexBytes > this.indices.capacity()) {
               int newCapacity = (int)Math.min(2147483647L, Math.max(this.indices.capacity() * 2L, requiredIndexBytes));
               ByteBuffer grown = BufferUtils.createByteBuffer(newCapacity);
               MemoryUtil.memCopy(MemoryUtil.memAddress0(this.indices), MemoryUtil.memAddress0(grown), this.indicesCount * 4L);
               this.indices = grown;
               this.indicesPointer = MemoryUtil.memAddress0(this.indices);
            }
         } else {
            this.allocate(Math.max(1024, vertexCount), Math.max(2048, indexCount));
         }
      } else {
         throw new IllegalArgumentException("Negative mesh reservation");
      }
   }

   private void allocate(int vertexCapacity, int indexCapacity) {
      this.vertices = BufferUtils.createByteBuffer(Math.multiplyExact(this.primitiveVerticesSize, vertexCapacity));
      this.verticesPointer = this.verticesPointerStart = MemoryUtil.memAddress0(this.vertices);
      this.indices = BufferUtils.createByteBuffer(Math.multiplyExact(indexCapacity, 4));
      this.indicesPointer = MemoryUtil.memAddress0(this.indices);
   }

   public void end() {
      if (!this.building) {
         throw new IllegalStateException("Mesh.end() called while not building.");
      }

      this.building = false;
   }

   public boolean isBuilding() {
      return this.building;
   }

   public GpuBuffer getVertexBuffer() {
      this.vertices.limit(this.vertexBytes());
      return this.format.uploadImmediateVertexBuffer(this.vertices);
   }

   public GpuBuffer getIndexBuffer() {
      this.indices.limit(this.indicesCount * 4);
      return this.format.uploadImmediateIndexBuffer(this.indices);
   }

   public int getIndicesCount() {
      return this.indicesCount;
   }

   private int vertexBytes() {
      return (int)(this.verticesPointer - this.verticesPointerStart);
   }
}
