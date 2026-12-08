package dev.skiddy.module.impl.mode;

public enum RadioStation {
   CMRadio("CM Radio"),
   BaseRadio("Base Radio"),
   My105DJRadio("My105 DJ Radio"),
   My105TodaysBestMusic("My105 Today's Best Music"),
   My105Chill("My105 Chill"),
   My105AllTheHits("My105 All The Hits"),
   ILRadio("IL Radio"),
   IL2Dance("IL 2 Dance"),
   ILHipHop("IL Hip Hop"),
   ILHitHistory("IL Hit History"),
   ILTheSun("IL The Sun"),
   ILTheGreatestHits("IL The Greatest Hits"),
   ILChillHop("IL Chill Hop"),
   ILHipHophistory("IL Hip Hop History");

   private final String label;

   RadioStation(String label) {
      this.label = label;
   }

   @Override
   public String toString() {
      return this.label;
   }
}
