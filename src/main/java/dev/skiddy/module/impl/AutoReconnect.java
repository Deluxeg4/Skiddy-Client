package dev.skiddy.module.impl;

import dev.skiddy.event.ServerConnectEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldJoinEvent;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.setting.StringSetting;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;

public class AutoReconnect extends Module {
   private NumberSetting delay;
   private BooleanSetting hideButtons;
   private BooleanSetting sendOnJoin;
   private StringSetting joinCommand;
   private ServerAddress serverAddress;
   private ServerInfo serverInfo;
   private int joinCommandCountdown = -1;
   private static final String DEFAULT_JOIN_COMMAND = "/home 1";

   @Override
   public void init() {
      this.setModuleInfo(205, -1, ModuleCategory.MISC);
      this.delay = new NumberSetting(149, 3.5, 60.0, 0.0, 0.1);
      this.hideButtons = new BooleanSetting(148, false);
      this.sendOnJoin = new BooleanSetting(133, false);
      this.sendOnJoin.excludeFromSharing();
      StringSetting joinCommandSetting = new StringSetting(110, "/home 1");
      this.joinCommand = joinCommandSetting.withoutSharing();
      this.joinCommand.setVisibility(this.sendOnJoin::isValue);
      Setting[] settings = new Setting[]{this.delay, this.hideButtons, this.sendOnJoin, this.joinCommand};
      this.addSettings(settings);
   }

   public double getDelay() {
      return this.delay.getValue();
   }

   public boolean hidesButtons() {
      return this.hideButtons.isValue();
   }

   @Subscribe
   public void onServerConnect(ServerConnectEvent event) {
      this.serverAddress = event.address();
      this.serverInfo = event.info();
   }

   @Subscribe
   public void onWorldJoin(WorldJoinEvent event) {
      if (this.sendOnJoin.isValue()) {
         if (!this.joinCommand.getValue().isEmpty()) {
            this.joinCommandCountdown = 20;
         }
      }
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.joinCommandCountdown >= 0) {
         if (this.joinCommandCountdown > 0) {
            this.joinCommandCountdown--;
         } else {
            this.joinCommandCountdown = -1;
            String command = this.joinCommand.getValue();
            if (this.client.player != null) {
               if (!command.isEmpty()) {
                  if (command.startsWith("/")) {
                     this.client.player.networkHandler.sendChatCommand(command.substring(1));
                  } else {
                     this.client.player.networkHandler.sendChatMessage(command);
                  }
               }
            }
         }
      }
   }

   public ServerAddress getServerAddress() {
      return this.serverAddress;
   }

   public ServerInfo getServerInfo() {
      return this.serverInfo;
   }
}
