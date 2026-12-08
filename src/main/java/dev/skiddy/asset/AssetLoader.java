package dev.skiddy.asset;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

public class AssetLoader {
   public static byte[] load(String name, String variant) {
      Objects.requireNonNull(name);
      byte[] idBytes = (name + ":" + variant).getBytes(StandardCharsets.UTF_8);
      long hash = 2166136261L;

      for (byte idByte : idBytes) {
         hash = 4294967295L & (hash ^ idByte & 0xFF) * 16777619L;
      }

      String fileName = name + "-" + String.format("%08x", hash);

      for (int index = 0; index < AssetManifest.FILES.length; index++) {
         if (AssetManifest.FILES[index].equals(fileName)) {
            ClassLoader loader = AssetLoader.class.getClassLoader();
            InputStream in = loader.getResourceAsStream("assets/62e6bbe6/" + fileName + ".bin");
            if (in == null) {
               return null;
            }

            byte[] data;
            try {
               ByteArrayOutputStream out = new ByteArrayOutputStream();
               byte[] buffer = new byte[8192];

               int read;
               while ((read = in.read(buffer)) > 0) {
                  out.write(buffer, 0, read);
               }

               data = out.toByteArray();
            } catch (Throwable var16) {
               Throwable failure = var16;

               while (true) {
                  try {
                     in.close();
                     break;
                  } catch (Throwable closeFailure) {
                     failure = closeFailure;
                  }
               }

               if (failure instanceof IOException) {
                  return null;
               }

               throw sneakyThrow(failure);
            }

            try {
               in.close();
            } catch (IOException e) {
               return null;
            }

            byte[] digest = SkiddySha256.hash(data);
            byte[] expected = AssetManifest.HASHES[index];
            int difference = 0;

            for (int i = 0; i < 32; i++) {
               difference |= (byte)(digest[i] ^ expected[i]);
            }

            if (difference == 0) {
               return data;
            }

            return null;
         }
      }

      return null;
   }

   private static <T extends Throwable> RuntimeException sneakyThrow(Throwable throwable) throws T {
      throw (T)throwable;
   }
}
