package dev.skiddy.module.impl.mode;

public enum TunnelDirection {
   north,
   south,
   east,
   west,
   northeast,
   northwest,
   southeast,
   southwest;

   public TunnelDirection left() {
      return switch (this) {
         case north -> west;
         case south -> east;
         case east -> north;
         case west -> south;
         case northeast -> northwest;
         case northwest -> southwest;
         case southeast -> northeast;
         case southwest -> southeast;
      };
   }

   public TunnelDirection right() {
      return switch (this) {
         case north -> east;
         case south -> west;
         case east -> south;
         case west -> north;
         case northeast -> southeast;
         case northwest -> northeast;
         case southeast -> southwest;
         case southwest -> northwest;
      };
   }
}
