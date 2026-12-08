package dev.skiddy.mixin;

import net.minecraft.client.render.DrawStyle;
import net.minecraft.client.render.debug.EntityHitboxDebugRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityHitboxDebugRenderer.class)
public class EntityHitboxDebugRendererMixin {
   @Inject(method = "drawHitbox", at = @At("HEAD"))
   private void onDrawHitbox(Entity entity, float tickDelta, boolean invisible, CallbackInfo ci) {
      Vec3d lerpedPos = entity.getLerpedPos(tickDelta);
      Vec3d offset = lerpedPos.subtract(entity.getEntityPos());
      Box box = entity.getBoundingBox().offset(offset);
      GizmoDrawing.box(box, DrawStyle.stroked(-16711936));
      Vec3d eyes = lerpedPos.add(0.0, entity.getStandingEyeHeight(), 0.0);
      Vec3d look = entity.getRotationVec(tickDelta);
      GizmoDrawing.arrow(eyes, eyes.add(look.multiply(2.0)), -16776961);
   }
}
