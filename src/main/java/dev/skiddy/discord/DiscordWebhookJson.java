package dev.skiddy.discord;

import java.lang.reflect.Array;
import java.util.HashMap;
import java.util.Set;
import java.util.Map.Entry;

public class DiscordWebhookJson {
   private final HashMap<String, Object> map = new HashMap<>();

   public DiscordWebhookJson(DiscordWebhook webhook) {
   }

   public void put(String key, Object value) {
      if (value != null) {
         this.map.put(key, value);
      }
   }

   @Override
   public String toString() {
      StringBuilder builder = new StringBuilder();
      Set<Entry<String, Object>> entries = this.map.entrySet();
      builder.append("{");
      int count = 0;

      for (Entry<String, Object> entry : entries) {
         Object value = entry.getValue();
         builder.append(this.wrapString(entry.getKey())).append(":");
         if (value instanceof String) {
            builder.append(this.wrapString(String.valueOf(value)));
         } else if (value instanceof Integer) {
            builder.append(Integer.valueOf(String.valueOf(value)));
         } else if (value instanceof Boolean) {
            builder.append(value);
         } else if (value instanceof DiscordWebhookJson) {
            builder.append(value);
         } else if (value.getClass().isArray()) {
            builder.append("[");
            int length = Array.getLength(value);

            for (int i = 0; i < length; i++) {
               builder.append(Array.get(value, i).toString()).append(i != length - 1 ? "," : "");
            }

            builder.append("]");
         }

         count++;
         builder.append(count == entries.size() ? "}" : ",");
      }

      return builder.toString();
   }

   private String wrapString(String text) {
      return "\"" + text + "\"";
   }
}
