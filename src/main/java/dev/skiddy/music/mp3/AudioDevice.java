package dev.skiddy.music.mp3;

public interface AudioDevice {
   void open(Decoder var1) throws JavaLayerException;

   boolean isOpen();

   void write(short[] var1, int var2, int var3) throws JavaLayerException;

   void close();

   void flush();

   int getPosition();
}
