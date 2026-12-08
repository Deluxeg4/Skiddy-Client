package dev.skiddy.music.mp3;

public abstract class AudioDeviceBase implements AudioDevice {
   private boolean open = false;
   private Decoder decoder = null;

   @Override
   public synchronized void open(Decoder decoder) throws JavaLayerException {
      if (!this.isOpen()) {
         this.decoder = decoder;
         this.openImpl();
         this.setOpen(true);
      }
   }

   public void openImpl() throws JavaLayerException {
   }

   public void setOpen(boolean open) {
      this.open = open;
   }

   @Override
   public synchronized boolean isOpen() {
      return this.open;
   }

   @Override
   public synchronized void close() {
      if (this.isOpen()) {
         this.closeImpl();
         this.setOpen(false);
         this.decoder = null;
      }
   }

   public void closeImpl() {
   }

   @Override
   public void write(short[] samples, int offs, int len) throws JavaLayerException {
      if (this.isOpen()) {
         this.writeImpl(samples, offs, len);
      }
   }

   public void writeImpl(short[] samples, int offs, int len) throws JavaLayerException {
   }

   @Override
   public void flush() {
      if (this.isOpen()) {
         this.flushImpl();
      }
   }

   public void flushImpl() {
   }

   public Decoder getDecoder() {
      return this.decoder;
   }
}
