package dev.skiddy.net;

import dev.skiddy.asset.SkiddySha256;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.HexFormat;
import javax.net.ssl.X509TrustManager;

public class PinnedTrustManager implements X509TrustManager {
   public final String expectedFingerprint;

   public PinnedTrustManager(String expectedFingerprint) {
      this.expectedFingerprint = expectedFingerprint;
   }

   @Override
   public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {
      if (chain.length != 1) {
         throw new CertificateException("chain");
      } else {
         X509Certificate certificate = chain[0];
         if (certificate.getNotAfter().getTime() <= System.currentTimeMillis()) {
            throw new CertificateException("expired");
         } else {
            String fingerprint = HexFormat.of().formatHex(SkiddySha256.hash(certificate.getPublicKey().getEncoded()));
            if (!fingerprint.equals(this.expectedFingerprint)) {
               throw new CertificateException("pin");
            }
         }
      }
   }

   @Override
   public void checkClientTrusted(X509Certificate[] chain, String authType) throws CertificateException {
      throw new CertificateException("client");
   }

   @Override
   public X509Certificate[] getAcceptedIssuers() {
      return new X509Certificate[0];
   }
}
