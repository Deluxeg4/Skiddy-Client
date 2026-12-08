package dev.skiddy;

public class SkiddyException extends RuntimeException {
   public final long retryAfterNanos;

   public SkiddyException(long retryAfterNanos) {
      this.retryAfterNanos = retryAfterNanos;
   }
}
