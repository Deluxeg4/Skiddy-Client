package dev.skiddy.music.mp3;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Line;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.DataLine.Info;

public class JavaSoundAudioDevice extends AudioDeviceBase {
   private SourceDataLine source = null;
   private AudioFormat fmt = null;
   private byte[] byteBuf = new byte[4096];

   public void setMpi(AudioFormat audioFormat) {
      this.fmt = audioFormat;
   }

   public AudioFormat getAudioFormat() {
      if (this.fmt == null) {
         Decoder decoder = this.getDecoder();
         this.fmt = new AudioFormat(decoder.getOutputFrequency(), 16, decoder.getOutputChannels(), true, false);
      }

      return this.fmt;
   }

   public Info getSourceLineInfo() {
      AudioFormat audioFormat = this.getAudioFormat();
      return new Info(SourceDataLine.class, audioFormat);
   }

   public void open(AudioFormat audioFormat) throws JavaLayerException {
      if (!this.isOpen()) {
         this.setMpi(audioFormat);
         this.openImpl();
         this.setOpen(true);
      }
   }

   @Override
   public void openImpl() throws JavaLayerException {
   }

   public void createSource() throws JavaLayerException {
      Throwable throwable = null;

      try {
         Line line = AudioSystem.getLine(this.getSourceLineInfo());
         if (line instanceof SourceDataLine) {
            this.source = (SourceDataLine)line;
            this.source.open(this.fmt);
            this.source.start();
         }
      } catch (RuntimeException var3) {
      } catch (LinkageError var4) {
      } catch (LineUnavailableException var5) {
      }

      if (this.source == null) {
         throw new JavaLayerException("cannot obtain source audio line", throwable);
      }
   }

   public int millisecondsToBytes(AudioFormat audioFormat, int time) {
      return (int)(time * (audioFormat.getSampleRate() * audioFormat.getChannels() * audioFormat.getSampleSizeInBits()) / 8000.0);
   }

   @Override
   public void closeImpl() {
      if (this.source != null) {
         this.source.close();
      }
   }

   @Override
   public void writeImpl(short[] samples, int offs, int len) throws JavaLayerException {
      if (this.source == null) {
         this.createSource();
      }

      byte[] bytes = this.toByteArray(samples, offs, len);
      this.source.write(bytes, 0, len * 2);
   }

   public byte[] getByteArray(int length) {
      if (this.byteBuf.length < length) {
         this.byteBuf = new byte[length + 1024];
      }

      return this.byteBuf;
   }

   public byte[] toByteArray(short[] samples, int offs, int len) {
      byte[] bytes = this.getByteArray(len * 2);
      int index = 0;

      while (len-- > 0) {
         short sample = samples[offs++];
         bytes[index++] = (byte)sample;
         bytes[index++] = (byte)(sample >>> 8);
      }

      return bytes;
   }

   @Override
   public void flushImpl() {
      if (this.source != null) {
         this.source.drain();
      }
   }

   @Override
   public int getPosition() {
      int pos = 0;
      if (this.source != null) {
         pos = (int)(this.source.getMicrosecondPosition() / 1000L);
      }

      return pos;
   }

   public void test() throws JavaLayerException {
      try {
         this.open(new AudioFormat(22050.0F, 16, 1, true, false));
         short[] silence = new short[2205];
         this.write(silence, 0, silence.length);
         this.flush();
         this.close();
      } catch (RuntimeException exception) {
         throw new JavaLayerException("Device test failed: " + exception);
      }
   }
}
