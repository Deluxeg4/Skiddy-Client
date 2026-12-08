package dev.skiddy.render.icon;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registry;

public class RegistryIconSource<T> implements IconSource<T> {
   private final Registry<T> registry;
   private final Supplier<List<T>> supplier;
   private final Function<T, String> nameFunction;
   private final Function<T, ItemStack> iconFunction;
   private List<T> entries;

   public RegistryIconSource(Registry<T> registry, Supplier<List<T>> supplier, Function<T, String> nameFunction, Function<T, ItemStack> iconFunction) {
      this.registry = registry;
      this.supplier = supplier;
      this.nameFunction = nameFunction;
      this.iconFunction = iconFunction;
   }

   @Override
   public List<T> getEntries() {
      if (this.entries == null) {
         this.entries = this.supplier.get();
      }

      return this.entries;
   }

   @Override
   public String getName(T entry) {
      return this.nameFunction.apply(entry);
   }

   @Override
   public ItemStack getIcon(T entry) {
      return this.iconFunction.apply(entry);
   }

   @Override
   public String getId(T entry) {
      return this.registry.getId(entry).toString();
   }
}
