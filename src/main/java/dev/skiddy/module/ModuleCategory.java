package dev.skiddy.module;

public enum ModuleCategory {
   COMBAT("Combat", "swords"),
   MISC("Misc", "misc"),
   DONUT("Donut", "donut"),
   BASEFINDING("Basehunting", "basefinder"),
   RENDER("Render", "render"),
   CLIENT("Client", "client");

   public String displayName;
   public String iconName;

   ModuleCategory(String displayName, String iconName) {
      this.displayName = displayName;
      this.iconName = iconName;
   }

   @Override
   public String toString() {
      return this.displayName;
   }
}
