package dev.skiddy.music.radio;

import dev.skiddy.music.mp3.AudioDevice;
import dev.skiddy.music.mp3.Decoder;
import dev.skiddy.music.mp3.JavaLayerException;

public class RadioChannel implements AudioDevice {
   private final AudioDevice output;
   private float volume = 1.0F;

   public RadioChannel(AudioDevice output) {
      this.output = output;
   }

   public void setVolume(float volume) {
      this.volume = Math.max(0.0F, Math.min(1.0F, volume));
   }

   @Override
   public void open(Decoder format) throws JavaLayerException {
      this.output.open(format);
   }

   @Override
   public boolean isOpen() {
      return this.output.isOpen();
   }

   @Override
   public void write(short[] samples, int offset, int length) throws JavaLayerException {
      if (this.volume < 1.0F) {
         short[] scaled = new short[length];

         for (int i = 0; i < length; i++) {
            scaled[i] = (short)(samples[offset + i] * this.volume);
         }

         this.output.write(scaled, 0, length);
      } else {
         this.output.write(samples, offset, length);
      }
   }

   @Override
   public void close() {
      this.output.close();
   }

   @Override
   public void flush() {
      this.output.flush();
   }

   @Override
   public int getPosition() {
      return this.output.getPosition();
   }
}
