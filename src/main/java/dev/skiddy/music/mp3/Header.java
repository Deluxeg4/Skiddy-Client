package dev.skiddy.music.mp3;

public class Header {
   public static final int[][] FREQUENCIES = new int[][]{{22050, 24000, 16000, 1}, {44100, 48000, 32000, 1}, {11025, 12000, 8000, 1}};
   public static final int MPEG2_LSF = 0;
   public static final int MPEG25_LSF = 2;
   public static final int MPEG1 = 1;
   public static final int STEREO = 0;
   public static final int JOINT_STEREO = 1;
   public static final int DUAL_CHANNEL = 2;
   public static final int SINGLE_CHANNEL = 3;
   public static final int FOURTYFOUR_POINT_ONE = 0;
   public static final int FOURTYEIGHT = 1;
   public static final int THIRTYTWO = 2;
   private int layer;
   private int protectionBit;
   private int bitrateIndex;
   private int paddingBit;
   private int modeExtension;
   private int version;
   private int mode;
   private int sampleFrequency;
   private int numberOfSubbands;
   private int intensityStereoBound;
   private boolean copyright;
   private boolean original;
   private double[] vbrTimePerFrame = new double[]{-1.0, 384.0, 1152.0, 1152.0};
   private boolean vbr;
   private int vbrFrames;
   private int vbrScale;
   private int vbrBytes;
   private byte[] vbrToc;
   private byte syncMode = 0;
   private Crc16 crc16;
   public short checksum;
   public int frameSize;
   public int slotCount;
   private int headerString = -1;
   public static final int[][][] BITRATES = new int[][][]{
      {
            {0, 32000, 48000, 56000, 64000, 80000, 96000, 112000, 128000, 144000, 160000, 176000, 192000, 224000, 256000, 0},
            {0, 8000, 16000, 24000, 32000, 40000, 48000, 56000, 64000, 80000, 96000, 112000, 128000, 144000, 160000, 0},
            {0, 8000, 16000, 24000, 32000, 40000, 48000, 56000, 64000, 80000, 96000, 112000, 128000, 144000, 160000, 0}
      },
      {
            {0, 32000, 64000, 96000, 128000, 160000, 192000, 224000, 256000, 288000, 320000, 352000, 384000, 416000, 448000, 0},
            {0, 32000, 48000, 56000, 64000, 80000, 96000, 112000, 128000, 160000, 192000, 224000, 256000, 320000, 384000, 0},
            {0, 32000, 40000, 48000, 56000, 64000, 80000, 96000, 112000, 128000, 160000, 192000, 224000, 256000, 320000, 0}
      },
      {
            {0, 32000, 48000, 56000, 64000, 80000, 96000, 112000, 128000, 144000, 160000, 176000, 192000, 224000, 256000, 0},
            {0, 8000, 16000, 24000, 32000, 40000, 48000, 56000, 64000, 80000, 96000, 112000, 128000, 144000, 160000, 0},
            {0, 8000, 16000, 24000, 32000, 40000, 48000, 56000, 64000, 80000, 96000, 112000, 128000, 144000, 160000, 0}
      }
   };
   public static final String[][][] BITRATE_STRINGS = new String[][][]{
      {
            {
                  "free format",
                  "32 kbit/s",
                  "48 kbit/s",
                  "56 kbit/s",
                  "64 kbit/s",
                  "80 kbit/s",
                  "96 kbit/s",
                  "112 kbit/s",
                  "128 kbit/s",
                  "144 kbit/s",
                  "160 kbit/s",
                  "176 kbit/s",
                  "192 kbit/s",
                  "224 kbit/s",
                  "256 kbit/s",
                  "forbidden"
            },
            {
                  "free format",
                  "8 kbit/s",
                  "16 kbit/s",
                  "24 kbit/s",
                  "32 kbit/s",
                  "40 kbit/s",
                  "48 kbit/s",
                  "56 kbit/s",
                  "64 kbit/s",
                  "80 kbit/s",
                  "96 kbit/s",
                  "112 kbit/s",
                  "128 kbit/s",
                  "144 kbit/s",
                  "160 kbit/s",
                  "forbidden"
            },
            {
                  "free format",
                  "8 kbit/s",
                  "16 kbit/s",
                  "24 kbit/s",
                  "32 kbit/s",
                  "40 kbit/s",
                  "48 kbit/s",
                  "56 kbit/s",
                  "64 kbit/s",
                  "80 kbit/s",
                  "96 kbit/s",
                  "112 kbit/s",
                  "128 kbit/s",
                  "144 kbit/s",
                  "160 kbit/s",
                  "forbidden"
            }
      },
      {
            {
                  "free format",
                  "32 kbit/s",
                  "64 kbit/s",
                  "96 kbit/s",
                  "128 kbit/s",
                  "160 kbit/s",
                  "192 kbit/s",
                  "224 kbit/s",
                  "256 kbit/s",
                  "288 kbit/s",
                  "320 kbit/s",
                  "352 kbit/s",
                  "384 kbit/s",
                  "416 kbit/s",
                  "448 kbit/s",
                  "forbidden"
            },
            {
                  "free format",
                  "32 kbit/s",
                  "48 kbit/s",
                  "56 kbit/s",
                  "64 kbit/s",
                  "80 kbit/s",
                  "96 kbit/s",
                  "112 kbit/s",
                  "128 kbit/s",
                  "160 kbit/s",
                  "192 kbit/s",
                  "224 kbit/s",
                  "256 kbit/s",
                  "320 kbit/s",
                  "384 kbit/s",
                  "forbidden"
            },
            {
                  "free format",
                  "32 kbit/s",
                  "40 kbit/s",
                  "48 kbit/s",
                  "56 kbit/s",
                  "64 kbit/s",
                  "80 kbit/s",
                  "96 kbit/s",
                  "112 kbit/s",
                  "128 kbit/s",
                  "160 kbit/s",
                  "192 kbit/s",
                  "224 kbit/s",
                  "256 kbit/s",
                  "320 kbit/s",
                  "forbidden"
            }
      },
      {
            {
                  "free format",
                  "32 kbit/s",
                  "48 kbit/s",
                  "56 kbit/s",
                  "64 kbit/s",
                  "80 kbit/s",
                  "96 kbit/s",
                  "112 kbit/s",
                  "128 kbit/s",
                  "144 kbit/s",
                  "160 kbit/s",
                  "176 kbit/s",
                  "192 kbit/s",
                  "224 kbit/s",
                  "256 kbit/s",
                  "forbidden"
            },
            {
                  "free format",
                  "8 kbit/s",
                  "16 kbit/s",
                  "24 kbit/s",
                  "32 kbit/s",
                  "40 kbit/s",
                  "48 kbit/s",
                  "56 kbit/s",
                  "64 kbit/s",
                  "80 kbit/s",
                  "96 kbit/s",
                  "112 kbit/s",
                  "128 kbit/s",
                  "144 kbit/s",
                  "160 kbit/s",
                  "forbidden"
            },
            {
                  "free format",
                  "8 kbit/s",
                  "16 kbit/s",
                  "24 kbit/s",
                  "32 kbit/s",
                  "40 kbit/s",
                  "48 kbit/s",
                  "56 kbit/s",
                  "64 kbit/s",
                  "80 kbit/s",
                  "96 kbit/s",
                  "112 kbit/s",
                  "128 kbit/s",
                  "144 kbit/s",
                  "160 kbit/s",
                  "forbidden"
            }
      }
   };

