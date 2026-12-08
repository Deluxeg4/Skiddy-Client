package dev.skiddy.music.mp3;

public abstract class Obuffer {
   public static final int OBUFFERSIZE = 2304;
   public static final int MAXCHANNELS = 2;

   public abstract void append(int var1, short var2);

   public void appendSamples(int channel, float[] sample) {
      int index = 0;

      while (index < 32) {
         short value = this.clip(sample[index++]);
         this.append(channel, value);
      }
   }

   private final short clip(float sample) {
      return sample > 32767.0F ? 32767 : (sample < -32768.0F ? -32768 : (short)sample);
   }

   public abstract void write_buffer();

   public abstract void close();

   public abstract void clear_buffer();

   public abstract void set_stop_flag();
}
