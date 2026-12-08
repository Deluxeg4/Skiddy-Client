package dev.skiddy.music.mp3;

import java.io.InputStream;

public class AdvancedPlayer {
   private Bitstream bitstream;
   private Decoder decoder;
   private AudioDevice audioDevice;
   private boolean closed = false;
   private boolean complete = false;
   private int lastPosition = 0;
   private PlaybackListener playbackListener;

   public AdvancedPlayer(InputStream inputStream) throws JavaLayerException {
      this(inputStream, null);
   }

   public AdvancedPlayer(InputStream inputStream, AudioDevice audioDevice) throws JavaLayerException {
      this.bitstream = new Bitstream(inputStream);
      this.audioDevice = audioDevice != null ? audioDevice : FactoryRegistry.systemRegistry().createAudioDevice();
      this.decoder = new Decoder();
      this.audioDevice.open(this.decoder);
   }

   public void play() throws JavaLayerException {
      this.play(Integer.MAX_VALUE);
   }

   public boolean play(int frames) throws JavaLayerException {
      boolean ret = true;
      if (this.playbackListener != null) {
         this.playbackListener.playbackStarted(this.createEvent(2));
      }

      while (frames-- > 0 && ret) {
         ret = this.decodeFrame();
      }

      AudioDevice interface_1I = this.audioDevice;
      if (interface_1I != null) {
         interface_1I.flush();
         synchronized (this) {
            this.complete = !this.closed;
            this.close();
         }

         if (this.playbackListener != null) {
            this.playbackListener.playbackFinished(this.createEvent(interface_1I, 1));
         }
      }

      return ret;
   }

   public synchronized void close() {
      AudioDevice interface_1I = this.audioDevice;
      if (interface_1I != null) {
         this.closed = true;
         this.audioDevice = null;
         interface_1I.close();
         this.lastPosition = interface_1I.getPosition();

         try {
            this.bitstream.close();
         } catch (BitstreamException var3) {
         }
      }
   }

   public boolean decodeFrame() throws JavaLayerException {
      try {
         if (this.audioDevice == null) {
            return false;
         }

         Header header = this.bitstream.readFrame();
         if (header == null) {
            return false;
         }

         SampleBuffer sampleBuffer = (SampleBuffer)this.decoder.decodeFrame(header, this.bitstream);
         synchronized (this) {
            AudioDevice interface_1I = this.audioDevice;
            if (interface_1I != null) {
               interface_1I.write(sampleBuffer.getBuffer(), 0, sampleBuffer.getBufferLength());
            }
         }

         this.bitstream.closeFrame();
         return true;
      } catch (RuntimeException exception) {
         throw new JavaLayerException("Exception decoding audio frame", exception);
      }
   }

   public boolean skipFrame() throws JavaLayerException {
      if (this.bitstream.readFrame() == null) {
         return false;
      }

      this.bitstream.closeFrame();
      return true;
   }

   public boolean play(int start, int end) throws JavaLayerException {
      boolean skipFrame = true;
      int offset = start;

      while (offset-- > 0 && skipFrame) {
         skipFrame = this.skipFrame();
      }

      return this.play(end - start);
   }

   private PlaybackEvent createEvent(int id) {
      return this.createEvent(this.audioDevice, id);
   }

   private PlaybackEvent createEvent(AudioDevice audioDevice, int id) {
      return new PlaybackEvent(this, id, audioDevice.getPosition());
   }

   public void setPlaybackListener(PlaybackListener playbackListener) {
      this.playbackListener = playbackListener;
   }

   public PlaybackListener getPlaybackListener() {
      return this.playbackListener;
   }

   public void stop() {
      this.playbackListener.playbackFinished(this.createEvent(1));
      this.close();
   }
}