   @Override
   public String toString() {
      StringBuffer stringBuffer = new StringBuffer(200);
      stringBuffer.append("Layer ");
      stringBuffer.append(this.layerString());
      stringBuffer.append(" frame ");
      stringBuffer.append(this.modeString());
      stringBuffer.append(' ');
      stringBuffer.append(this.versionString());
      if (!this.checksums()) {
         stringBuffer.append(" no");
      }

      stringBuffer.append(" checksums");
      stringBuffer.append(' ');
      stringBuffer.append(this.sampleFrequencyString());
      stringBuffer.append(',');
      stringBuffer.append(' ');
      stringBuffer.append(this.bitrateString());
      return stringBuffer.toString();
   }

   public void readHeader(Bitstream bitstream, Crc16[] crc16s) throws BitstreamException {
      boolean sync = false;

      int headerstring;
      do {
         this.headerString = headerstring = bitstream.syncHeader(this.syncMode);
         if (this.syncMode == 0) {
            this.version = headerstring >>> 19 & 1;
            if ((headerstring >>> 20 & 1) == 0) {
               if (this.version != 0) {
                  throw bitstream.newBitstreamException(256);
               }

               this.version = 2;
            }

            if ((this.sampleFrequency = headerstring >>> 10 & 3) == 3) {
               throw bitstream.newBitstreamException(256);
            }
         }

         this.layer = 4 - (headerstring >>> 17) & 3;
         this.protectionBit = headerstring >>> 16 & 1;
         this.bitrateIndex = headerstring >>> 12 & 15;
         this.paddingBit = headerstring >>> 9 & 1;
         this.mode = headerstring >>> 6 & 3;
         this.modeExtension = headerstring >>> 4 & 3;
         this.intensityStereoBound = this.mode == 1 ? (this.modeExtension << 2) + 4 : 0;
         if ((headerstring >>> 3 & 1) == 1) {
            this.copyright = true;
         }

         if ((headerstring >>> 2 & 1) == 1) {
            this.original = true;
         }

         if (this.layer == 1) {
            this.numberOfSubbands = 32;
         } else {
            int channelBitrate = this.bitrateIndex;
            if (this.mode != 3) {
               int var10000;
               if (channelBitrate == 4) {
                  var10000 = 1;
               } else {
                  channelBitrate -= 4;
                  var10000 = channelBitrate;
               }

               channelBitrate = var10000;
            }

            this.numberOfSubbands = channelBitrate != 1 && channelBitrate != 2
               ? (this.sampleFrequency != 1 && (channelBitrate < 3 || channelBitrate > 5) ? 30 : 27)
               : (this.sampleFrequency == 2 ? 12 : 8);
         }

         if (this.intensityStereoBound > this.numberOfSubbands) {
            this.intensityStereoBound = this.numberOfSubbands;
         }

         this.checksumOk();
         int framesizeloaded = bitstream.readFrameData(this.frameSize);
         if (this.frameSize >= 0 && framesizeloaded != this.frameSize) {
            throw bitstream.newBitstreamException(261);
         }

         if (bitstream.isSyncCurrentPosition(this.syncMode)) {
            if (this.syncMode == 0) {
               this.syncMode = 1;
               bitstream.setSyncWord(headerstring & -521024);
            }

            sync = true;
         } else {
            bitstream.unreadFrame();
         }
      } while (!sync);

      bitstream.parseFrame();
      if (this.protectionBit == 0) {
         this.checksum = (short)bitstream.getBits(16);
         if (this.crc16 == null) {
            this.crc16 = new Crc16();
         }

         this.crc16.add_bits(headerstring, 16);
         crc16s[0] = this.crc16;
      } else {
         crc16s[0] = null;
      }

      if (this.sampleFrequency == 0) {
      }
   }

