package dev.skiddy.module.impl;

import dev.skiddy.discord.discordipc.DiscordIPC;
import dev.skiddy.discord.discordipc.RichPresence;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.Setting;

public class DiscordPresence extends Module {
   private static final String LARGE_IMAGE_KEY = "skiddy_logo";
   private static final RichPresence presence = new RichPresence();
   private BooleanSetting showServer;

   @Override
   public void init() {
      this.setModuleInfo(0, -1, ModuleCategory.CLIENT);
      this.showServer = new BooleanSetting(242, true);
      Setting[] settings = new Setting[]{this.showServer};
      this.addSettings(settings);
      this.setKeybind(-1);
   }

   @Override
   public void onEnable() {
      super.onEnable();
      DiscordIPC.start(null);
      long startSeconds = System.currentTimeMillis() / 1000L;
      presence.setStart(startSeconds);
      presence.setLargeImage("skiddy_logo", "Skiddy Client [1.21.11]");
      presence.setFirstButton("Discord", "https://discord.gg/YOUR_INVITE");
      presence.setSecondButton("Website", "https://example.com/");
      System.out.println("Discord RPC JSON: " + presence.toJson().toString());
   }

   @Override
   public void onDisable() {
      super.onDisable();
      DiscordIPC.stop();
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      try {
         if (this.client.player == null || this.client.world == null) {
            presence.setDetails("In Menu");
            presence.setState("Idle");
            DiscordIPC.setActivity(presence);
            return;
         }

         String state = this.clientName();
         presence.setDetails(state);
         DiscordIPC.setActivity(presence);
      } catch (Exception var3) {
      }
   }

   private String clientName() {
      return "SKIDDY+";
   }
}
