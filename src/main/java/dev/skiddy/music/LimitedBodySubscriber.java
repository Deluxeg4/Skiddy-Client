package dev.skiddy.music;

import java.io.ByteArrayOutputStream;
import java.net.http.HttpResponse.BodySubscriber;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Flow.Subscription;

public class LimitedBodySubscriber implements BodySubscriber<byte[]> {
   private final CompletableFuture<byte[]> result = new CompletableFuture<>();
   private final ByteArrayOutputStream body = new ByteArrayOutputStream();
   private Subscription subscription;
   private static final String TOO_LARGE = "Lyrics response too large";

   @Override
   public CompletionStage<byte[]> getBody() {
      return this.result;
   }

   @Override
   public void onSubscribe(Subscription subscription) {
      this.subscription = subscription;
      subscription.request(1L);
   }

   public void onNext(List<ByteBuffer> buffers) {
      for (ByteBuffer buffer : buffers) {
         int remaining = buffer.remaining();
         if (this.body.size() + remaining > 262144) {
            this.subscription.cancel();
            this.result.completeExceptionally(new IllegalArgumentException("Lyrics response too large"));
            return;
         }

         byte[] data = new byte[remaining];
         buffer.get(data);
         this.body.writeBytes(data);
      }

      this.subscription.request(1L);
   }

   @Override
   public void onError(Throwable throwable) {
      this.result.completeExceptionally(throwable);
   }

   @Override
   public void onComplete() {
      this.result.complete(this.body.toByteArray());
   }
}