   public void parseVbr(byte[] firstframe) throws BitstreamException {
      String xing = "Xing";
      byte[] tmp = new byte[4];
      int offset = this.version == 1 ? (this.mode == 3 ? 17 : 32) : (this.mode == 3 ? 9 : 17);

      try {
         System.arraycopy(firstframe, offset, tmp, 0, 4);
         if (xing.equals(new String(tmp))) {
            this.vbr = true;
            this.vbrFrames = -1;
            this.vbrBytes = -1;
            this.vbrScale = -1;
            this.vbrToc = new byte[100];
            int length = 4;
            byte[] flags = new byte[4];
            System.arraycopy(firstframe, offset + length, flags, 0, flags.length);
            int position = length + flags.length;
            if ((flags[3] & 1) != 0) {
               System.arraycopy(firstframe, offset + position, tmp, 0, tmp.length);
               this.vbrFrames = tmp[0] << 24 & 0xFF000000 | tmp[1] << 16 & 0xFF0000 | tmp[2] << 8 & 0xFF00 | tmp[3] & 255;
               position += 4;
            }

            if ((flags[3] & 2) != 0) {
               System.arraycopy(firstframe, offset + position, tmp, 0, tmp.length);
               this.vbrBytes = tmp[0] << 24 & 0xFF000000 | tmp[1] << 16 & 0xFF0000 | tmp[2] << 8 & 0xFF00 | tmp[3] & 255;
               position += 4;
            }

            if ((flags[3] & 4) != 0) {
               System.arraycopy(firstframe, offset + position, this.vbrToc, 0, this.vbrToc.length);
               position += this.vbrToc.length;
            }

            if ((flags[3] & 8) != 0) {
               System.arraycopy(firstframe, offset + position, tmp, 0, tmp.length);
               this.vbrScale = tmp[0] << 24 & 0xFF000000 | tmp[1] << 16 & 0xFF0000 | tmp[2] << 8 & 0xFF00 | tmp[3] & 255;
               position += 4;
            }
         }
      } catch (ArrayIndexOutOfBoundsException exception) {
         throw new BitstreamException("XingVBRHeader Corrupted", exception);
      }

      String vbri = "VBRI";
      int vbriOffset = 32;

      try {
         System.arraycopy(firstframe, vbriOffset, tmp, 0, 4);
         if (vbri.equals(new String(tmp))) {
            this.vbr = true;
            this.vbrFrames = -1;
            this.vbrBytes = -1;
            this.vbrScale = -1;
            this.vbrToc = new byte[100];
            int vbriPosition = 10;
            System.arraycopy(firstframe, vbriOffset + vbriPosition, tmp, 0, tmp.length);
            this.vbrBytes = tmp[0] << 24 & 0xFF000000 | tmp[1] << 16 & 0xFF0000 | tmp[2] << 8 & 0xFF00 | tmp[3] & 255;
            vbriPosition += 4;
            System.arraycopy(firstframe, vbriOffset + vbriPosition, tmp, 0, tmp.length);
            this.vbrFrames = tmp[0] << 24 & 0xFF000000 | tmp[1] << 16 & 0xFF0000 | tmp[2] << 8 & 0xFF00 | tmp[3] & 255;
            vbriPosition += 4;
         }
      } catch (ArrayIndexOutOfBoundsException exception) {
         throw new BitstreamException("VBRIVBRHeader Corrupted", exception);
      }
   }

