package dev.skiddy.mixin;

import dev.skiddy.util.world.LightSectionCache;
import net.minecraft.server.world.ServerLightingProvider;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.world.LightType;
import net.minecraft.world.chunk.ChunkNibbleArray;
import net.minecraft.world.chunk.light.LightingProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightingProvider.class)
public abstract class LightingProviderMixin {
   @Inject(method = "<init>(Lnet/minecraft/world/chunk/ChunkProvider;ZZ)V", at = @At("RETURN"))
   private void onInit(CallbackInfo ci) {
      if (!this.isServerProvider()) {
         LightSectionCache.clear();
      }
   }

   @Inject(method = "enqueueSectionData", at = @At("HEAD"))
   private void onEnqueueSectionData(LightType lightType, ChunkSectionPos pos, ChunkNibbleArray nibbles, CallbackInfo ci) {
      if (lightType == LightType.BLOCK && !this.isServerProvider()) {
         LightSectionCache.update(pos.asLong(), nibbles);
      }
   }

   @Inject(method = "setColumnEnabled", at = @At("HEAD"))
   private void onSetColumnEnabled(ChunkPos pos, boolean enabled, CallbackInfo ci) {
      if (!enabled && !this.isServerProvider()) {
         LightSectionCache.removeChunk(pos.x, pos.z);
      }
   }

   private boolean isServerProvider() {
      return (Object)this instanceof ServerLightingProvider;
   }
}
