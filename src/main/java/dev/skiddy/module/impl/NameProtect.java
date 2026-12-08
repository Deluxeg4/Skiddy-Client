package dev.skiddy.module.impl;

import dev.skiddy.SkiddyClient;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.setting.StringSetting;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;

public class NameProtect extends Module {
   private static NameProtect nameProtect;
   private static boolean applied;
   private static String realName = "";
   private static String fakeNameValue = "";
   private StringSetting fakeName;
   private BooleanSetting hideOthersNames;
   private static final String DEFAULT_NAME = "Player";

   @Override
   public void init() {
      nameProtect = this;
      this.setModuleInfo(41, -1, ModuleCategory.MISC);
      this.fakeName = new StringSetting(76, "Player");
      this.hideOthersNames = new BooleanSetting(78, false);
      Setting[] settings = new Setting[]{this.fakeName, this.hideOthersNames};
      this.addSettings(settings);
   }

   public String getFakeName() {
      return this.fakeName.getValue();
   }

   public boolean hideOthers() {
      return this.hideOthersNames.isValue();
   }

   public static String replace(String text) {
      return text;
   }

   public static void update() {
      applied = false;
      if (nameProtect != null && nameProtect.isEnabled()) {
         String username = SkiddyClient.minecraftClient.getSession().getUsername();
         if (username != null) {
            if (!username.isEmpty()) {
               realName = username;
               fakeNameValue = nameProtect.getFakeName();
               applied = true;
            }
         }
      }
   }

   public static void hideName(PlayerEntityRenderState state, boolean skip) {
      if (!skip) {
         NameProtect instance = nameProtect;
         if (instance != null) {
            if (instance.isEnabled()) {
               if (instance.hideOthers()) {
                  state.playerName = null;
                  state.displayName = null;
               }
            }
         }
      }
   }
}
