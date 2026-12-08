package dev.skiddy.config;

public record ConfigProfile(int id, String name, long updatedAt, String icon) {
   public ConfigProfile(int id, String name, long updatedAt) {
      this(id, name, updatedAt, "");
   }
}
