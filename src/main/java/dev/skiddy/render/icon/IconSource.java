package dev.skiddy.render.icon;

import java.util.List;
import net.minecraft.item.ItemStack;

public interface IconSource<T> {
   List<T> getEntries();

   String getName(T var1);

   ItemStack getIcon(T var1);

   String getId(T var1);
}
