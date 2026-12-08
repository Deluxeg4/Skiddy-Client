package dev.skiddy.mixin;

import dev.skiddy.SkiddyClient;
import dev.skiddy.module.impl.AutoReconnect;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.DirectionalLayoutWidget;
import net.minecraft.client.gui.widget.ButtonWidget.Builder;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DisconnectedScreen.class)
public abstract class DisconnectedScreenMixin extends Screen {
   @Shadow
   @Final
   private DirectionalLayoutWidget grid;
   @Unique
   private ButtonWidget reconnectButton;
   @Unique
   private double ticksLeft;

   public DisconnectedScreenMixin(Text title) {
      super(title);
   }

   @Inject(method = "init", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/widget/DirectionalLayoutWidget;refreshPositions()V", shift = Shift.BEFORE))
   private void onInit(CallbackInfo ci) {
      AutoReconnect autoReconnect = this.autoReconnect();
      if (autoReconnect != null) {
         this.ticksLeft = autoReconnect.getDelay() * 20.0;
         if (autoReconnect.getServerAddress() != null && !autoReconnect.hidesButtons()) {
            this.reconnectButton = new Builder(Text.literal(this.buttonText()), this::onReconnectPressed).build();
            this.grid.add(this.reconnectButton);
         }
      }
   }

   @Override
   public void tick() {
      AutoReconnect autoReconnect = this.autoReconnect();
      if (autoReconnect != null && autoReconnect.isEnabled() && autoReconnect.getServerAddress() != null) {
         if (this.ticksLeft <= 0.0) {
            this.reconnect();
         } else {
            this.ticksLeft--;
            if (this.reconnectButton != null) {
               this.reconnectButton.setMessage(Text.literal(this.buttonText()));
            }
         }
      }
   }

   @Unique
   private AutoReconnect autoReconnect() {
      return SkiddyClient.skiddyClient != null && SkiddyClient.skiddyClient.getModuleManager() != null
         ? (AutoReconnect)SkiddyClient.skiddyClient.getModuleManager().getModule(AutoReconnect.class)
         : null;
   }

   @Unique
   private String buttonText() {
      AutoReconnect autoReconnect = this.autoReconnect();
      String text = "Reconnect";
      if (autoReconnect != null && autoReconnect.isEnabled()) {
         text = text + " " + String.format("(%.1f)", this.ticksLeft / 20.0);
      }

      return text;
   }

   @Unique
   private void reconnect() {
      AutoReconnect autoReconnect = this.autoReconnect();
      if (autoReconnect != null && autoReconnect.getServerAddress() != null) {
         ConnectScreen.connect(new TitleScreen(), this.client, autoReconnect.getServerAddress(), autoReconnect.getServerInfo(), false, null);
      }
   }

   @Unique
   private void onReconnectPressed(ButtonWidget button) {
      this.reconnect();
   }
}
