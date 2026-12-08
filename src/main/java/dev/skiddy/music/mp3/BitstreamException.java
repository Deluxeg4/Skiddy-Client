package dev.skiddy.music.mp3;

public class BitstreamException extends JavaLayerException implements BitstreamErrors {
   private int errorcode = 256;

   public BitstreamException(String message, Throwable throwable) {
      super(message, throwable);
   }

   public BitstreamException(int errorcode, Throwable throwable) {
      this(getErrorString(errorcode), throwable);
      this.errorcode = errorcode;
   }

   public int getErrorCode() {
      return this.errorcode;
   }

   public static String getErrorString(int errorcode) {
      return "Bitstream errorcode " + Integer.toHexString(errorcode);
   }
}
