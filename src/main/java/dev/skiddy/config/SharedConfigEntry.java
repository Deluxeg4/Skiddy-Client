package dev.skiddy.config;

public record SharedConfigEntry(ConfigProfile configProfile, String date, String initial, String description, String likesText, boolean liked) {
   public ConfigProfile getConfigProfile() {
      return this.configProfile;
   }
}
