package dev.skiddy.module.impl;

import dev.skiddy.SkiddyClient;
import dev.skiddy.discord.DiscordWebhook;
import dev.skiddy.discord.WebhookEmbed;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.setting.StringSetting;
import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.common.DisconnectS2CPacket;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public class AutoLog extends Module {
   private NumberSetting playerDistance;
   private StringSetting webhook;
   private BooleanSetting ignoreFriends;
   private int delayTicks;
   private FriendsModule friendsModule;

   @Override
   public void init() {
      this.setModuleInfo(37, -1, ModuleCategory.MISC);
      this.playerDistance = new NumberSetting(136, 5.0, 360.0, 50.0, 1.0);
      StringSetting webhookSetting = new StringSetting(220, "");
      this.webhook = webhookSetting.withoutSharing();
      this.ignoreFriends = new BooleanSetting(178, true);
      Setting[] settings = new Setting[]{this.ignoreFriends, this.playerDistance, this.webhook};
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      this.friendsModule = (FriendsModule)SkiddyClient.skiddyClient.moduleManager.getModule(FriendsModule.class);
      super.onEnable();
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.player != null && this.client.world != null) {
         if (this.delayTicks > 0) {
            this.delayTicks--;
         } else {
            Vec3d ownPos = this.client.player.getEntityPos();

            for (PlayerEntity other : this.client.world.getPlayers()) {
               if (other != this.client.player && (!this.ignoreFriends.isValue() || !this.friendsModule.isFriend(other))) {
                  double distance = ownPos.distanceTo(other.getEntityPos());
                  if (!(distance > this.playerDistance.getValue())) {
                     String name = other.getName().getString();
                     MutableText reason = Text.literal("[Skiddy AutoLog] Player " + name + " is close to you");
                     this.client.player.networkHandler.onDisconnect(new DisconnectS2CPacket(reason));
                     this.delayTicks = 10;
                     String webhookUrl = this.webhook.getValue();
                     if (!webhookUrl.isEmpty()) {
                        BlockPos pos = other.getBlockPos();
                        String avatarUrl = "https://render.crafty.gg/3d/bust/" + other.getUuidAsString() + "?format=webp";
                        DiscordWebhook hook = new DiscordWebhook(webhookUrl);
                        hook.setUsername("AutoLog Detector");
                        WebhookEmbed embed = new WebhookEmbed();
                        embed.setTitle("Player Detected");
                        embed.setColor(Color.WHITE);
                        embed.setThumbnail(avatarUrl);
                        embed.addField("Player Name", name, true);
                        embed.addField("Distance", String.format("%.1f blocks", distance), true);
                        embed.addField("Coordinates", "X: " + pos.getX() + ", Y: " + pos.getY() + ", Z: " + pos.getZ(), false);
                        hook.addEmbed(embed);
                        CompletableFuture.runAsync(() -> send(hook));
                        return;
                     }
                  }
               }
            }
         }
      }
   }

   private static void send(DiscordWebhook hook) {
      try {
         hook.execute();
      } catch (IOException var2) {
      }
   }
}
