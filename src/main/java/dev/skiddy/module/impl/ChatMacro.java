package dev.skiddy.module.impl;

import dev.skiddy.event.KeyInputEvent;
import dev.skiddy.event.MouseButtonEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.gui.ClickGuiScreen;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.SkiddyScreen;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.ChatMacroEntry;
import dev.skiddy.setting.ChatMacroSetting;
import dev.skiddy.setting.Setting;
import net.minecraft.client.gui.screen.ChatScreen;

public class ChatMacro extends Module {
   public ChatMacroSetting macros;
   public BooleanSetting workInGuis;

   @Override
   public void init() {
      this.setModuleInfo(106, -1, ModuleCategory.CLIENT);
      ChatMacroSetting macroSetting = new ChatMacroSetting();
      this.macros = macroSetting.excludeFromSharing();
      this.workInGuis = new BooleanSetting(114, false);
      Setting[] settings = new Setting[]{this.macros, this.workInGuis};
      this.addSettings(settings);
   }

   @Subscribe
   public void onKeyInput(KeyInputEvent event) {
      if (this.client.player != null) {
         if (!(this.client.currentScreen instanceof ChatScreen)) {
            if (!(this.client.currentScreen instanceof SkiddyScreen)) {
               if (!(this.client.currentScreen instanceof ClickGuiScreen)) {
                  if (this.workInGuis.isValue() || this.client.currentScreen == null) {
                     if (event.action == 1) {
                        for (ChatMacroEntry macro : this.macros.getEntries()) {
                           if (macro.key == event.input.key() && macro.key != -1) {
                              this.sendMessage(macro.message);
                              return;
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @Subscribe
   public void onMouseButton(MouseButtonEvent event) {
      if (this.client.player != null) {
         if (!(this.client.currentScreen instanceof ChatScreen)) {
            if (!(this.client.currentScreen instanceof SkiddyScreen)) {
               if (!(this.client.currentScreen instanceof ClickGuiScreen)) {
                  if (this.workInGuis.isValue() || this.client.currentScreen == null) {
                     if (event.action == 1) {
                        for (ChatMacroEntry macro : this.macros.getEntries()) {
                           if (macro.key == event.click.button() && macro.key != -1) {
                              this.sendMessage(macro.message);
                              return;
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void sendMessage(String message) {
      if (message != null && !message.isEmpty()) {
         if (message.startsWith("/")) {
            this.client.getNetworkHandler().sendChatCommand(message.substring(1));
         } else {
            this.client.getNetworkHandler().sendChatMessage(message);
         }
      }
   }
}
