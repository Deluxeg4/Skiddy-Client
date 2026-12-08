package dev.skiddy.module.impl.support;

import net.minecraft.util.Identifier;

public class SkinTexture {
   public Identifier identifier;
   public boolean loaded;

   public SkinTexture(Identifier identifier) {
      this.identifier = identifier;
   }
}