   public int version() {
      return this.version;
   }

   public int layer() {
      return this.layer;
   }

   public int bitrateIndex() {
      return this.bitrateIndex;
   }

   public int sampleFrequency() {
      return this.sampleFrequency;
   }

   public int frequency() {
      return FREQUENCIES[this.version][this.sampleFrequency];
   }

   public int mode() {
      return this.mode;
   }

   public boolean checksums() {
      return this.protectionBit == 0;
   }

   public boolean copyright() {
      return this.copyright;
   }

   public boolean original() {
      return this.original;
   }

   public boolean vbr() {
      return this.vbr;
   }

   public int vbrScale() {
      return this.vbrScale;
   }

   public byte[] vbrToc() {
      return this.vbrToc;
   }

   public boolean checksumOk() {
      return this.checksum == this.crc16.checksum();
   }

   public boolean padding() {
      return this.paddingBit != 0;
   }

   public int slots() {
      return this.slotCount;
   }

   public int modeExtension() {
      return this.modeExtension;
   }

   public int calculateFrameSize() {
      if (this.layer == 1) {
         this.frameSize = 12 * BITRATES[this.version][0][this.bitrateIndex] / FREQUENCIES[this.version][this.sampleFrequency];
         if (this.paddingBit != 0) {
            this.frameSize++;
         }

         this.frameSize <<= 2;
         this.slotCount = 0;
      } else {
         this.frameSize = 144 * BITRATES[this.version][this.layer - 1][this.bitrateIndex] / FREQUENCIES[this.version][this.sampleFrequency];
         if (this.version == 0 || this.version == 2) {
            this.frameSize >>= 1;
         }

         if (this.paddingBit != 0) {
            this.frameSize++;
         }

         this.slotCount = this.layer == 3
            ? (
               this.version == 1
                  ? this.frameSize - (this.mode == 3 ? 17 : 32) - (this.protectionBit != 0 ? 0 : 2) - 4
                  : this.frameSize - (this.mode == 3 ? 9 : 17) - (this.protectionBit != 0 ? 0 : 2) - 4
            )
            : 0;
      }

      this.frameSize -= 4;
      return this.frameSize;
   }

