package dev.skiddy.mixin;

import net.minecraft.world.gen.HeightContext;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(HeightContext.class)
public abstract class HeightContextMixin {
   @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/gen/chunk/ChunkGenerator;getMinimumY()I"))
   private int redirectMinimumY(ChunkGenerator generator) {
      return generator == null ? -9999999 : generator.getMinimumY();
   }

   @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/gen/chunk/ChunkGenerator;getWorldHeight()I"))
   private int redirectWorldHeight(ChunkGenerator generator) {
      return generator == null ? 100000000 : generator.getWorldHeight();
   }
}
