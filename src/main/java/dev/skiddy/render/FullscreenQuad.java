package dev.skiddy.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryStack;

public class FullscreenQuad {
   public static GpuBuffer vertices;
   public static GpuBuffer indices;

   private FullscreenQuad() {
   }

   public static void init() {
      if (FullscreenQuad.vertices == null) {
         try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer vertices = stack.malloc(32);
            vertices.asFloatBuffer().put(new float[]{-1.0F, -1.0F, -1.0F, 1.0F, 1.0F, 1.0F, 1.0F, -1.0F});
            ByteBuffer indices = stack.malloc(24);
            indices.asIntBuffer().put(new int[]{0, 1, 2, 2, 3, 0});
            FullscreenQuad.vertices = RenderSystem.getDevice().createBuffer(() -> verticesLabel(), 32, vertices);

            try {
               FullscreenQuad.indices = RenderSystem.getDevice().createBuffer(() -> indicesLabel(), 64, indices);
            } catch (RuntimeException failure) {
               FullscreenQuad.vertices.close();
               FullscreenQuad.vertices = null;
               throw failure;
            }
         }
      }
   }

   public static void close() {
      if (vertices != null) {
         vertices.close();
      }

      if (indices != null) {
         indices.close();
      }

      vertices = null;
      indices = null;
   }

   private static String indicesLabel() {
      return "Skiddy fullscreen indices";
   }

   private static String verticesLabel() {
      return "Skiddy fullscreen vertices";
   }
}
