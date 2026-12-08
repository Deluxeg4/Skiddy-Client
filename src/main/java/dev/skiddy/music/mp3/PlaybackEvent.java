package dev.skiddy.music.mp3;

public class PlaybackEvent {
   public static int STOPPED = 1;
   public static int STARTED = 2;
   private AdvancedPlayer advancedPlayer;
   private int frame;
   private int id;

   public PlaybackEvent(AdvancedPlayer advancedPlayer, int id, int frame) {
      this.id = id;
      this.advancedPlayer = advancedPlayer;
      this.frame = frame;
   }

   public int getId() {
      return this.id;
   }

   public void setId(int id) {
      this.id = id;
   }

   public int getFrame() {
      return this.frame;
   }

   public void setFrame(int frame) {
      this.frame = frame;
   }

   public AdvancedPlayer getAdvancedPlayer() {
      return this.advancedPlayer;
   }

   public void setAdvancedPlayer(AdvancedPlayer advancedPlayer) {
      this.advancedPlayer = advancedPlayer;
   }
}
