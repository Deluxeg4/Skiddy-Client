package dev.skiddy.module.impl;

import dev.skiddy.SkiddyClient;
import dev.skiddy.event.PacketSendEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.FakePayTrigger;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.KeybindSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.setting.StringSetting;
import dev.skiddy.util.KeyUtils;
import dev.skiddy.util.NumberUtil;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ChatCommandSignedC2SPacket;
import net.minecraft.network.packet.c2s.play.CommandExecutionC2SPacket;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;
import net.minecraft.util.Formatting;

public class FakePay extends Module {
   private EnumSetting<FakePayTrigger> trigger;
   private static final Style PLAIN = Style.EMPTY.withBold(false).withItalic(false).withUnderline(false).withStrikethrough(false).withObfuscated(false);
   private StringSetting player;
   private StringSetting amount;
   private KeybindSetting activateKey;
   private BooleanSetting fakeStatsCompat;
   private BooleanSetting actionBar;
   private boolean pressed;

   @Override
   public void init() {
      this.setModuleInfo(68, -1, ModuleCategory.DONUT);
      this.trigger = new EnumSetting<>(27, FakePayTrigger.Command, FakePayTrigger.class);
      this.player = new StringSetting(156, "");
      this.amount = new StringSetting(181, "1");
      this.activateKey = new KeybindSetting(98, -1, false);
      this.fakeStatsCompat = new BooleanSetting(81, false);
      this.actionBar = new BooleanSetting(59, true);
      this.player.setVisibility(this::isKeybindTrigger);
      this.amount.setVisibility(this::isKeybindTrigger);
      this.activateKey.setVisibility(this::isKeybindTrigger);
      this.addSettings(new Setting[]{this.trigger, this.player, this.amount, this.activateKey, this.fakeStatsCompat, this.actionBar});
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.player != null) {
         if (this.trigger.is(FakePayTrigger.Keybind)) {
            if (KeyUtils.isKeyDown(this.activateKey.getKey())) {
               if (!this.pressed) {
                  this.pressed = true;
                  this.sendFakePayment(this.player.getValue().trim(), this.amount.getValue().trim());
               }
            } else {
               this.pressed = false;
            }
         }
      }
   }

   @Subscribe
   public void onPacketSend(PacketSendEvent event) {
      if (this.client.player != null) {
         if (this.trigger.is(FakePayTrigger.Command)) {
            Packet<?> packet = event.packet;
            String command;
            if (packet instanceof CommandExecutionC2SPacket) {
               command = ((CommandExecutionC2SPacket)packet).command();
            } else {
               Packet<?> signedPacket = event.packet;
               if (!(signedPacket instanceof ChatCommandSignedC2SPacket)) {
                  return;
               }

               command = ((ChatCommandSignedC2SPacket)signedPacket).command();
            }

            String[] parts = command.trim().split("\\s+");
            String commandName = this.getDataString(" ");
            if (parts.length != 0 && parts[0].equalsIgnoreCase(commandName)) {
               event.cancel();
               if (parts.length < 3) {
                  this.client.player.sendMessage(Text.literal("Usage: /pay <player> <amount>").setStyle(PLAIN.withColor(Formatting.RED)), false);
               } else {
                  this.sendFakePayment(parts[1], parts[2]);
               }
            }
         }
      }
   }

   private void sendFakePayment(String target, String amountText) {
      if (!target.isEmpty()) {
         String amountUpper = amountText.toUpperCase();
         FakeStats fakeStats = (FakeStats)SkiddyClient.skiddyClient.getModuleManager().getModule(FakeStats.class);
         if (this.fakeStatsCompat.isValue() && fakeStats != null && fakeStats.isEnabled()) {
            double paid = NumberUtil.parseNumber(amountUpper);
            double balance = NumberUtil.parseNumber(fakeStats.getMoney());
            if (paid > 0.0 && balance > 0.0) {
               fakeStats.setMoney(this.abbreviate(Math.max(0.0, balance - paid)));
            }
         }

         MutableText message = Text.empty()
            .append(Text.literal("You paid " + target + " ").setStyle(PLAIN.withColor(Formatting.WHITE)))
            .append(Text.literal("$").setStyle(PLAIN.withColor(TextColor.fromRgb(65280))))
            .append(Text.literal(" " + amountUpper).setStyle(PLAIN.withColor(Formatting.WHITE)));
         this.client.player.sendMessage(message, false);
         if (this.actionBar.isValue()) {
            this.client.player.sendMessage(message, true);
         }

         this.client.getSoundManager().play(PositionedSoundInstance.ambient(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP));
      }
   }

   private String abbreviate(double value) {
      if (value >= 1.0E12) {
         double scaled = value / 1.0E12;
         return scaled == (long)scaled ? String.format("%dT", (long)scaled) : String.format("%.1fT", scaled);
      } else if (value >= 1.0E9) {
         double scaled = value / 1.0E9;
         return scaled == (long)scaled ? String.format("%dB", (long)scaled) : String.format("%.1fB", scaled);
      } else if (value >= 1000000.0) {
         double scaled = value / 1000000.0;
         return scaled == (long)scaled ? String.format("%dM", (long)scaled) : String.format("%.1fM", scaled);
      } else if (value >= 1000.0) {
         double scaled = value / 1000.0;
         return scaled == (long)scaled ? String.format("%dK", (long)scaled) : String.format("%.1fK", scaled);
      } else {
         return value == (long)value ? String.format("%d", (long)value) : String.format("%.1f", value);
      }
   }

   private boolean isKeybindTrigger() {
      return this.trigger.is(FakePayTrigger.Keybind);
   }
}
