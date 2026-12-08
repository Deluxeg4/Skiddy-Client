package dev.skiddy.config;

public record SharedConfig(int id, String name, String description, int likes, boolean likedByMe, String icon) {
   public SharedConfig(int id, String name, String description, int likes, boolean likedByMe) {
      this(id, name, description, likes, likedByMe, "");
   }
}
