package dev.skiddy.module.impl;

import dev.skiddy.event.Render3DEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.support.PearlSimulation;
import dev.skiddy.render.BoxRenderMode;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.ColorPaletteSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.ColorUtil;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

public class PearlTrajectory extends Module {
   private static final Color ENTITY_HIT_CROSSHAIR = new Color(255, 70, 70, 255);
   private static final Color ENTITY_HIT_BEAM = new Color(255, 60, 60, 120);
   private static final Predicate<Entity> HITTABLE = PearlTrajectory::isHittable;
   private final Color crosshairColor = new Color(0, 0, 0, 0);
   private final Color beamColor = new Color(0, 0, 0, 0);
   private final Color lineStartColor = new Color(0, 0, 0, 0);
   private final Color lineEndColor = new Color(0, 0, 0, 0);
   private final Color segmentColor = new Color(0, 0, 0, 0);
   private final Color boxColor = new Color(0, 0, 0, 0);
   private final Color outlineColor = new Color(0, 0, 0, 0);
   private final Color fadeColor = new Color(0, 0, 0, 0);
   private ColorPaletteSetting lineColor;
   private ColorPaletteSetting fillColor;
   private BooleanSetting accentColor;
   private BooleanSetting landingBox;
   private BooleanSetting crosshair;
   private BooleanSetting beam;
   private NumberSetting beamHeight;
   private BooleanSetting gradient;
   private BooleanSetting entityDetection;
   private BooleanSetting otherPlayers;
   private final PearlSimulation pearlSimulation = new PearlSimulation();
   private final Map<UUID, PearlSimulation> simulations = new HashMap<>();
   private long frame;

   @Override
   public void init() {
      this.setModuleInfo(75, -1, ModuleCategory.RENDER);
      this.lineColor = new ColorPaletteSetting(193, 130, 100, 255, 220);
      this.fillColor = new ColorPaletteSetting(134, 130, 100, 255, 60);
      this.accentColor = new BooleanSetting(124, false);
      this.landingBox = new BooleanSetting(1, true);
      this.crosshair = new BooleanSetting(122, true);
      this.beam = new BooleanSetting(207, true);
      this.beamHeight = new NumberSetting(180, 1.0, 20.0, 6.0, 1.0);
      this.gradient = new BooleanSetting(153, true);
      this.entityDetection = new BooleanSetting(42, true);
      this.otherPlayers = new BooleanSetting(10, false);
      Setting[] settings = new Setting[]{
         this.lineColor,
         this.fillColor,
         this.accentColor,
         this.landingBox,
         this.crosshair,
         this.beam,
         this.beamHeight,
         this.gradient,
         this.entityDetection,
         this.otherPlayers
      };
      this.addSettings(settings);
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.pearlSimulation.valid = false;
      this.simulations.clear();
   }

   @Subscribe
   public void onRender3D(Render3DEvent event) {
      if (this.client.player != null && this.client.world != null) {
         this.frame++;
         this.renderFor(this.client.player, this.pearlSimulation, event);
         if (this.otherPlayers.isValue()) {
            int tracked = 0;
            List<AbstractClientPlayerEntity> players = this.client.world.getPlayers();

            for (int i = 0; i < players.size(); i++) {
               PlayerEntity player = players.get(i);
               if (player != this.client.player) {
                  PearlSimulation state = this.simulations.get(player.getUuid());
                  if (state == null) {
                     state = new PearlSimulation();
                     this.simulations.put(player.getUuid(), state);
                  }

                  state.frame = this.frame;
                  tracked++;
                  this.renderFor(player, state, event);
               }
            }

            if (this.simulations.size() > tracked) {
               this.removeStale();
            }
         } else if (!this.simulations.isEmpty()) {
            this.simulations.clear();
         }
      }
   }

