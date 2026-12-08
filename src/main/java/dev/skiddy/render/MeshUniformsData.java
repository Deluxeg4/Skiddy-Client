package dev.skiddy.render;

import com.mojang.blaze3d.buffers.Std140Builder;
import java.nio.ByteBuffer;
import net.minecraft.client.gl.DynamicUniformStorage.Uploadable;
import org.joml.Matrix4f;

public class MeshUniformsData implements Uploadable {
   public Matrix4f projection;
   public Matrix4f modelView;

   @Override
   public void write(ByteBuffer buffer) {
      Std140Builder.intoBuffer(buffer).putMat4f(this.projection).putMat4f(this.modelView);
   }

   @Override
   public boolean equals(Object other) {
      return false;
   }
}