   public int maxNumberOfFrames(int streamsize) {
      if (this.vbr) {
         return this.vbrFrames;
      } else {
         return this.frameSize + 4 - this.paddingBit == 0 ? 0 : streamsize / (this.frameSize + 4 - this.paddingBit);
      }
   }

   public int minNumberOfFrames(int streamsize) {
      if (this.vbr) {
         return this.vbrFrames;
      } else {
         return this.frameSize + 5 - this.paddingBit == 0 ? 0 : streamsize / (this.frameSize + 5 - this.paddingBit);
      }
   }

   public float msPerFrame() {
      if (!this.vbr) {
         return new float[][]{{8.707483F, 8.0F, 12.0F}, {26.12245F, 24.0F, 36.0F}, {26.12245F, 24.0F, 36.0F}}[this.layer - 1][this.sampleFrequency];
      }

      double framesPerMs = this.vbrTimePerFrame[this.layer()] / this.frequency();
      if (this.version == 0 || this.version == 2) {
         framesPerMs /= 2.0;
      }

      return (float)(framesPerMs * 1000.0);
   }

   public float totalMs(int streamsize) {
      return this.maxNumberOfFrames(streamsize) * this.msPerFrame();
   }

   public int getSyncHeader() {
      return this.headerString;
   }

   public String layerString() {
      switch (this.layer) {
         case 1:
            return "I";
         case 2:
            return "II";
         case 3:
            return "III";
         default:
            return null;
      }
   }

   public String bitrateString() {
      return this.vbr ? Integer.toString(this.bitrate() / 1000) + " kb/s" : BITRATE_STRINGS[this.version][this.layer - 1][this.bitrateIndex];
   }

   public int bitrate() {
      return this.vbr ? (int)(this.vbrBytes * 8 / (this.msPerFrame() * this.vbrFrames)) * 1000 : BITRATES[this.version][this.layer - 1][this.bitrateIndex];
   }

   public int bitrateInstant() {
      return BITRATES[this.version][this.layer - 1][this.bitrateIndex];
   }

   public String sampleFrequencyString() {
      switch (this.sampleFrequency) {
         case 0:
            if (this.version == 1) {
               return "44.1 kHz";
            } else {
               if (this.version == 0) {
                  return "22.05 kHz";
               }

               return "11.025 kHz";
            }
         case 1:
            if (this.version == 1) {
               return "48 kHz";
            } else {
               if (this.version == 0) {
                  return "24 kHz";
               }

               return "12 kHz";
            }
         case 2:
            if (this.version == 1) {
               return "32 kHz";
            } else {
               if (this.version == 0) {
                  return "16 kHz";
               }

               return "8 kHz";
            }
         default:
            return null;
      }
   }

   public String modeString() {
      switch (this.mode) {
         case 0:
            return "Stereo";
         case 1:
            return "Joint stereo";
         case 2:
            return "Dual channel";
         case 3:
            return "Single channel";
         default:
            return null;
      }
   }

   public String versionString() {
      switch (this.version) {
         case 0:
            return "MPEG-2 LSF";
         case 1:
            return "MPEG-1";
         case 2:
            return "MPEG-2.5 LSF";
         default:
            return null;
      }
   }

   public int numberOfSubbands() {
      return this.numberOfSubbands;
   }

   public int intensityStereoBound() {
      return this.intensityStereoBound;
   }
}
