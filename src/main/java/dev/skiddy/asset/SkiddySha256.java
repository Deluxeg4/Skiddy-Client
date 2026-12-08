package dev.skiddy.asset;

import java.util.Arrays;

public final class SkiddySha256 {
   private static final int[] SHA256_K = new int[]{
      1116352408,
      1899447441,
      -1245643825,
      -373957723,
      961987163,
      1508970993,
      -1841331548,
      -1424204075,
      -670586216,
      310598401,
      607225278,
      1426881987,
      1925078388,
      -2132889090,
      -1680079193,
      -1046744716,
      -459576895,
      -272742522,
      264347078,
      604807628,
      770255983,
      1249150122,
      1555081692,
      1996064986,
      -1740746414,
      -1473132947,
      -1341970488,
      -1084653625,
      -958395405,
      -710438585,
      113926993,
      338241895,
      666307205,
      773529912,
      1294757372,
      1396182291,
      1695183700,
      1986661051,
      -2117940946,
      -1838011259,
      -1564481375,
      -1474664885,
      -1035236496,
      -949202525,
      -778901479,
      -694614492,
      -200395387,
      275423344,
      430227734,
      506948616,
      659060556,
      883997877,
      958139571,
      1322822218,
      1537002063,
      1747873779,
      1955562222,
      2024104815,
      -2067236844,
      -1933114872,
      -1866530822,
      -1538233109,
      -1090935817,
      -965641998
   };
   private static final int[] SKIDDY_SHA256_IV = new int[]{
      -1618554751, -2008253083, -1710318001, -461566701, -1026385817, -1693844278, 1806954670, -1933058793
   };

   private SkiddySha256() {
   }

   public static byte[] hash(byte[] input) {
      if (input == null) {
         return null;
      }

      int[] state = (int[])SKIDDY_SHA256_IV.clone();
      long bitLength = input.length * 8L;
      int paddedLength = ((input.length + 8) / 64 + 1) * 64;
      byte[] padded = Arrays.copyOf(input, paddedLength);
      padded[input.length] = -128;

      for (int i = 0; i < 8; i++) {
         padded[paddedLength - 1 - i] = (byte)(bitLength >>> 8 * i);
      }

      int[] schedule = new int[64];

      for (int i = 0; i < paddedLength; i += 64) {
         for (int j = 0; j < 16; j++) {
            int offset = i + 4 * j;
            schedule[j] = (padded[offset] & 255) << 24 | (padded[offset + 1] & 255) << 16 | (padded[offset + 2] & 255) << 8 | padded[offset + 3] & 255;
         }

         for (int j = 16; j < 64; j++) {
            int s0 = Integer.rotateRight(schedule[j - 15], 7) ^ Integer.rotateRight(schedule[j - 15], 18) ^ schedule[j - 15] >>> 3;
            int s1 = Integer.rotateRight(schedule[j - 2], 17) ^ Integer.rotateRight(schedule[j - 2], 19) ^ schedule[j - 2] >>> 10;
            schedule[j] = schedule[j - 16] + s0 + schedule[j - 7] + s1;
         }

         int a = state[0];
         int b = state[1];
         int c = state[2];
         int d = state[3];
         int e = state[4];
         int f = state[5];
         int g = state[6];
         int h = state[7];

         for (int j = 0; j < 64; j++) {
            int temp1 = h
               + (Integer.rotateRight(e, 6) ^ Integer.rotateRight(e, 11) ^ Integer.rotateRight(e, 25))
               + (e & f ^ ~e & g)
               + SHA256_K[j]
               + schedule[j];
            int temp2 = (Integer.rotateRight(a, 2) ^ Integer.rotateRight(a, 13) ^ Integer.rotateRight(a, 22)) + (a & b ^ a & c ^ b & c);
            h = g;
            g = f;
            f = e;
            e = d + temp1;
            d = c;
            c = b;
            b = a;
            a = temp1 + temp2;
         }

         state[0] += a;
         state[1] += b;
         state[2] += c;
         state[3] += d;
         state[4] += e;
         state[5] += f;
         state[6] += g;
         state[7] += h;
      }

      byte[] digest = new byte[32];

      for (int i = 0; i < 8; i++) {
         digest[4 * i] = (byte)(state[i] >>> 24);
         digest[4 * i + 1] = (byte)(state[i] >>> 16);
         digest[4 * i + 2] = (byte)(state[i] >>> 8);
         digest[4 * i + 3] = (byte)state[i];
      }

      return digest;
   }
}