   private void removeStale() {
      Iterator<PearlSimulation> iterator = this.simulations.values().iterator();

      while (iterator.hasNext()) {
         if (iterator.next().frame != this.frame) {
            iterator.remove();
         }
      }
   }

   private void renderFor(PlayerEntity player, PearlSimulation state, Render3DEvent event) {
      ItemStack mainHand = player.getStackInHand(Hand.MAIN_HAND);
      ItemStack offHand = player.getStackInHand(Hand.OFF_HAND);
      if (!this.isThrowable(mainHand) && !this.isThrowable(offHand)) {
         state.valid = false;
      } else {
         this.simulate(player, state);
         this.renderTrajectory(player, state, event);
      }
   }

   private boolean isThrowable(ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      } else if (stack.getItem() == Items.ENDER_PEARL) {
         return true;
      } else {
         return stack.getItem() == Items.SNOWBALL ? true : stack.getItem() == Items.EGG;
      }
   }

   private void simulate(PlayerEntity player, PearlSimulation state) {
      float yaw = player.getYaw();
      float pitch = player.getPitch();
      Vec3d velocity = player.getVelocity();
      double x = player.getX();
      double y = player.getY();
      double z = player.getZ();
      boolean onGround = player.isOnGround();
      long time = this.client.world.getTime();
      boolean detectEntities = this.entityDetection.isValue();
      if (!state.valid
         || state.time != time
         || state.world != this.client.world
         || state.yaw != yaw
         || state.pitch != pitch
         || state.cachedX != x
         || state.cachedY != y
         || state.cachedZ != z
         || state.cachedVelocityX != velocity.x
         || state.cachedVelocityY != velocity.y
         || state.cachedVelocityZ != velocity.z
         || state.cachedOnGround != onGround
         || state.cachedDetectEntities != detectEntities) {
         state.time = time;
         state.world = this.client.world;
         state.yaw = yaw;
         state.pitch = pitch;
         state.cachedX = x;
         state.cachedY = y;
         state.cachedZ = z;
         state.cachedVelocityX = velocity.x;
         state.cachedVelocityY = velocity.y;
         state.cachedVelocityZ = velocity.z;
         state.cachedOnGround = onGround;
         state.cachedDetectEntities = detectEntities;
         state.valid = true;
         float pitchRad = (float)Math.toRadians(pitch);
         float yawRad = (float)Math.toRadians(yaw);
         double motionX = -Math.sin(yawRad) * Math.cos(pitchRad) * 1.5;
         double motionY = -Math.sin(pitchRad) * 1.5;
         double motionZ = Math.cos(yawRad) * Math.cos(pitchRad) * 1.5;
         motionX += velocity.x;
         motionZ += velocity.z;
         if (!onGround) {
            motionY += velocity.y;
         }

         double eyeOffset = player.getEyeY() - player.getY();
         y += eyeOffset - 0.1;
         double[] points = state.points;
         int count = 0;
         points[0] = x;
         points[1] = y;
         points[2] = z;
         count++;
         state.originX = x;
         state.originY = y;
         state.originZ = z;
         boolean landed = false;
         BlockPos landingBlock = null;
         double landX = 0.0;
         double landY = 0.0;
         double landZ = 0.0;

         for (int step = 0; step < 300; step++) {
            double nextX = x + motionX;
            double nextY = y + motionY;
            double nextZ = z + motionZ;
            if (nextY < this.client.world.getBottomY() - 64) {
               break;
            }

            BlockHitResult hit = this.client
               .world
               .raycast(new RaycastContext(new Vec3d(x, y, z), new Vec3d(nextX, nextY, nextZ), ShapeType.COLLIDER, FluidHandling.NONE, player));
            if (hit.getType() == Type.BLOCK) {
               Vec3d pos = hit.getPos();
               points[count * 3] = pos.x;
               points[count * 3 + 1] = pos.y;
               points[count * 3 + 2] = pos.z;
               count++;
               landed = true;
               landX = pos.x;
               landY = pos.y;
               landZ = pos.z;
               landingBlock = hit.getBlockPos();
               break;
            }

            x = nextX;
            y = nextY;
            z = nextZ;
            points[count * 3] = x;
            points[count * 3 + 1] = y;
            points[count * 3 + 2] = z;
            count++;
            double drag = this.client.world.getFluidState(BlockPos.ofFloored(x, y, z)).isIn(FluidTags.WATER) ? 0.8 : 0.99;
            motionX *= drag;
            double draggedY = motionY * drag;
            motionZ *= drag;
            motionY = draggedY - 0.03;
         }

         boolean entityHit = false;
         if (detectEntities && count >= 2) {
            double minX = Double.MAX_VALUE;
            double minY = Double.MAX_VALUE;
            double minZ = Double.MAX_VALUE;
            double maxX = -Double.MAX_VALUE;
            double maxY = -Double.MAX_VALUE;
            double maxZ = -Double.MAX_VALUE;

            for (int i = 0; i < count; i++) {
               double px = points[i * 3];
               double py = points[i * 3 + 1];
               double pz = points[i * 3 + 2];
               minX = Math.min(minX, px);
               minY = Math.min(minY, py);
               minZ = Math.min(minZ, pz);
               maxX = Math.max(maxX, px);
               maxY = Math.max(maxY, py);
               maxZ = Math.max(maxZ, pz);
            }

            List<Entity> entities = this.client
               .world
               .getOtherEntities(player, new Box(minX - 1.0, minY - 1.0, minZ - 1.0, maxX + 1.0, maxY + 1.0, maxZ + 1.0), HITTABLE);
            if (!entities.isEmpty()) {
               for (int segment = 0; segment < count - 1; segment++) {
                  double startX = points[segment * 3];
                  double startY = points[segment * 3 + 1];
                  double startZ = points[segment * 3 + 2];
                  double deltaX = points[segment * 3 + 3] - startX;
                  double deltaY = points[segment * 3 + 4] - startY;
                  double deltaZ = points[segment * 3 + 5] - startZ;
                  double segMinX = Math.min(startX, startX + deltaX);
                  double segMaxX = Math.max(startX, startX + deltaX);
                  double segMinY = Math.min(startY, startY + deltaY);
                  double segMaxY = Math.max(startY, startY + deltaY);
                  double segMinZ = Math.min(startZ, startZ + deltaZ);
                  double segMaxZ = Math.max(startZ, startZ + deltaZ);
                  double nearest = Double.MAX_VALUE;

                  for (int e = 0; e < entities.size(); e++) {
                     Box box = entities.get(e).getBoundingBox();
                     double boxMinX = box.minX - 0.3;
                     double boxMinY = box.minY - 0.3;
                     double boxMinZ = box.minZ - 0.3;
                     double boxMaxX = box.maxX + 0.3;
                     double boxMaxY = box.maxY + 0.3;
                     double boxMaxZ = box.maxZ + 0.3;
                     if (!(boxMaxX < segMinX)
                        && !(boxMinX > segMaxX)
                        && !(boxMaxY < segMinY)
                        && !(boxMinY > segMaxY)
                        && !(boxMaxZ < segMinZ)
                        && !(boxMinZ > segMaxZ)) {
                        double t = intersectBox(boxMinX, boxMinY, boxMinZ, boxMaxX, boxMaxY, boxMaxZ, startX, startY, startZ, deltaX, deltaY, deltaZ);
                        if (t >= 0.0 && t < nearest) {
                           nearest = t;
                        }
                     }
                  }

                  if (nearest != Double.MAX_VALUE) {
                     count = segment + 1;
                     landX = startX + nearest * deltaX;
                     landY = startY + nearest * deltaY;
                     landZ = startZ + nearest * deltaZ;
                     points[count * 3] = landX;
                     points[count * 3 + 1] = landY;
                     points[count * 3 + 2] = landZ;
                     count++;
                     landed = true;
                     landingBlock = null;
                     entityHit = true;
                     break;
                  }
               }
            }
         }

         state.pointCount = count;
         state.landed = landed;
         state.entityHit = entityHit;
         state.landX = landX;
         state.landY = landY;
         state.landZ = landZ;
         state.blockPos = landingBlock;
      }
   }

   private static double intersectBox(
      double minX,
      double minY,
      double minZ,
      double maxX,
      double maxY,
      double maxZ,
      double startX,
      double startY,
      double startZ,
      double deltaX,
      double deltaY,
      double deltaZ
   ) {
      double best = 1.0;
      boolean found = false;
      if (deltaX > 1.0E-7) {
         double t = (minX - startX) / deltaX;
         if (isCloserHit(t, best, startY + t * deltaY, startZ + t * deltaZ, minY, maxY, minZ, maxZ)) {
            best = t;
            found = true;
         }
      } else if (deltaX < -1.0E-7) {
         double t = (maxX - startX) / deltaX;
         if (isCloserHit(t, best, startY + t * deltaY, startZ + t * deltaZ, minY, maxY, minZ, maxZ)) {
            best = t;
            found = true;
         }
      }

      if (deltaY > 1.0E-7) {
         double t = (minY - startY) / deltaY;
         if (isCloserHit(t, best, startZ + t * deltaZ, startX + t * deltaX, minZ, maxZ, minX, maxX)) {
            best = t;
            found = true;
         }
      } else if (deltaY < -1.0E-7) {
         double t = (maxY - startY) / deltaY;
         if (isCloserHit(t, best, startZ + t * deltaZ, startX + t * deltaX, minZ, maxZ, minX, maxX)) {
            best = t;
            found = true;
         }
      }

      if (deltaZ > 1.0E-7) {
         double t = (minZ - startZ) / deltaZ;
         if (isCloserHit(t, best, startX + t * deltaX, startY + t * deltaY, minX, maxX, minY, maxY)) {
            best = t;
            found = true;
         }
      } else if (deltaZ < -1.0E-7) {
         double t = (maxZ - startZ) / deltaZ;
         if (isCloserHit(t, best, startX + t * deltaX, startY + t * deltaY, minX, maxX, minY, maxY)) {
            best = t;
            found = true;
         }
      }

      return found ? best : -1.0;
   }

   private static boolean isCloserHit(double t, double best, double a, double b, double minA, double maxA, double minB, double maxB) {
      return 0.0 < t && t < best && minA - 1.0E-7 < a && a < maxA + 1.0E-7 && minB - 1.0E-7 < b && b < maxB + 1.0E-7;
   }

   private void renderTrajectory(PlayerEntity player, PearlSimulation state, Render3DEvent event) {
      float tickDelta = event.tickDelta;
      double eyeOffset = player.getEyeY() - player.getY();
      double offsetX = MathHelper.lerp(tickDelta, player.lastRenderX, player.getX()) - state.originX;
      double offsetY = MathHelper.lerp(tickDelta, player.lastRenderY, player.getY()) + eyeOffset - 0.1 - state.originY;
      double offsetZ = MathHelper.lerp(tickDelta, player.lastRenderZ, player.getZ()) - state.originZ;
      Color lineColor = this.accentColor.isValue() ? ColorUtil.accent(this.lineColor.getAlpha(), 1) : this.lineColor.getColor();
      Color boxColor = this.accentColor.isValue() ? ColorUtil.accent(this.fillColor.getAlpha(), 1) : this.fillColor.getColor();
      this.renderLine(state, offsetX, offsetY, offsetZ, lineColor, state.entityHit, event);
      if (state.landed) {
         boolean entityHit = state.entityHit;
         Color crosshairColor = entityHit ? ENTITY_HIT_CROSSHAIR : this.crosshairColor.set(lineColor).setA(255);
         Color beamColor = entityHit ? ENTITY_HIT_BEAM : this.beamColor.set(lineColor).setA(80);
         if (this.landingBox.isValue() && state.blockPos != null) {
            Color fill = entityHit ? this.lineStartColor.set(255, 60, 60, boxColor.a) : boxColor;
            Color outline = entityHit
               ? this.lineEndColor.set(255, 80, 80, Math.min(boxColor.a + 120, 255))
               : this.lineEndColor.set(boxColor).setA(Math.min(boxColor.a + 120, 255));
            event.renderer.block(state.blockPos, fill, outline, BoxRenderMode.Both);
         }

         double landX = state.landX + offsetX;
         double landY = state.landY + offsetY;
         double landZ = state.landZ + offsetZ;
         if (this.crosshair.isValue()) {
            this.renderCrosshair(landX, landY, landZ, crosshairColor, event);
         }

         if (this.beam.isValue()) {
            this.renderBeam(landX, landY, landZ, beamColor, event);
         }
      }
   }

   private void renderLine(PearlSimulation state, double offsetX, double offsetY, double offsetZ, Color color, boolean entityHit, Render3DEvent event) {
      int pointCount = state.pointCount;
      if (pointCount >= 2) {
         double[] points = state.points;
         int segments = pointCount - 1;
         Color hitColor = this.segmentColor.set(255, 60, 60, color.a);

         for (int i = 0; i < segments; i++) {
            double x1 = points[i * 3] + offsetX;
            double y1 = points[i * 3 + 1] + offsetY;
            double z1 = points[i * 3 + 2] + offsetZ;
            double x2 = points[i * 3 + 3] + offsetX;
            double y2 = points[i * 3 + 4] + offsetY;
            double z2 = points[i * 3 + 5] + offsetZ;
            float start = (float)i / segments;
            float end = (float)(i + 1) / segments;
            Color startColor;
            Color endColor;
            if (this.gradient.isValue()) {
               float startFade = 1.0F - start * 0.75F;
               float endFade = 1.0F - end * 0.75F;
               if (entityHit) {
                  startColor = this.gradient(this.boxColor, color, hitColor, start, startFade);
                  endColor = this.gradient(this.outlineColor, color, hitColor, end, endFade);
               } else {
                  startColor = this.boxColor.set(color).setA((int)(color.a * startFade));
                  endColor = this.outlineColor.set(color).setA((int)(color.a * endFade));
               }
            } else if (entityHit) {
               startColor = this.gradient(this.boxColor, color, hitColor, start, 1.0F);
               endColor = this.gradient(this.outlineColor, color, hitColor, end, 1.0F);
            } else {
               startColor = color;
               endColor = color;
            }

            event.renderer.gradientLine(x1, y1, z1, x2, y2, z2, startColor, endColor);
         }
      }
   }

   private Color gradient(Color target, Color from, Color to, float progress, float alphaFactor) {
      return target.set(
         (int)(from.r + (to.r - from.r) * progress),
         (int)(from.g + (to.g - from.g) * progress),
         (int)(from.b + (to.b - from.b) * progress),
         (int)((from.a + (to.a - from.a) * progress) * alphaFactor)
      );
   }

   private void renderCrosshair(double x, double y, double z, Color color, Render3DEvent event) {
      double size = 0.25;
      event.renderer.line(x - size, y, z, x + size, y, z, color);
      event.renderer.line(x, y - size, z, x, y + size, z, color);
      event.renderer.line(x, y, z - size, x, y, z + size, color);
   }

   private void renderBeam(double x, double y, double z, Color color, Render3DEvent event) {
      int height = this.beamHeight.getInt();
      Color fadedColor = this.fadeColor.set(color).setA(0);
      event.renderer.gradientLine(x, y, z, x, y + height, z, color, fadedColor);
   }

   private static boolean isHittable(Entity entity) {
      return entity instanceof LivingEntity;
   }
}
