package dev.skiddy.module.impl;

import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.ProxyType;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.setting.StringSetting;

public class Proxy extends Module {
   private static Proxy instance;
   public StringSetting host;
   public StringSetting port;
   public EnumSetting<ProxyType> type;
   public StringSetting username;
   public StringSetting password;

   @Override
   public void init() {
      this.setModuleInfo(14, -1, ModuleCategory.CLIENT);
      this.host = new StringSetting(111, "").withoutSharing();
      this.port = new StringSetting(180, "1080").withoutSharing();
      this.type = new EnumSetting<>(46, ProxyType.SOCKS5, ProxyType.class);
      this.username = new StringSetting(145, "").withoutSharing();
      this.password = new StringSetting(207, "").withoutSharing();
      instance = this;
      this.password.setVisibility(this::isSocks5);
      this.addSettings(new Setting[]{this.host, this.port, this.type, this.username, this.password});
   }

   public static Proxy getInstance() {
      return instance;
   }

   @Override
   public void onEnable() {
      if (this.host.getValue().isBlank()) {
         this.disableWithMessage("Enter a proxy host before enabling.");
      }
   }

   private boolean isSocks5() {
      return this.type.is(ProxyType.SOCKS5);
   }
}
