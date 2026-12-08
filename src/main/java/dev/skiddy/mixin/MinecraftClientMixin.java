package dev.skiddy.mixin;

import dev.skiddy.SkiddyClient;
import dev.skiddy.event.AttackEvent;
import dev.skiddy.event.BlockBreakingEvent;
import dev.skiddy.event.ClientTickEvent;
import dev.skiddy.event.EventBus;
import dev.skiddy.event.ItemUseEvent;
import dev.skiddy.event.PostItemUseEvent;
import dev.skiddy.event.ScreenOpenEvent;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.impl.FriendsModule;
import dev.skiddy.render.BlurRenderer;
import dev.skiddy.render.FullscreenQuad;
import dev.skiddy.render.svg.SvgIconBaker;
import dev.skiddy.render.text.FontManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.Window;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
   @Shadow
   @Nullable
   public ClientWorld world;
   @Shadow
   @Final
   private Window window;
   @Shadow
   private int itemUseCooldown;

   @Inject(method = "tick", at = @At("HEAD"))
   private void onTick(CallbackInfo ci) {
      EventBus.post(new ClientTickEvent());
      if (this.world != null) {
         EventBus.post(new WorldTickEvent());
      }
   }

   @Inject(method = "doItemUse", at = @At("RETURN"), cancellable = true)
   private void onDoItemUseReturn(CallbackInfo ci) {
      PostItemUseEvent event = new PostItemUseEvent(this.itemUseCooldown);
      EventBus.post(event);
      if (event.isCancelled()) {
         ci.cancel();
      }

      this.itemUseCooldown = event.cooldown;
   }

   @Inject(method = "doItemUse", at = @At("HEAD"), cancellable = true)
   private void onDoItemUseHead(CallbackInfo ci) {
      ItemUseEvent event = new ItemUseEvent(this.itemUseCooldown);
      EventBus.post(event);
      if (event.isCancelled()) {
         ci.cancel();
      }

      this.itemUseCooldown = event.cooldown;
   }

   @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
   private void onDoAttack(CallbackInfoReturnable<Boolean> cir) {
      AttackEvent event = new AttackEvent();
      EventBus.post(event);
      if (event.isCancelled()) {
         cir.cancel();
         cir.setReturnValue(false);
      } else {
         FriendsModule friends = (FriendsModule)SkiddyClient.skiddyClient.moduleManager.getModule(FriendsModule.class);
         if (friends.antiAttack.isValue()) {
            if (SkiddyClient.minecraftClient.player != null && SkiddyClient.minecraftClient.currentScreen == null) {
               if (SkiddyClient.minecraftClient.crosshairTarget instanceof EntityHitResult entityHit) {
                  if (entityHit.getEntity() instanceof PlayerEntity player) {
                     if (friends.isFriend(player)) {
                        event.cancel();
                     }
                  }
               }
            }
         }
      }
   }

   @Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
   private void onHandleBlockBreaking(boolean breaking, CallbackInfo ci) {
      BlockBreakingEvent event = new BlockBreakingEvent();
      EventBus.post(event);
      if (event.isCancelled()) {
         ci.cancel();
      }
   }

   @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
   private void onSetScreen(Screen screen, CallbackInfo ci) {
      ScreenOpenEvent event = new ScreenOpenEvent(screen);
      EventBus.post(event);
      if (event.isCancelled()) {
         ci.cancel();
      }
   }

   @Inject(method = "stop", at = @At("HEAD"))
   private void onStop(CallbackInfo ci) {
      if (SkiddyClient.skiddyClient != null && SkiddyClient.skiddyClient.getConfigService() != null) {
         SkiddyClient.skiddyClient.getConfigService().saveActiveConfig();
      }
   }

   @Inject(method = "close", at = @At("HEAD"))
   private void onClose(CallbackInfo ci) {
      BlurRenderer.close();
      FullscreenQuad.close();
      FontManager.unload();
      SvgIconBaker.close();
   }
}
