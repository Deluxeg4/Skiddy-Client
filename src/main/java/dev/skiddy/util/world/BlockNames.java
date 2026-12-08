package dev.skiddy.util.world;

public class BlockNames {
   private BlockNames() {
   }

   public static String displayName(String id) {
      String path = id.contains(":") ? id.substring(id.indexOf(58) + 1) : id;
      StringBuilder name = new StringBuilder();

      for (String word : path.split("_")) {
         if (!word.isEmpty()) {
            if (!name.isEmpty()) {
               name.append(' ');
            }

            name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
         }
      }

      return name.toString();
   }
}
