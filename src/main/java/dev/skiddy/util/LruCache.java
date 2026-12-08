package dev.skiddy.util;

import dev.skiddy.module.impl.TunnelBaseFinder;
import java.util.LinkedHashMap;
import java.util.Map.Entry;

public class LruCache<K, V> extends LinkedHashMap<K, V> {
   public final TunnelBaseFinder finder;

   public LruCache(TunnelBaseFinder finder, float loadFactor, boolean accessOrder) {
      super(16, loadFactor, accessOrder);
      this.finder = finder;
   }

   @Override
   public boolean removeEldestEntry(Entry<K, V> eldest) {
      return this.size() > 10000;
   }
}
