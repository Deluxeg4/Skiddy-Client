package dev.skiddy.music.mp3;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PushbackInputStream;

public class Bitstream implements BitstreamErrors {
   public static byte INITIAL_SYNC = 0;
   public static byte STRICT_SYNC = 1;
   private final int[] frameBuffer = new int[433];
   private int byteSize;
   private byte[] frameBytes = new byte[1732];
   private int wordPointer;
   private int bitIndex;
   private int syncWord;
   private int headerPos = 0;
   private boolean singleChannelMode;
   private final int[] bitMask = new int[]{0, 1, 3, 7, 15, 31, 63, 127, 255, 511, 1023, 2047, 4095, 8191, 16383, 32767, 65535, 131071};
   private final PushbackInputStream source;
   private final Header header = new Header();
   private final byte[] syncBuffer = new byte[4];
   private Crc16[] crc = new Crc16[1];
   private byte[] rawId3v2 = null;
   private boolean firstFrame = true;

   public Bitstream(InputStream in) {
      if (in == null) {
         throw new NullPointerException("in");
      }

      in = new BufferedInputStream(in);
      this.loadId3v2(in);
      this.firstFrame = true;
      this.source = new PushbackInputStream(in, 1732);
      this.closeFrame();
   }

   public int headerPos() {
      return this.headerPos;
   }

   private void loadId3v2(InputStream in) {
      int size = -1;

      try {
         in.mark(10);
         size = this.readId3v2Header(in);
         this.headerPos = size;
      } catch (IOException var14) {
      } finally {
         try {
            in.reset();
         } catch (IOException var12) {
         }
      }

      try {
         if (size > 0) {
            this.rawId3v2 = new byte[size];
            in.read(this.rawId3v2, 0, this.rawId3v2.length);
         }
      } catch (IOException var13) {
      }
   }

   private int readId3v2Header(InputStream in) throws IOException {
      byte[] header = new byte[4];
      int size = -10;
      in.read(header, 0, 3);
      if (header[0] == 73 && header[1] == 68 && header[2] == 51) {
         in.read(header, 0, 3);
         in.read(header, 0, 4);
         size = (header[0] << 21) + (header[1] << 14) + (header[2] << 7) + header[3];
      }

      return size + 10;
   }

   public InputStream getRawId3v2() {
      return this.rawId3v2 == null ? null : new ByteArrayInputStream(this.rawId3v2);
   }

   public void close() throws BitstreamException {
      try {
         this.source.close();
      } catch (IOException e) {
         throw this.newBitstreamException(258, e);
      }
   }

   public Header readFrame() throws BitstreamException {
      Header header = null;

      try {
         header = this.readNextFrame();
         if (this.firstFrame) {
            header.parseVbr(this.frameBytes);
            this.firstFrame = false;
         }
      } catch (BitstreamException e) {
         if (e.getErrorCode() == 261) {
            try {
               this.closeFrame();
               header = this.readNextFrame();
            } catch (BitstreamException exception) {
               if (exception.getErrorCode() != 260) {
                  throw this.newBitstreamException(exception.getErrorCode(), exception);
               }
            }
         } else if (e.getErrorCode() != 260) {
            throw this.newBitstreamException(e.getErrorCode(), e);
         }
      }

      return header;
   }

   private Header readNextFrame() throws BitstreamException {
      if (this.byteSize == -1) {
         this.nextFrame();
      }

      return this.header;
   }

   private void nextFrame() throws BitstreamException {
      this.header.readHeader(this, this.crc);
   }

   public void unreadFrame() throws BitstreamException {
      if (this.wordPointer == -1 && this.bitIndex == -1 && this.byteSize > 0) {
         try {
            this.source.unread(this.frameBytes, 0, this.byteSize);
         } catch (IOException e) {
            throw this.newBitstreamException(258);
         }
      }
   }

   public void closeFrame() {
      this.byteSize = -1;
      this.wordPointer = -1;
      this.bitIndex = -1;
   }

   public boolean isSyncCurrentPosition(int syncMode) throws BitstreamException {
      int read = this.readBytes(this.syncBuffer);
      int headerString = this.syncBuffer[0] << 24 & 0xFF000000
         | this.syncBuffer[1] << 16 & 0xFF0000
         | this.syncBuffer[2] << 8 & 0xFF00
         | this.syncBuffer[3] << 0 & 0xFF;

      try {
         this.source.unread(this.syncBuffer, 0, read);
      } catch (IOException var5) {
      }

      boolean sync = false;
      switch (read) {
         case 0:
            sync = true;
            break;
         case 4:
            sync = this.isSyncMark(headerString, syncMode, this.syncWord);
      }

      return sync;
   }

