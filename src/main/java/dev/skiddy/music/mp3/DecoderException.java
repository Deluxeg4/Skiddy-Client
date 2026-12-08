package dev.skiddy.music.mp3;

public class DecoderException extends JavaLayerException implements DecoderErrors {
   private int errorcode = 512;

   public DecoderException(String message, Throwable throwable) {
      super(message, throwable);
   }

   public DecoderException(int errorcode, Throwable throwable) {
      this(getErrorString(errorcode), throwable);
      this.errorcode = errorcode;
   }

   public int getErrorCode() {
      return this.errorcode;
   }

   public static String getErrorString(int errorcode) {
      return "Decoder errorcode " + Integer.toHexString(errorcode);
   }
}
