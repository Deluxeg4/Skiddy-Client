package dev.skiddy.loader;

import com.google.gson.JsonObject;

public final class Branding {
   private Branding() {
   }

   public static JsonObject presence(JsonObject jsonObject) {
      return jsonObject;
   }

   public static String watermark(String text) {
      return text;
   }
}
