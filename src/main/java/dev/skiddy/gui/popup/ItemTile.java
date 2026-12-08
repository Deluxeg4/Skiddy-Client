package dev.skiddy.gui.popup;

public class ItemTile<T> {
   public final T value;
   public final String tileId;
   public final String swatchId;
   private String displayName;
   public String firstLine;
   public String secondLine;
   public int layoutVersion;
   public final ItemPickerScreen<T> screen;

   public ItemTile(ItemPickerScreen<T> screen, T value, int index) {
      this.screen = screen;
      this.layoutVersion = -1;
      this.value = value;
      this.tileId = "tile:" + index;
      this.swatchId = "swatch:" + index;
   }

   public String getDisplayName() {
      if (this.displayName == null) {
         this.displayName = this.screen.items.getName(this.value);
      }

      return this.displayName;
   }
}
