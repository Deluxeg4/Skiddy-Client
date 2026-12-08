package dev.skiddy.gui.setting;

import dev.skiddy.gui.ModuleWidget;
import dev.skiddy.setting.Setting;

@FunctionalInterface
public interface SettingWidgetFactory {
   SettingWidget create(ModuleWidget var1, Setting var2, int var3);
}
