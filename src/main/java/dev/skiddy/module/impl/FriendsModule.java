package dev.skiddy.module.impl;

import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.setting.StringListSetting;
import net.minecraft.entity.player.PlayerEntity;

public class FriendsModule extends Module {
   public StringListSetting friends;
   public BooleanSetting antiAttack;
   public BooleanSetting antiTriggerBot;
   public BooleanSetting greenHitbox;

   @Override
   public void init() {
      this.setModuleInfo(45, -1, ModuleCategory.CLIENT);
      StringListSetting nameList = new StringListSetting(185, new String[0]);
      this.friends = nameList.notShared();
      this.antiAttack = new BooleanSetting(177, true);
      this.antiTriggerBot = new BooleanSetting(77, true);
      this.greenHitbox = new BooleanSetting(0, true);
      this.setHidden(Boolean.TRUE);
      Setting[] settings = new Setting[]{this.friends, this.antiAttack, this.antiTriggerBot, this.greenHitbox};
      this.addSettings(settings);
      this.setKeybind(-1);
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.setEnabled(false);
   }

   public boolean isFriend(PlayerEntity player) {
      String name = player.getGameProfile().name();
      int i = 0;

      for (int count = this.friends.size(); i < count; i++) {
         boolean matches = name.equalsIgnoreCase(this.friends.get(i));
         if (matches) {
            return true;
         }
      }

      return false;
   }
}
