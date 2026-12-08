package dev.skiddy.music.mp3;

public class BitReserve {
   private int offset = 0;
   private int totbit = 0;
   private int buf_byte_idx = 0;
   private final int[] buf = new int[32768];
   private int buf_bit_idx;

   public int hsstell() {
      return this.totbit;
   }

   public int hgetbits(int count) {
      this.totbit += count;
      int val = 0;
      int pos = this.buf_byte_idx;
      if (pos + count < 32768) {
         while (count-- > 0) {
            val = val << 1 | (this.buf[pos++] != 0 ? 1 : 0);
         }
      } else {
         while (count-- > 0) {
            val = val << 1 | (this.buf[pos] != 0 ? 1 : 0);
            pos = pos + 1 & 32767;
         }
      }

      this.buf_byte_idx = pos;
      return val;
   }

   public int hget1bit() {
      this.totbit++;
      int val = this.buf[this.buf_byte_idx];
      this.buf_byte_idx = this.buf_byte_idx + 1 & 32767;
      return val;
   }

   public void hputbuf(int value) {
      int pos = this.offset;
      this.buf[pos++] = value & 128;
      this.buf[pos++] = value & 64;
      this.buf[pos++] = value & 32;
      this.buf[pos++] = value & 16;
      this.buf[pos++] = value & 8;
      this.buf[pos++] = value & 4;
      this.buf[pos++] = value & 2;
      this.buf[pos++] = value & 1;
      this.offset = pos == 32768 ? 0 : pos;
   }

   public void rewindNbits(int count) {
      this.totbit -= count;
      this.buf_byte_idx -= count;
      if (this.buf_byte_idx < 0) {
         this.buf_byte_idx += 32768;
      }
   }

   public void rewindNbytes() {
      int bits = 32768;
      this.totbit -= bits;
      this.buf_byte_idx -= bits;
      if (this.buf_byte_idx < 0) {
         this.buf_byte_idx += 32768;
      }
   }
}
