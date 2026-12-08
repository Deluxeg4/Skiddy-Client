package dev.skiddy.hud;

import dev.skiddy.setting.PositionSetting;

public class HudElementPosition {
   public final String name;
   public final PositionSetting positionSetting;
   public float x;
   public float y;
   public float width;
   public float baseWidth;
   public String primaryText;
   public String secondaryText;
   public String tertiaryText;
   public boolean customPosition;
   public boolean visible;

   public HudElementPosition(String name, PositionSetting setting_4d) {
      this.name = name;
      this.positionSetting = setting_4d;
   }
}
