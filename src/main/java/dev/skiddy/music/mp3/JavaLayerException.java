package dev.skiddy.music.mp3;

import java.io.PrintStream;

public class JavaLayerException extends Exception {
   private Throwable throwable;

   public JavaLayerException() {
   }

   public JavaLayerException(String message) {
      super(message);
   }

   public JavaLayerException(String message, Throwable throwable) {
      super(message);
      this.throwable = throwable;
   }

   public Throwable getThrowable() {
      return this.throwable;
   }

   @Override
   public void printStackTrace() {
      this.printStackTrace(System.err);
   }

   @Override
   public void printStackTrace(PrintStream printStream) {
      if (this.throwable == null) {
         super.printStackTrace(printStream);
      } else {
         this.throwable.printStackTrace();
      }
   }
}
