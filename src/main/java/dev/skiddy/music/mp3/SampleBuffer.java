package dev.skiddy.music.mp3;

public class SampleBuffer extends Obuffer {
   private short[] buffer = new short[2304];
   private int[] bufferp = new int[2];
   private int channels;
   private int frequency;

   public SampleBuffer(int frequency, int channels) {
      this.channels = channels;
      this.frequency = frequency;

      for (int i = 0; i < channels; i++) {
         this.bufferp[i] = (short)i;
      }
   }

   public int getChannelCount() {
      return this.channels;
   }

   public int getSampleFrequency() {
      return this.frequency;
   }

   public short[] getBuffer() {
      return this.buffer;
   }

   public int getBufferLength() {
      return this.bufferp[0];
   }

   @Override
   public void append(int channel, short value) {
      this.buffer[this.bufferp[channel]] = value;
      this.bufferp[channel] = this.bufferp[channel] + this.channels;
   }

   @Override
   public void appendSamples(int channel, float[] samples) {
      int pos = this.bufferp[channel];

      for (int index = 0; index < 32; pos += this.channels) {
         float sample;
         float clipped = (sample = samples[index++]) > 32767.0F ? 32767.0F : (sample < -32767.0F ? -32767.0F : sample);
         short value;
         this.buffer[pos] = value = (short)clipped;
      }

      this.bufferp[channel] = pos;
   }

   @Override
   public void write_buffer() {
   }

   @Override
   public void close() {
   }

   @Override
   public void clear_buffer() {
      for (int i = 0; i < this.channels; i++) {
         this.bufferp[i] = (short)i;
      }
   }

   @Override
   public void set_stop_flag() {
   }
}
