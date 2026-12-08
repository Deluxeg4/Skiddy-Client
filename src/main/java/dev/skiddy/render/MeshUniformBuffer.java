package dev.skiddy.render;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import net.minecraft.client.gl.DynamicUniformStorage;
import org.joml.Matrix4f;

public class MeshUniformBuffer {
   public static final int SIZE = new Std140SizeCalculator().putMat4f().putMat4f().get();
   private static final MeshUniformsData meshUniformsData = new MeshUniformsData();
   private static final DynamicUniformStorage<MeshUniformsData> dynamicUniformStorage = new DynamicUniformStorage<>("Skiddy - Mesh UBO", SIZE, 512);

   public static void clear() {
      dynamicUniformStorage.clear();
   }

   public static GpuBufferSlice write(Matrix4f projection, Matrix4f modelView) {
      meshUniformsData.projection = projection;
      meshUniformsData.modelView = modelView;
      return dynamicUniformStorage.write(meshUniformsData);
   }
}
