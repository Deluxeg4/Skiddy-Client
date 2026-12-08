package dev.skiddy.music.mp3;

import java.io.InputStream;

public class Player {
   private int frame = 0;
   private Bitstream bitstream;
   private Decoder decoder;
   private AudioDevice audioDevice;
   private boolean closed = false;
   private boolean complete = false;
   private int lastPosition = 0;

   public Player(InputStream inputStream) throws JavaLayerException {
      this(inputStream, null);
   }

   public Player(InputStream inputStream, AudioDevice audioDevice) throws JavaLayerException {
      this.bitstream = new Bitstream(inputStream);
      this.decoder = new Decoder();
      if (audioDevice != null) {
         this.audioDevice = audioDevice;
      } else {
         FactoryRegistry systemRegistry = FactoryRegistry.systemRegistry();
         this.audioDevice = systemRegistry.createAudioDevice();
      }

      this.audioDevice.open(this.decoder);
   }

   public void play() throws JavaLayerException {
      this.play(Integer.MAX_VALUE);
   }

   public boolean play(int frames) throws JavaLayerException {
      boolean ret = true;

      while (frames-- > 0 && ret) {
         ret = this.decodeFrame();
      }

      if (!ret) {
         AudioDevice interface_1I = this.audioDevice;
         if (this.audioDevice != null) {
            interface_1I.flush();
            synchronized (this) {
               this.complete = !this.closed;
               this.close();
            }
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

   public synchronized boolean isComplete() {
      return this.complete;
   }

   public int getPosition() {
      int position = this.lastPosition;
      AudioDevice interface_1I = this.audioDevice;
      if (interface_1I != null) {
         position = interface_1I.getPosition();
      }

      return position;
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
}
