package dev.skiddy.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.skiddy.module.impl.Freecam;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.debug.ChunkBorderDebugRenderer;
import net.minecraft.util.math.ChunkSectionPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChunkBorderDebugRenderer.class)
public abstract class ChunkBorderDebugRendererMixin {
   @Shadow
   @Final
   private MinecraftClient client;

   @ModifyExpressionValue(
      method = "render",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/ChunkSectionPos;from(Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/util/math/ChunkSectionPos;")
   )
   private ChunkSectionPos modifyChunkSection(ChunkSectionPos sectionPos) {
      return Freecam.cameraSection(sectionPos, this.client);
   }
}
