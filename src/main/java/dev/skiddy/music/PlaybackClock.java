package dev.skiddy.music;

public class PlaybackClock {
   private double position;
   private double speed = 1.0;
   private long sampledAt;
   private long duration;
   private boolean playing;

   public void reset() {
      this.position = 0.0;
      this.sampledAt = 0L;
      this.duration = 0L;
      this.speed = 1.0;
      this.playing = false;
   }

   public void update(long position, long duration, boolean playing, double speed, long elapsed, long sampledAt) {
      this.duration = Math.max(0L, duration);
      this.speed = Double.isFinite(speed) && speed >= 0.0 && speed <= 8.0 ? speed : 1.0;
      this.playing = playing;
      this.position = this.clamp(Math.max(0L, position) + (playing ? Math.max(0L, elapsed) * this.speed : 0.0));
      this.sampledAt = sampledAt;
   }

   public long positionAt(long now) {
      return (long)this.clamp(this.position + (this.playing ? Math.max(0L, now - this.sampledAt) / 1000000.0 * this.speed : 0.0));
   }

   private double clamp(double position) {
      return Math.max(0.0, this.duration > 0L ? Math.min(position, this.duration) : position);
   }
}
