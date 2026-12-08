package dev.skiddy.module.impl.support;

import net.minecraft.util.Identifier;

public class AdminEntry {
   public final String name;
   public final boolean online;
   public final String status;
   public final Identifier identifier;
   public float nameWidth;
   public float statusWidth;

   public AdminEntry(String name, boolean online, String status, Identifier identifier) {
      this.name = name;
      this.online = online;
      this.status = status;
      this.identifier = identifier;
   }
}
