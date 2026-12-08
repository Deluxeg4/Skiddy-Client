package dev.skiddy.module.impl.mode;

public enum FontChoice {
   Minecraft("Minecraft", null),
   Skiddy("Skiddy", "font"),
   Inter("Inter", "inter"),
   OpenSans("Open Sans", "opensans"),
   Ubuntu("Ubuntu", "ubuntu"),
   Lato("Lato", "lato");

   public final String fontName;
   private final String displayName;

   FontChoice(String displayName, String fontName) {
      this.displayName = displayName;
      this.fontName = fontName;
   }

   @Override
   public String toString() {
      return this.displayName;
   }
}