   public int readBits(int bits) {
      return this.getBits(bits);
   }

   public int readCheckedBits(int bits) {
      return this.getBits(bits);
   }

   public BitstreamException newBitstreamException(int errorCode) {
      return new BitstreamException(errorCode, null);
   }

   public BitstreamException newBitstreamException(int errorCode, Throwable cause) {
      return new BitstreamException(errorCode, cause);
   }

   public int syncHeader(byte syncMode) throws BitstreamException {
      if (this.readBytes(this.syncBuffer) != 3) {
         throw this.newBitstreamException(260, null);
      }

      int headerString = this.syncBuffer[0] << 16 & 0xFF0000 | this.syncBuffer[1] << 8 & 0xFF00 | this.syncBuffer[2] << 0 & 0xFF;

      boolean sync;
      do {
         headerString <<= 8;
         if (this.readBytes(this.syncBuffer) != 1) {
            throw this.newBitstreamException(260, null);
         }

         headerString |= this.syncBuffer[3] & 255;
         sync = this.isSyncMark(headerString, syncMode, this.syncWord);
      } while (!sync);

      return headerString;
   }

   public boolean isSyncMark(int headerString, int syncMode, int word) {
      boolean sync;
      if (syncMode == 0) {
         sync = (headerString & -2097152) == -2097152;
      } else {
         sync = (headerString & -521216) == word && (headerString & 192) == 192 == this.singleChannelMode;
      }

      if (sync) {
         sync = (headerString >>> 10 & 3) != 3;
      }

      if (sync) {
         sync = (headerString >>> 17 & 3) != 0;
      }

      if (sync) {
         sync = (headerString >>> 19 & 3) != 1;
      }

      return sync;
   }

   public int readFrameData(int byteSize) throws BitstreamException {
      int read = this.readFully(this.frameBytes, 0, byteSize);
      this.byteSize = byteSize;
      this.wordPointer = -1;
      this.bitIndex = -1;
      return read;
   }

   public void parseFrame() throws BitstreamException {
      int wordIndex = 0;
      byte[] frameBytes = this.frameBytes;
      int byteSize = this.byteSize;

      for (int k = 0; k < byteSize; k += 4) {
         byte b1 = 0;
         byte b2 = 0;
         byte b3 = 0;
         byte b0 = frameBytes[k];
         if (k + 1 < byteSize) {
            b1 = frameBytes[k + 1];
         }

         if (k + 2 < byteSize) {
            b2 = frameBytes[k + 2];
         }

         if (k + 3 < byteSize) {
            b3 = frameBytes[k + 3];
         }

         this.frameBuffer[wordIndex++] = b0 << 24 & 0xFF000000 | b1 << 16 & 0xFF0000 | b2 << 8 & 0xFF00 | b3 & 255;
      }

      this.wordPointer = 0;
      this.bitIndex = 0;
   }

   public int getBits(int numberOfBits) {
      int sum = this.bitIndex + numberOfBits;
      if (this.wordPointer < 0) {
         this.wordPointer = 0;
      }

      if (sum <= 32) {
         int value = this.frameBuffer[this.wordPointer] >>> 32 - sum & this.bitMask[numberOfBits];
         if ((this.bitIndex += numberOfBits) == 32) {
            this.bitIndex = 0;
            this.wordPointer++;
         }

         return value;
      } else {
         int right = this.frameBuffer[this.wordPointer] & 65535;
         this.wordPointer++;
         int left = this.frameBuffer[this.wordPointer] & -65536;
         int value = right << 16 & -65536 | left >>> 16 & 65535;
         value >>>= 48 - sum;
         value &= this.bitMask[numberOfBits];
         this.bitIndex = sum - 32;
         return value;
      }
   }

   public void setSyncWord(int syncWord) {
      this.syncWord = syncWord & -193;
      this.singleChannelMode = (syncWord & 192) == 192;
   }

   private int readFully(byte[] buffer, int offset, int length) throws BitstreamException {
      offset = 0;
      int total = 0;

      try {
         while (length > 0) {
            int read = this.source.read(buffer, offset, length);
            if (read == -1) {
               while (length-- > 0) {
                  buffer[offset++] = 0;
               }
               break;
            }

            total += read;
            offset += read;
            length -= read;
         }

         return total;
      } catch (IOException e) {
         throw this.newBitstreamException(258, e);
      }
   }

   private int readBytes(byte[] buffer) throws BitstreamException {
      return 0;
   }
}
