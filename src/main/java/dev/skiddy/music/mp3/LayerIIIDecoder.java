package dev.skiddy.music.mp3;

public class LayerIIIDecoder implements FrameDecoder {
   public int[] scalefac_buffer;
   private int CheckSumHuff;
   private int[] is_1d;
   private float[][][] ro;
   private float[][][] lr;
   private float[] out_1d;
   private float[][] prevblck;
   private float[][] k;
   private int[] nonzero;
   private Bitstream bitstream;
   private Header header;
   private SynthesisFilter filter1;
   private SynthesisFilter filter2;
   private Obuffer obuffer;
   private int which_channels;
   private BitReserve bitReserve;
   private SideInfo sideInfo;
   private ScaleFactors[] III_scalefac_t;
   private ScaleFactors[] scalefac;
   private int max_gr;
   private int frame_start;
   private int part2_start;
   private int channels;
   private int first_channel;
   private int last_channel;
   private int sfreq;
   private float[] samples1;
   private float[] samples2;
   private final int[] new_slen;
   public int[] x;
   public int[] y;
   public int[] v;
   public int[] w;
   public int[] is_pos;
   public float[] is_ratio;
   public float[] tsOutCopy;
   public float[] rawout;
   private int counter;
   private static final int[][] slen = new int[][]{{0, 0, 0, 0, 3, 1, 1, 1, 2, 2, 2, 3, 3, 3, 4, 4}, {0, 1, 2, 3, 0, 1, 2, 3, 1, 2, 3, 1, 2, 3, 2, 3}};
   public static final int[] pretab = new int[]{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 3, 3, 3, 2, 0};
   private ScaleFactorBandIndex[] sfBandIndex;
   public static final float[] two_to_negative_half_pow = new float[]{
      1.0F,
      0.70710677F,
      0.5F,
      0.35355338F,
      0.25F,
      0.17677669F,
      0.125F,
      0.088388346F,
      0.0625F,
      0.044194173F,
      0.03125F,
      0.022097087F,
      0.015625F,
      0.011048543F,
      0.0078125F,
      0.0055242716F,
      0.00390625F,
      0.0027621358F,
      0.001953125F,
      0.0013810679F,
      9.765625E-4F,
      6.9053395E-4F,
      4.8828125E-4F,
      3.4526698E-4F,
      2.4414062E-4F,
      1.7263349E-4F,
      1.2207031E-4F,
      8.6316744E-5F,
      6.1035156E-5F,
      4.3158372E-5F,
      3.0517578E-5F,
      2.1579186E-5F,
      1.5258789E-5F,
      1.0789593E-5F,
      7.6293945E-6F,
      5.3947965E-6F,
      3.8146973E-6F,
      2.6973983E-6F,
      1.9073486E-6F,
      1.3486991E-6F,
      9.536743E-7F,
      6.7434956E-7F,
      4.7683716E-7F,
      3.3717478E-7F,
      2.3841858E-7F,
      1.6858739E-7F,
      1.1920929E-7F,
      8.4293696E-8F,
      5.9604645E-8F,
      4.2146848E-8F,
      2.9802322E-8F,
      2.1073424E-8F,
      1.4901161E-8F,
      1.0536712E-8F,
      7.450581E-9F,
      5.268356E-9F,
      3.7252903E-9F,
      2.634178E-9F,
      1.8626451E-9F,
      1.317089E-9F,
      9.313226E-10F,
      6.585445E-10F,
      4.656613E-10F,
      3.2927225E-10F
   };
   public static final float[] t_43 = create_t_43();
   public static final float[][] io = new float[][]{
      {
            1.0F,
            0.8408964F,
            0.70710677F,
            0.59460354F,
            0.5F,
            0.4204482F,
            0.35355338F,
            0.29730177F,
            0.25F,
            0.2102241F,
            0.17677669F,
            0.14865088F,
            0.125F,
            0.10511205F,
            0.088388346F,
            0.07432544F,
            0.0625F,
            0.052556027F,
            0.044194173F,
            0.03716272F,
            0.03125F,
            0.026278013F,
            0.022097087F,
            0.01858136F,
            0.015625F,
            0.013139007F,
            0.011048543F,
            0.00929068F,
            0.0078125F,
            0.0065695033F,
            0.0055242716F,
            0.00464534F
      },
      {
            1.0F,
            0.70710677F,
            0.5F,
            0.35355338F,
            0.25F,
            0.17677669F,
            0.125F,
            0.088388346F,
            0.0625F,
            0.044194173F,
            0.03125F,
            0.022097087F,
            0.015625F,
            0.011048543F,
            0.0078125F,
            0.0055242716F,
            0.00390625F,
            0.0027621358F,
            0.001953125F,
            0.0013810679F,
            9.765625E-4F,
            6.9053395E-4F,
            4.8828125E-4F,
            3.4526698E-4F,
            2.4414062E-4F,
            1.7263349E-4F,
            1.2207031E-4F,
            8.6316744E-5F,
            6.1035156E-5F,
            4.3158372E-5F,
            3.0517578E-5F,
            2.1579186E-5F
      }
   };
   public static final float[] TAN12 = new float[]{
      0.0F,
      0.2679492F,
      0.57735026F,
      1.0F,
      1.7320508F,
      3.732051F,
      1.0E11F,
      -3.732051F,
      -1.7320508F,
      -1.0F,
      -0.57735026F,
      -0.2679492F,
      0.0F,
      0.2679492F,
      0.57735026F,
      1.0F
   };
   private static int[][] reorder_table;
   private static final float[] cs = new float[]{0.8574929F, 0.881742F, 0.94962865F, 0.9833146F, 0.9955178F, 0.9991606F, 0.9998992F, 0.99999315F};
   private static final float[] ca = new float[]{
      -0.51449573F, -0.47173196F, -0.31337744F, -0.1819132F, -0.09457419F, -0.040965583F, -0.014198569F, -0.0036999746F
   };
   public static final float[][] win = new float[][]{
      {
            -0.016141215F,
            -0.05360318F,
            -0.100707136F,
            -0.16280818F,
            -0.5F,
            -0.38388735F,
            -0.6206114F,
            -1.1659756F,
            -3.8720753F,
            -4.225629F,
            -1.519529F,
            -0.97416484F,
            -0.73744076F,
            -1.2071068F,
            -0.5163616F,
            -0.45426053F,
            -0.40715656F,
            -0.3696946F,
            -0.3387627F,
            -0.31242222F,
            -0.28939587F,
            -0.26880082F,
            -0.5F,
            -0.23251417F,
            -0.21596715F,
            -0.20004979F,
            -0.18449493F,
            -0.16905846F,
            -0.15350361F,
            -0.13758625F,
            -0.12103922F,
            -0.20710678F,
            -0.084752575F,
            -0.06415752F,
            -0.041131172F,
            -0.014790705F
      },
      {
            -0.016141215F,
            -0.05360318F,
            -0.100707136F,
            -0.16280818F,
            -0.5F,
            -0.38388735F,
            -0.6206114F,
            -1.1659756F,
            -3.8720753F,
            -4.225629F,
            -1.519529F,
            -0.97416484F,
            -0.73744076F,
            -1.2071068F,
            -0.5163616F,
            -0.45426053F,
            -0.40715656F,
            -0.3696946F,
            -0.33908543F,
            -0.3151181F,
            -0.29642227F,
            -0.28184548F,
            -0.5411961F,
            -0.2621323F,
            -0.25387916F,
            -0.2329629F,
            -0.19852729F,
            -0.15233535F,
            -0.0964964F,
            -0.03342383F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F
      },
      {
            -0.0483008F,
            -0.15715657F,
            -0.28325045F,
            -0.42953748F,
            -1.2071068F,
            -0.8242648F,
            -1.1451749F,
            -1.769529F,
            -4.5470223F,
            -3.489053F,
            -0.7329629F,
            -0.15076515F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F
      },
      {
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            -0.15076514F,
            -0.7329629F,
            -3.489053F,
            -4.5470223F,
            -1.769529F,
            -1.1451749F,
            -0.8313774F,
            -1.306563F,
            -0.54142016F,
            -0.46528974F,
            -0.4106699F,
            -0.3700468F,
            -0.3387627F,
            -0.31242222F,
            -0.28939587F,
            -0.26880082F,
            -0.5F,
            -0.23251417F,
            -0.21596715F,
            -0.20004979F,
            -0.18449493F,
            -0.16905846F,
            -0.15350361F,
            -0.13758625F,
            -0.12103922F,
            -0.20710678F,
            -0.084752575F,
            -0.06415752F,
            -0.041131172F,
            -0.014790705F
      }
   };
   public ScaleFactorTable scaleFactorTable;
   public static final int[][][] nr_of_sfb_block = new int[][][]{
      {{6, 5, 5, 5}, {9, 9, 9, 9}, {6, 9, 9, 9}},
      {{6, 5, 7, 3}, {9, 9, 12, 6}, {6, 9, 12, 6}},
      {{11, 10, 0, 0}, {18, 18, 0, 0}, {15, 18, 0, 0}},
      {{7, 7, 7, 0}, {12, 12, 12, 0}, {6, 15, 12, 0}},
      {{6, 6, 6, 3}, {12, 9, 9, 6}, {6, 12, 9, 6}},
      {{8, 8, 5, 0}, {15, 12, 9, 0}, {6, 18, 9, 0}}
   };

   public LayerIIIDecoder(Bitstream bitstream, Header header, SynthesisFilter filtera, SynthesisFilter filterb, Obuffer obuffer) {
      int ch = 0;
      this.CheckSumHuff = 0;
      this.samples1 = new float[32];
      this.samples2 = new float[32];
      this.new_slen = new int[4];
      this.x = new int[]{0};
      this.y = new int[]{0};
      this.v = new int[]{0};
      this.w = new int[]{0};
      this.is_pos = new int[576];
      this.is_ratio = new float[576];
      this.tsOutCopy = new float[18];
      this.rawout = new float[36];
      this.counter = 0;
      HuffCodeTable.inithuff();
      this.is_1d = new int[580];
      this.ro = new float[2][32][18];
      this.lr = new float[2][32][18];
      this.out_1d = new float[576];
      this.prevblck = new float[2][576];
      this.k = new float[2][576];
      this.nonzero = new int[2];
      this.III_scalefac_t = new ScaleFactors[2];
      this.III_scalefac_t[0] = new ScaleFactors();
      this.III_scalefac_t[1] = new ScaleFactors();
      this.scalefac = this.III_scalefac_t;
      this.sfBandIndex = new ScaleFactorBandIndex[9];
      int[] l0 = new int[]{0, 6, 12, 18, 24, 30, 36, 44, 54, 66, 80, 96, 116, 140, 168, 200, 238, 284, 336, 396, 464, 522, 576};
      int[] s0 = new int[]{0, 4, 8, 12, 18, 24, 32, 42, 56, 74, 100, 132, 174, 192};
      int[] l1 = new int[]{0, 6, 12, 18, 24, 30, 36, 44, 54, 66, 80, 96, 114, 136, 162, 194, 232, 278, 330, 394, 464, 540, 576};
      int[] s1 = new int[]{0, 4, 8, 12, 18, 26, 36, 48, 62, 80, 104, 136, 180, 192};
      int[] l2 = new int[]{0, 6, 12, 18, 24, 30, 36, 44, 54, 66, 80, 96, 116, 140, 168, 200, 238, 284, 336, 396, 464, 522, 576};
      int[] s2 = new int[]{0, 4, 8, 12, 18, 26, 36, 48, 62, 80, 104, 134, 174, 192};
      int[] l3 = new int[]{0, 4, 8, 12, 16, 20, 24, 30, 36, 44, 52, 62, 74, 90, 110, 134, 162, 196, 238, 288, 342, 418, 576};
      int[] s3 = new int[]{0, 4, 8, 12, 16, 22, 30, 40, 52, 66, 84, 106, 136, 192};
      int[] l4 = new int[]{0, 4, 8, 12, 16, 20, 24, 30, 36, 42, 50, 60, 72, 88, 106, 128, 156, 190, 230, 276, 330, 384, 576};
      int[] s4 = new int[]{0, 4, 8, 12, 16, 22, 28, 38, 50, 64, 80, 100, 126, 192};
      int[] l5 = new int[]{0, 4, 8, 12, 16, 20, 24, 30, 36, 44, 54, 66, 82, 102, 126, 156, 194, 240, 296, 364, 448, 550, 576};
      int[] s5 = new int[]{0, 4, 8, 12, 16, 22, 30, 42, 58, 78, 104, 138, 180, 192};
      int[] l6 = new int[]{0, 6, 12, 18, 24, 30, 36, 44, 54, 66, 80, 96, 116, 140, 168, 200, 238, 284, 336, 396, 464, 522, 576};
      int[] s6 = new int[]{0, 4, 8, 12, 18, 26, 36, 48, 62, 80, 104, 134, 174, 192};
      int[] l7 = new int[]{0, 6, 12, 18, 24, 30, 36, 44, 54, 66, 80, 96, 116, 140, 168, 200, 238, 284, 336, 396, 464, 522, 576};
      int[] s7 = new int[]{0, 4, 8, 12, 18, 26, 36, 48, 62, 80, 104, 134, 174, 192};
      int[] l8 = new int[]{0, 12, 24, 36, 48, 60, 72, 88, 108, 132, 160, 192, 232, 280, 336, 400, 476, 566, 568, 570, 572, 574, 576};
      int[] s8 = new int[]{0, 8, 16, 24, 36, 52, 72, 96, 124, 160, 162, 164, 166, 192};
      this.sfBandIndex[0] = new ScaleFactorBandIndex(l0, s0);
      this.sfBandIndex[1] = new ScaleFactorBandIndex(l1, s1);
      this.sfBandIndex[2] = new ScaleFactorBandIndex(l2, s2);
      this.sfBandIndex[3] = new ScaleFactorBandIndex(l3, s3);
      this.sfBandIndex[4] = new ScaleFactorBandIndex(l4, s4);
      this.sfBandIndex[5] = new ScaleFactorBandIndex(l5, s5);
      this.sfBandIndex[6] = new ScaleFactorBandIndex(l6, s6);
      this.sfBandIndex[7] = new ScaleFactorBandIndex(l7, s7);
      this.sfBandIndex[8] = new ScaleFactorBandIndex(l8, s8);
      if (reorder_table == null) {
         reorder_table = new int[9][];

         for (int i = 0; i < 9; i++) {
            reorder_table[i] = reorder(this.sfBandIndex[i].s);
         }
      }

      int[] longBands = new int[]{0, 6, 11, 16, 21};
      int[] shortBands = new int[]{0, 6, 12};
      this.scaleFactorTable = new ScaleFactorTable(this, longBands, shortBands);
      this.scalefac_buffer = new int[54];
      this.bitstream = bitstream;
      this.header = header;
      this.filter1 = filtera;
      this.filter2 = filterb;
      this.obuffer = obuffer;
      this.which_channels = ch;
      this.frame_start = 0;
      this.channels = this.header.mode() == 3 ? 1 : 2;
      this.max_gr = this.header.version() == 1 ? 2 : 1;
      this.sfreq = this.header.sampleFrequency() + (this.header.version() == 1 ? 3 : (this.header.version() == 2 ? 6 : 0));
      if (this.channels == 2) {
         switch (this.which_channels) {
            case 1:
            case 3:
               this.last_channel = 0;
               this.first_channel = 0;
               break;
            case 2:
               this.last_channel = 1;
               this.first_channel = 1;
               break;
            default:
               this.first_channel = 0;
               this.last_channel = 1;
         }
      } else {
         this.last_channel = 0;
         this.first_channel = 0;
      }

      for (int i = 0; i < 2; i++) {
         for (int j = 0; j < 576; j++) {
            this.prevblck[i][j] = 0.0F;
         }
      }

      this.nonzero[1] = 576;
      this.nonzero[0] = 576;
      this.bitReserve = new BitReserve();
      this.sideInfo = new SideInfo();
   }

   public void seek_notify() {
      this.frame_start = 0;

      for (int i = 0; i < 2; i++) {
         for (int j = 0; j < 576; j++) {
            this.prevblck[i][j] = 0.0F;
         }
      }

      this.bitReserve = new BitReserve();
   }

   @Override
   public void decodeFrame() {
      this.decode();
   }

   public void decode() {
      int slots = this.header.slots();
      this.get_side_info();

      for (int i = 0; i < slots; i++) {
         this.bitReserve.hputbuf(this.bitstream.getBits(8));
      }

      int mainDataEnd = this.bitReserve.hsstell() >>> 3;
      int bitsLeft = this.bitReserve.hsstell() & 7;
      if (bitsLeft != 0) {
         this.bitReserve.hgetbits(8 - bitsLeft);
         mainDataEnd++;
      }

      int bytesToDiscard = this.frame_start - mainDataEnd - this.sideInfo.main_data_begin;
      this.frame_start += slots;
      if (bytesToDiscard >= 0) {
         if (mainDataEnd > 4096) {
            this.frame_start -= 4096;
            this.bitReserve.rewindNbytes();
         }

         while (bytesToDiscard > 0) {
            this.bitReserve.hgetbits(8);
            bytesToDiscard--;
         }

         for (int i = 0; i < this.max_gr; i++) {
            for (int j = 0; j < this.channels; j++) {
               this.part2_start = this.bitReserve.hsstell();
               if (this.header.version() == 1) {
                  this.get_scale_factors(j, i);
               } else {
                  this.get_LSF_scale_factors(j, i);
               }

               this.huffman_decode(j, i);
               this.dequantize_sample(this.ro[j], j, i);
            }

            this.stereo(i);
            if (this.which_channels == 3 && this.channels > 1) {
               this.do_downmix();
            }

            for (int j = this.first_channel; j <= this.last_channel; j++) {
               this.reorder(this.lr[j], j, i);
               this.antialias(j, i);
               this.hybrid(j, i);

               for (int k = 18; k < 576; k += 36) {
                  for (int i2 = 1; i2 < 18; i2 += 2) {
                     this.out_1d[k + i2] = -this.out_1d[k + i2];
                  }
               }

               if (j != 0 && this.which_channels != 2) {
                  for (int k = 0; k < 18; k++) {
                     int sb2 = 0;

                     for (int i4 = 0; i4 < 576; i4 += 18) {
                        this.samples2[sb2] = this.out_1d[i4 + k];
                        sb2++;
                     }

                     this.filter2.input_samples(this.samples2);
                     this.filter2.calculate_pcm_samples(this.obuffer);
                  }
               } else {
                  for (int k = 0; k < 18; k++) {
                     int sb = 0;

                     for (int i3 = 0; i3 < 576; i3 += 18) {
                        this.samples1[sb] = this.out_1d[i3 + k];
                        sb++;
                     }

                     this.filter1.input_samples(this.samples1);
                     this.filter1.calculate_pcm_samples(this.obuffer);
                  }
               }
            }
         }

         this.counter++;
         this.obuffer.write_buffer();
      }
   }

   private boolean get_side_info() {
      if (this.header.version() == 1) {
         this.sideInfo.main_data_begin = this.bitstream.getBits(9);
         this.sideInfo.private_bits = this.channels == 1 ? this.bitstream.getBits(5) : this.bitstream.getBits(3);

         for (int i = 0; i < this.channels; i++) {
            this.sideInfo.ch[i].scfsi[0] = this.bitstream.getBits(1);
            this.sideInfo.ch[i].scfsi[1] = this.bitstream.getBits(1);
            this.sideInfo.ch[i].scfsi[2] = this.bitstream.getBits(1);
            this.sideInfo.ch[i].scfsi[3] = this.bitstream.getBits(1);
         }

         for (int i = 0; i < 2; i++) {
            for (int j = 0; j < this.channels; j++) {
               this.sideInfo.ch[j].gr[i].part2_3_length = this.bitstream.getBits(12);
               this.sideInfo.ch[j].gr[i].big_values = this.bitstream.getBits(9);
               this.sideInfo.ch[j].gr[i].global_gain = this.bitstream.getBits(8);
               this.sideInfo.ch[j].gr[i].scalefac_compress = this.bitstream.getBits(4);
               this.sideInfo.ch[j].gr[i].window_switching_flag = this.bitstream.getBits(1);
               if (this.sideInfo.ch[j].gr[i].window_switching_flag != 0) {
                  this.sideInfo.ch[j].gr[i].block_type = this.bitstream.getBits(2);
                  this.sideInfo.ch[j].gr[i].mixed_block_flag = this.bitstream.getBits(1);
                  this.sideInfo.ch[j].gr[i].table_select[0] = this.bitstream.getBits(5);
                  this.sideInfo.ch[j].gr[i].table_select[1] = this.bitstream.getBits(5);
                  this.sideInfo.ch[j].gr[i].subblock_gain[0] = this.bitstream.getBits(3);
                  this.sideInfo.ch[j].gr[i].subblock_gain[1] = this.bitstream.getBits(3);
                  this.sideInfo.ch[j].gr[i].subblock_gain[2] = this.bitstream.getBits(3);
                  if (this.sideInfo.ch[j].gr[i].block_type == 0) {
                     return false;
                  }

                  this.sideInfo.ch[j].gr[i].region0_count = this.sideInfo.ch[j].gr[i].block_type == 2 && this.sideInfo.ch[j].gr[i].mixed_block_flag == 0
                     ? 8
                     : 7;
                  this.sideInfo.ch[j].gr[i].region1_count = 20 - this.sideInfo.ch[j].gr[i].region0_count;
               } else {
                  this.sideInfo.ch[j].gr[i].table_select[0] = this.bitstream.getBits(5);
                  this.sideInfo.ch[j].gr[i].table_select[1] = this.bitstream.getBits(5);
                  this.sideInfo.ch[j].gr[i].table_select[2] = this.bitstream.getBits(5);
                  this.sideInfo.ch[j].gr[i].region0_count = this.bitstream.getBits(4);
                  this.sideInfo.ch[j].gr[i].region1_count = this.bitstream.getBits(3);
                  this.sideInfo.ch[j].gr[i].block_type = 0;
               }

               this.sideInfo.ch[j].gr[i].preflag = this.bitstream.getBits(1);
               this.sideInfo.ch[j].gr[i].scalefac_scale = this.bitstream.getBits(1);
               this.sideInfo.ch[j].gr[i].count1table_select = this.bitstream.getBits(1);
            }
         }
      } else {
         this.sideInfo.main_data_begin = this.bitstream.getBits(8);
         this.sideInfo.private_bits = this.channels == 1 ? this.bitstream.getBits(1) : this.bitstream.getBits(2);

         for (int i = 0; i < this.channels; i++) {
            this.sideInfo.ch[i].gr[0].part2_3_length = this.bitstream.getBits(12);
            this.sideInfo.ch[i].gr[0].big_values = this.bitstream.getBits(9);
            this.sideInfo.ch[i].gr[0].global_gain = this.bitstream.getBits(8);
            this.sideInfo.ch[i].gr[0].scalefac_compress = this.bitstream.getBits(9);
            this.sideInfo.ch[i].gr[0].window_switching_flag = this.bitstream.getBits(1);
            if (this.sideInfo.ch[i].gr[0].window_switching_flag != 0) {
               this.sideInfo.ch[i].gr[0].block_type = this.bitstream.getBits(2);
               this.sideInfo.ch[i].gr[0].mixed_block_flag = this.bitstream.getBits(1);
               this.sideInfo.ch[i].gr[0].table_select[0] = this.bitstream.getBits(5);
               this.sideInfo.ch[i].gr[0].table_select[1] = this.bitstream.getBits(5);
               this.sideInfo.ch[i].gr[0].subblock_gain[0] = this.bitstream.getBits(3);
               this.sideInfo.ch[i].gr[0].subblock_gain[1] = this.bitstream.getBits(3);
               this.sideInfo.ch[i].gr[0].subblock_gain[2] = this.bitstream.getBits(3);
               if (this.sideInfo.ch[i].gr[0].block_type == 0) {
                  return false;
               }

               if (this.sideInfo.ch[i].gr[0].block_type == 2 && this.sideInfo.ch[i].gr[0].mixed_block_flag == 0) {
                  this.sideInfo.ch[i].gr[0].region0_count = 8;
               } else {
                  this.sideInfo.ch[i].gr[0].region0_count = 7;
                  this.sideInfo.ch[i].gr[0].region1_count = 20 - this.sideInfo.ch[i].gr[0].region0_count;
               }
            } else {
               this.sideInfo.ch[i].gr[0].table_select[0] = this.bitstream.getBits(5);
               this.sideInfo.ch[i].gr[0].table_select[1] = this.bitstream.getBits(5);
               this.sideInfo.ch[i].gr[0].table_select[2] = this.bitstream.getBits(5);
               this.sideInfo.ch[i].gr[0].region0_count = this.bitstream.getBits(4);
               this.sideInfo.ch[i].gr[0].region1_count = this.bitstream.getBits(3);
               this.sideInfo.ch[i].gr[0].block_type = 0;
            }

            this.sideInfo.ch[i].gr[0].scalefac_scale = this.bitstream.getBits(1);
            this.sideInfo.ch[i].gr[0].count1table_select = this.bitstream.getBits(1);
         }
      }

      return true;
   }

   private void get_scale_factors(int ch, int gr) {
      GranuleInfo grInfo = this.sideInfo.ch[ch].gr[gr];
      int scaleComp = grInfo.scalefac_compress;
      int length0 = slen[0][scaleComp];
      int length1 = slen[1][scaleComp];
      if (grInfo.window_switching_flag != 0 && grInfo.block_type == 2) {
         if (grInfo.mixed_block_flag != 0) {
            for (int i = 0; i < 8; i++) {
               this.scalefac[ch].l[i] = this.bitReserve.hgetbits(slen[0][grInfo.scalefac_compress]);
            }

            for (int i = 3; i < 6; i++) {
               for (int j = 0; j < 3; j++) {
                  this.scalefac[ch].s[j][i] = this.bitReserve.hgetbits(slen[0][grInfo.scalefac_compress]);
               }
            }

            for (int i = 6; i < 12; i++) {
               for (int j = 0; j < 3; j++) {
                  this.scalefac[ch].s[j][i] = this.bitReserve.hgetbits(slen[1][grInfo.scalefac_compress]);
               }
            }

            int sfb = 12;

            for (int i = 0; i < 3; i++) {
               this.scalefac[ch].s[i][sfb] = 0;
            }
         } else {
            this.scalefac[ch].s[0][0] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].s[1][0] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].s[2][0] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].s[0][1] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].s[1][1] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].s[2][1] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].s[0][2] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].s[1][2] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].s[2][2] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].s[0][3] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].s[1][3] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].s[2][3] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].s[0][4] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].s[1][4] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].s[2][4] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].s[0][5] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].s[1][5] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].s[2][5] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].s[0][6] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].s[1][6] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].s[2][6] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].s[0][7] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].s[1][7] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].s[2][7] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].s[0][8] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].s[1][8] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].s[2][8] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].s[0][9] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].s[1][9] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].s[2][9] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].s[0][10] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].s[1][10] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].s[2][10] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].s[0][11] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].s[1][11] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].s[2][11] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].s[0][12] = 0;
            this.scalefac[ch].s[1][12] = 0;
            this.scalefac[ch].s[2][12] = 0;
         }
      } else {
         if (this.sideInfo.ch[ch].scfsi[0] == 0 || gr == 0) {
            this.scalefac[ch].l[0] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].l[1] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].l[2] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].l[3] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].l[4] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].l[5] = this.bitReserve.hgetbits(length0);
         }

         if (this.sideInfo.ch[ch].scfsi[1] == 0 || gr == 0) {
            this.scalefac[ch].l[6] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].l[7] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].l[8] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].l[9] = this.bitReserve.hgetbits(length0);
            this.scalefac[ch].l[10] = this.bitReserve.hgetbits(length0);
         }

         if (this.sideInfo.ch[ch].scfsi[2] == 0 || gr == 0) {
            this.scalefac[ch].l[11] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].l[12] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].l[13] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].l[14] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].l[15] = this.bitReserve.hgetbits(length1);
         }

         if (this.sideInfo.ch[ch].scfsi[3] == 0 || gr == 0) {
            this.scalefac[ch].l[16] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].l[17] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].l[18] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].l[19] = this.bitReserve.hgetbits(length1);
            this.scalefac[ch].l[20] = this.bitReserve.hgetbits(length1);
         }

         this.scalefac[ch].l[21] = 0;
         this.scalefac[ch].l[22] = 0;
      }
   }

   private void get_LSF_scale_data(int ch, int gr) {
      int modeExtension = this.header.modeExtension();
      int blockNumber = 0;
      GranuleInfo grInfo = this.sideInfo.ch[ch].gr[gr];
      int scalefacComp = grInfo.scalefac_compress;
      int blockTypeNumber = grInfo.block_type == 2 ? (grInfo.mixed_block_flag == 0 ? 1 : (grInfo.mixed_block_flag == 1 ? 2 : 0)) : 0;
      if (modeExtension != 1 && modeExtension != 3 || ch != 1) {
         if (scalefacComp < 400) {
            this.new_slen[0] = (scalefacComp >>> 4) / 5;
            this.new_slen[1] = (scalefacComp >>> 4) % 5;
            this.new_slen[2] = (scalefacComp & 15) >>> 2;
            this.new_slen[3] = scalefacComp & 3;
            this.sideInfo.ch[ch].gr[gr].preflag = 0;
            blockNumber = 0;
         } else if (scalefacComp < 500) {
            this.new_slen[0] = (scalefacComp - 400 >>> 2) / 5;
            this.new_slen[1] = (scalefacComp - 400 >>> 2) % 5;
            this.new_slen[2] = scalefacComp - 400 & 3;
            this.new_slen[3] = 0;
            this.sideInfo.ch[ch].gr[gr].preflag = 0;
            blockNumber = 1;
         } else if (scalefacComp < 512) {
            this.new_slen[0] = (scalefacComp - 500) / 3;
            this.new_slen[1] = (scalefacComp - 500) % 3;
            this.new_slen[2] = 0;
            this.new_slen[3] = 0;
            this.sideInfo.ch[ch].gr[gr].preflag = 1;
            blockNumber = 2;
         }
      }

      if ((modeExtension == 1 || modeExtension == 3) && ch == 1) {
         int intScalefacComp = scalefacComp >>> 1;
         if (intScalefacComp < 180) {
            this.new_slen[0] = intScalefacComp / 36;
            this.new_slen[1] = intScalefacComp % 36 / 6;
            this.new_slen[2] = intScalefacComp % 36 % 6;
            this.new_slen[3] = 0;
            this.sideInfo.ch[ch].gr[gr].preflag = 0;
            blockNumber = 3;
         } else if (intScalefacComp < 244) {
            this.new_slen[0] = (intScalefacComp - 180 & 63) >>> 4;
            this.new_slen[1] = (intScalefacComp - 180 & 15) >>> 2;
            this.new_slen[2] = intScalefacComp - 180 & 3;
            this.new_slen[3] = 0;
            this.sideInfo.ch[ch].gr[gr].preflag = 0;
            blockNumber = 4;
         } else if (intScalefacComp < 255) {
            this.new_slen[0] = (intScalefacComp - 244) / 3;
            this.new_slen[1] = (intScalefacComp - 244) % 3;
            this.new_slen[2] = 0;
            this.new_slen[3] = 0;
            this.sideInfo.ch[ch].gr[gr].preflag = 0;
            blockNumber = 5;
         }
      }

      for (int i = 0; i < 45; i++) {
         this.scalefac_buffer[i] = 0;
      }

      int bufferIndex = 0;

      for (int i = 0; i < 4; i++) {
         for (int j = 0; j < nr_of_sfb_block[blockNumber][blockTypeNumber][i]; j++) {
            this.scalefac_buffer[bufferIndex] = this.new_slen[i] == 0 ? 0 : this.bitReserve.hgetbits(this.new_slen[i]);
            bufferIndex++;
         }
      }
   }

   private void get_LSF_scale_factors(int ch, int gr) {
      int bufferIndex = 0;
      GranuleInfo grInfo = this.sideInfo.ch[ch].gr[gr];
      this.get_LSF_scale_data(ch, gr);
      if (grInfo.window_switching_flag == 0 || grInfo.block_type != 2) {
         for (int i = 0; i < 21; i++) {
            this.scalefac[ch].l[i] = this.scalefac_buffer[bufferIndex];
            bufferIndex++;
         }

         this.scalefac[ch].l[21] = 0;
         this.scalefac[ch].l[22] = 0;
      } else if (grInfo.mixed_block_flag != 0) {
         for (int i = 0; i < 8; i++) {
            this.scalefac[ch].l[i] = this.scalefac_buffer[bufferIndex];
            bufferIndex++;
         }

         for (int i = 3; i < 12; i++) {
            for (int j = 0; j < 3; j++) {
               this.scalefac[ch].s[j][i] = this.scalefac_buffer[bufferIndex];
               bufferIndex++;
            }
         }

         for (int i = 0; i < 3; i++) {
            this.scalefac[ch].s[i][12] = 0;
         }
      } else {
         for (int i = 0; i < 12; i++) {
            for (int j = 0; j < 3; j++) {
               this.scalefac[ch].s[j][i] = this.scalefac_buffer[bufferIndex];
               bufferIndex++;
            }
         }

         for (int i = 0; i < 3; i++) {
            this.scalefac[ch].s[i][12] = 0;
         }
      }
   }

   private void huffman_decode(int ch, int gr) {
      this.x[0] = 0;
      this.y[0] = 0;
      this.v[0] = 0;
      this.w[0] = 0;
      int part2And3End = this.part2_start + this.sideInfo.ch[ch].gr[gr].part2_3_length;
      int region2Start;
      int region1Start;
      if (this.sideInfo.ch[ch].gr[gr].window_switching_flag != 0 && this.sideInfo.ch[ch].gr[gr].block_type == 2) {
         region1Start = this.sfreq == 8 ? 72 : 36;
         region2Start = 576;
      } else {
         int region1Index = this.sideInfo.ch[ch].gr[gr].region0_count + 1;
         int region2Index = region1Index + this.sideInfo.ch[ch].gr[gr].region1_count + 1;
         if (region2Index > this.sfBandIndex[this.sfreq].l.length - 1) {
            region2Index = this.sfBandIndex[this.sfreq].l.length - 1;
         }

         region1Start = this.sfBandIndex[this.sfreq].l[region1Index];
         region2Start = this.sfBandIndex[this.sfreq].l[region2Index];
      }

      int index = 0;

      for (int i = 0; i < this.sideInfo.ch[ch].gr[gr].big_values << 1; i += 2) {
         HuffCodeTable.huffman_decoder(
            i < region1Start
               ? HuffCodeTable.ht[this.sideInfo.ch[ch].gr[gr].table_select[0]]
               : (
                  i < region2Start
                     ? HuffCodeTable.ht[this.sideInfo.ch[ch].gr[gr].table_select[1]]
                     : HuffCodeTable.ht[this.sideInfo.ch[ch].gr[gr].table_select[2]]
               ),
            this.x,
            this.y,
            this.v,
            this.w,
            this.bitReserve
         );
         this.is_1d[index++] = this.x[0];
         this.is_1d[index++] = this.y[0];
         this.CheckSumHuff = this.CheckSumHuff + this.x[0] + this.y[0];
      }

      HuffCodeTable count1Table = HuffCodeTable.ht[this.sideInfo.ch[ch].gr[gr].count1table_select + 32];

      int bitPosition;
      for (bitPosition = this.bitReserve.hsstell(); bitPosition < part2And3End && index < 576; bitPosition = this.bitReserve.hsstell()) {
         HuffCodeTable.huffman_decoder(count1Table, this.x, this.y, this.v, this.w, this.bitReserve);
         this.is_1d[index++] = this.v[0];
         this.is_1d[index++] = this.w[0];
         this.is_1d[index++] = this.x[0];
         this.is_1d[index++] = this.y[0];
         this.CheckSumHuff = this.CheckSumHuff + this.v[0] + this.w[0] + this.x[0] + this.y[0];
      }

      if (bitPosition > part2And3End) {
         this.bitReserve.rewindNbits(bitPosition - part2And3End);
         index -= 4;
      }

      int hsstell;
      if ((hsstell = this.bitReserve.hsstell()) < part2And3End) {
         this.bitReserve.hgetbits(part2And3End - hsstell);
      }

      this.nonzero[ch] = index < 576 ? index : 576;
      if (index < 0) {
         index = 0;
      }

      while (index < 576) {
         this.is_1d[index] = 0;
         index++;
      }
   }

   private void i_stereo_k_values(int isPos, int ioType, int i) {
      if (isPos == 0) {
         this.k[0][i] = 1.0F;
         this.k[1][i] = 1.0F;
      } else if ((isPos & 1) != 0) {
         this.k[0][i] = io[ioType][isPos + 1 >>> 1];
         this.k[1][i] = 1.0F;
      } else {
         this.k[0][i] = 1.0F;
         this.k[1][i] = io[ioType][isPos >>> 1];
      }
   }

   private void dequantize_sample(float[][] xr, int ch, int gr) {
      GranuleInfo grInfo = this.sideInfo.ch[ch].gr[gr];
      int cb = 0;
      int cbBegin = 0;
      int cbWidth = 0;
      int index = 0;
      int nextCbBoundary;
      if (grInfo.window_switching_flag == 0 || grInfo.block_type != 2) {
         nextCbBoundary = this.sfBandIndex[this.sfreq].l[1];
      } else if (grInfo.mixed_block_flag != 0) {
         nextCbBoundary = this.sfBandIndex[this.sfreq].l[1];
      } else {
         cbWidth = this.sfBandIndex[this.sfreq].s[1];
         nextCbBoundary = (cbWidth << 2) - cbWidth;
         cbBegin = 0;
      }

      float globalGain = (float)Math.pow(2.0, 0.25 * (grInfo.global_gain - 210.0));

      for (int i = 0; i < this.nonzero[ch]; i++) {
         int reste = i % 18;
         int quotien = (i - reste) / 18;
         if (this.is_1d[i] == 0) {
            xr[quotien][reste] = 0.0F;
         } else {
            int abv = this.is_1d[i];
            if (abv < t_43.length) {
               if (this.is_1d[i] > 0) {
                  xr[quotien][reste] = globalGain * t_43[abv];
               } else if (-abv < t_43.length) {
                  xr[quotien][reste] = -globalGain * t_43[-abv];
               } else {
                  xr[quotien][reste] = -globalGain * (float)Math.pow(-abv, 1.3333333333333333);
               }
            } else {
               xr[quotien][reste] = this.is_1d[i] > 0
                  ? globalGain * (float)Math.pow(abv, 1.3333333333333333)
                  : -globalGain * (float)Math.pow(-abv, 1.3333333333333333);
            }
         }
      }

      for (int i = 0; i < this.nonzero[ch]; i++) {
         int reste2 = i % 18;
         int quotien2 = (i - reste2) / 18;
         if (index == nextCbBoundary) {
            if (grInfo.window_switching_flag == 0 || grInfo.block_type != 2) {
               nextCbBoundary = this.sfBandIndex[this.sfreq].l[++cb + 1];
            } else if (grInfo.mixed_block_flag != 0) {
               if (index == this.sfBandIndex[this.sfreq].l[8]) {
                  int sfbStart = this.sfBandIndex[this.sfreq].s[4];
                  nextCbBoundary = (sfbStart << 2) - sfbStart;
                  cb = 3;
                  cbWidth = this.sfBandIndex[this.sfreq].s[4] - this.sfBandIndex[this.sfreq].s[3];
                  int sfbStart2 = this.sfBandIndex[this.sfreq].s[3];
                  cbBegin = (sfbStart2 << 2) - sfbStart2;
               } else if (index < this.sfBandIndex[this.sfreq].l[8]) {
                  nextCbBoundary = this.sfBandIndex[this.sfreq].l[++cb + 1];
               } else {
                  int sfbStart3 = this.sfBandIndex[this.sfreq].s[++cb + 1];
                  nextCbBoundary = (sfbStart3 << 2) - sfbStart3;
                  int sfbStart4 = this.sfBandIndex[this.sfreq].s[cb];
                  cbWidth = this.sfBandIndex[this.sfreq].s[cb + 1] - sfbStart4;
                  cbBegin = (sfbStart4 << 2) - sfbStart4;
               }
            } else {
               int sfbStart5 = this.sfBandIndex[this.sfreq].s[++cb + 1];
               nextCbBoundary = (sfbStart5 << 2) - sfbStart5;
               int sfbStart6 = this.sfBandIndex[this.sfreq].s[cb];
               cbWidth = this.sfBandIndex[this.sfreq].s[cb + 1] - sfbStart6;
               cbBegin = (sfbStart6 << 2) - sfbStart6;
            }
         }

         if (grInfo.window_switching_flag == 0
            || (grInfo.block_type != 2 || grInfo.mixed_block_flag != 0) && (grInfo.block_type != 2 || grInfo.mixed_block_flag == 0 || i < 36)) {
            int scaleFactor = this.scalefac[ch].l[cb];
            if (grInfo.preflag != 0) {
               scaleFactor += pretab[cb];
            }

            int gainIndex2 = scaleFactor << grInfo.scalefac_scale;
            float[] row2 = xr[quotien2];
            row2[reste2] *= two_to_negative_half_pow[gainIndex2];
         } else {
            int window = (index - cbBegin) / cbWidth;
            int scaleIndex = this.scalefac[ch].s[window][cb] << grInfo.scalefac_scale;
            int gainIndex = scaleIndex + (grInfo.subblock_gain[window] << 2);
            float[] row = xr[quotien2];
            row[reste2] *= two_to_negative_half_pow[gainIndex];
         }

         index++;
      }

      for (int i = this.nonzero[ch]; i < 576; i++) {
         int reste3 = i % 18;
         int quotien3 = (i - reste3) / 18;
         if (reste3 < 0) {
            reste3 = 0;
         }

         if (quotien3 < 0) {
            quotien3 = 0;
         }

         xr[quotien3][reste3] = 0.0F;
      }
   }

   private void reorder(float[][] xr, int ch, int gr) {
      GranuleInfo grInfo = this.sideInfo.ch[ch].gr[gr];
      if (grInfo.window_switching_flag != 0 && grInfo.block_type == 2) {
         for (int i = 0; i < 576; i++) {
            this.out_1d[i] = 0.0F;
         }

         if (grInfo.mixed_block_flag != 0) {
            for (int i = 0; i < 36; i++) {
               int reste = i % 18;
               int quotien = (i - reste) / 18;
               this.out_1d[i] = xr[quotien][reste];
            }

            for (int i = 3; i < 13; i++) {
               int sfbStart = this.sfBandIndex[this.sfreq].s[i];
               int sfbLines = this.sfBandIndex[this.sfreq].s[i + 1] - sfbStart;
               int lineIndex = (sfbStart << 2) - sfbStart;
               int freq = 0;

               for (int freq3 = 0; freq < sfbLines; freq3 += 3) {
                  int srcLine = lineIndex + freq;
                  int desLine = lineIndex + freq3;
                  int reste2 = srcLine % 18;
                  int quotien2 = (srcLine - reste2) / 18;
                  this.out_1d[desLine] = xr[quotien2][reste2];
                  int srcLine2 = srcLine + sfbLines;
                  int reste3 = srcLine2 % 18;
                  int quotien3 = (srcLine2 - reste3) / 18;
                  this.out_1d[++desLine] = xr[quotien3][reste3];
                  int srcLine3 = srcLine2 + sfbLines;
                  int reste4 = srcLine3 % 18;
                  int quotien4 = (srcLine3 - reste4) / 18;
                  this.out_1d[++desLine] = xr[quotien4][reste4];
                  freq++;
               }
            }
         } else {
            for (int i = 0; i < 576; i++) {
               int reorderIndex = reorder_table[this.sfreq][i];
               int reste5 = reorderIndex % 18;
               int quotien5 = (reorderIndex - reste5) / 18;
               this.out_1d[i] = xr[quotien5][reste5];
            }
         }
      } else {
         for (int i = 0; i < 576; i++) {
            int reste6 = i % 18;
            int quotien6 = (i - reste6) / 18;
            this.out_1d[i] = xr[quotien6][reste6];
         }
      }
   }

   private void stereo(int gr) {
      if (this.channels == 1) {
         for (int i = 0; i < 32; i++) {
            for (int j = 0; j < 18; j += 3) {
               this.lr[0][i][j] = this.ro[0][i][j];
               this.lr[0][i][j + 1] = this.ro[0][i][j + 1];
               this.lr[0][i][j + 2] = this.ro[0][i][j + 2];
            }
         }
      } else {
         GranuleInfo grInfo = this.sideInfo.ch[0].gr[gr];
         int modeExtension = this.header.modeExtension();
         boolean msStereo = this.header.mode() == 1 && (modeExtension & 2) != 0;
         boolean iStereo = this.header.mode() == 1 && (modeExtension & 1) != 0;
         boolean lsf = this.header.version() == 0 || this.header.version() == 2;
         int ioType = grInfo.scalefac_compress & 1;

         for (int i = 0; i < 576; i++) {
            this.is_pos[i] = 7;
            this.is_ratio[i] = 0.0F;
         }

         if (iStereo) {
            if (grInfo.window_switching_flag != 0 && grInfo.block_type == 2) {
               if (grInfo.mixed_block_flag != 0) {
                  int maxSfb = 0;

                  for (int i = 0; i < 3; i++) {
                     int sfbCnt = 2;

                     for (int j = 12; j >= 3; j--) {
                        int sfbStart = this.sfBandIndex[this.sfreq].s[j];
                        int sfbLines = this.sfBandIndex[this.sfreq].s[j + 1] - sfbStart;

                        for (int lineIndex = (sfbStart << 2) - sfbStart + (i + 1) * sfbLines - 1; sfbLines > 0; lineIndex--) {
                           if (this.ro[1][lineIndex / 18][lineIndex % 18] != 0.0F) {
                              sfbCnt = j;
                              j = -10;
                              sfbLines = -10;
                           }

                           sfbLines--;
                        }
                     }

                     int sfb = sfbCnt + 1;
                     if (sfb > maxSfb) {
                        maxSfb = sfb;
                     }

                     while (sfb < 12) {
                        int sfbStart2 = this.sfBandIndex[this.sfreq].s[sfb];
                        int lines2 = this.sfBandIndex[this.sfreq].s[sfb + 1] - sfbStart2;
                        int lineIndex2 = (sfbStart2 << 2) - sfbStart2 + i * lines2;

                        while (lines2 > 0) {
                           this.is_pos[lineIndex2] = this.scalefac[1].s[i][sfb];
                           if (this.is_pos[lineIndex2] != 7) {
                              if (lsf) {
                                 this.i_stereo_k_values(this.is_pos[lineIndex2], ioType, lineIndex2);
                              } else {
                                 this.is_ratio[lineIndex2] = TAN12[this.is_pos[lineIndex2]];
                              }
                           }

                           lineIndex2++;
                           lines2--;
                        }

                        sfb++;
                     }

                     int sfbStart3 = this.sfBandIndex[this.sfreq].s[10];
                     int sfbLines2 = this.sfBandIndex[this.sfreq].s[11] - sfbStart3;
                     int lineIndex3 = (sfbStart3 << 2) - sfbStart3 + i * sfbLines2;
                     int sfbStart4 = this.sfBandIndex[this.sfreq].s[11];
                     int lines = this.sfBandIndex[this.sfreq].s[12] - sfbStart4;
                     int lineIndex4 = (sfbStart4 << 2) - sfbStart4 + i * lines;

                     while (lines > 0) {
                        this.is_pos[lineIndex4] = this.is_pos[lineIndex3];
                        if (lsf) {
                           this.k[0][lineIndex4] = this.k[0][lineIndex3];
                           this.k[1][lineIndex4] = this.k[1][lineIndex3];
                        } else {
                           this.is_ratio[lineIndex4] = this.is_ratio[lineIndex3];
                        }

                        lineIndex4++;
                        lines--;
                     }
                  }

                  if (maxSfb <= 3) {
                     int window = 2;
                     int line = 17;
                     int lastLine = -1;

                     while (window >= 0) {
                        if (this.ro[1][window][line] != 0.0F) {
                           lastLine = (window << 4) + (window << 1) + line;
                           window = -1;
                        } else if (--line < 0) {
                           window--;
                           line = 17;
                        }
                     }

                     int sfb2 = 0;

                     while (this.sfBandIndex[this.sfreq].l[sfb2] <= lastLine) {
                        sfb2++;
                     }

                     int sfbStartLong = this.sfBandIndex[this.sfreq].l[sfb2];

                     for (int i = sfb2; i < 8; i++) {
                        for (int j = this.sfBandIndex[this.sfreq].l[i + 1] - this.sfBandIndex[this.sfreq].l[i]; j > 0; j--) {
                           this.is_pos[sfbStartLong] = this.scalefac[1].l[i];
                           if (this.is_pos[sfbStartLong] != 7) {
                              if (lsf) {
                                 this.i_stereo_k_values(this.is_pos[sfbStartLong], ioType, sfbStartLong);
                              } else {
                                 this.is_ratio[sfbStartLong] = TAN12[this.is_pos[sfbStartLong]];
                              }
                           }

                           sfbStartLong++;
                        }
                     }
                  }
               } else {
                  for (int i = 0; i < 3; i++) {
                     int sfbCnt2 = -1;

                     for (int j = 12; j >= 0; j--) {
                        int sfbStart5 = this.sfBandIndex[this.sfreq].s[j];
                        int sfbLines3 = this.sfBandIndex[this.sfreq].s[j + 1] - sfbStart5;

                        for (int lineIndex5 = (sfbStart5 << 2) - sfbStart5 + (i + 1) * sfbLines3 - 1; sfbLines3 > 0; lineIndex5--) {
                           if (this.ro[1][lineIndex5 / 18][lineIndex5 % 18] != 0.0F) {
                              sfbCnt2 = j;
                              j = -10;
                              sfbLines3 = -10;
                           }

                           sfbLines3--;
                        }
                     }

                     for (int j = sfbCnt2 + 1; j < 12; j++) {
                        int sfbStart6 = this.sfBandIndex[this.sfreq].s[j];
                        int lines4 = this.sfBandIndex[this.sfreq].s[j + 1] - sfbStart6;
                        int lineIndex6 = (sfbStart6 << 2) - sfbStart6 + i * lines4;

                        while (lines4 > 0) {
                           this.is_pos[lineIndex6] = this.scalefac[1].s[i][j];
                           if (this.is_pos[lineIndex6] != 7) {
                              if (lsf) {
                                 this.i_stereo_k_values(this.is_pos[lineIndex6], ioType, lineIndex6);
                              } else {
                                 this.is_ratio[lineIndex6] = TAN12[this.is_pos[lineIndex6]];
                              }
                           }

                           lineIndex6++;
                           lines4--;
                        }
                     }

                     int sfbStart7 = this.sfBandIndex[this.sfreq].s[10];
                     int sfbStart8 = this.sfBandIndex[this.sfreq].s[11];
                     int lines5 = sfbStart8 - sfbStart7;
                     int lineIndex7 = (sfbStart7 << 2) - sfbStart7 + i * lines5;
                     int lines3 = this.sfBandIndex[this.sfreq].s[12] - sfbStart8;
                     int lineIndex8 = (sfbStart8 << 2) - sfbStart8 + i * lines3;

                     while (lines3 > 0) {
                        this.is_pos[lineIndex8] = this.is_pos[lineIndex7];
                        if (lsf) {
                           this.k[0][lineIndex8] = this.k[0][lineIndex7];
                           this.k[1][lineIndex8] = this.k[1][lineIndex7];
                        } else {
                           this.is_ratio[lineIndex8] = this.is_ratio[lineIndex7];
                        }

                        lineIndex8++;
                        lines3--;
                     }
                  }
               }
            } else {
               int sb = 31;
               int ss = 17;
               int lastLine2 = 0;

               while (sb >= 0) {
                  if (this.ro[1][sb][ss] != 0.0F) {
                     lastLine2 = (sb << 4) + (sb << 1) + ss;
                     sb = -1;
                  } else if (--ss < 0) {
                     sb--;
                     ss = 17;
                  }
               }

               int sfb3 = 0;

               while (this.sfBandIndex[this.sfreq].l[sfb3] <= lastLine2) {
                  sfb3++;
               }

               int sfbStartLong2 = this.sfBandIndex[this.sfreq].l[sfb3];

               for (int i = sfb3; i < 21; i++) {
                  for (int j = this.sfBandIndex[this.sfreq].l[i + 1] - this.sfBandIndex[this.sfreq].l[i]; j > 0; j--) {
                     this.is_pos[sfbStartLong2] = this.scalefac[1].l[i];
                     if (this.is_pos[sfbStartLong2] != 7) {
                        if (lsf) {
                           this.i_stereo_k_values(this.is_pos[sfbStartLong2], ioType, sfbStartLong2);
                        } else {
                           this.is_ratio[sfbStartLong2] = TAN12[this.is_pos[sfbStartLong2]];
                        }
                     }

                     sfbStartLong2++;
                  }
               }

               int sfbStartLong3 = this.sfBandIndex[this.sfreq].l[20];

               for (int i = 576 - this.sfBandIndex[this.sfreq].l[21]; i > 0 && sfbStartLong2 < 576; i--) {
                  this.is_pos[sfbStartLong2] = this.is_pos[sfbStartLong3];
                  if (lsf) {
                     this.k[0][sfbStartLong2] = this.k[0][sfbStartLong3];
                     this.k[1][sfbStartLong2] = this.k[1][sfbStartLong3];
                  } else {
                     this.is_ratio[sfbStartLong2] = this.is_ratio[sfbStartLong3];
                  }

                  sfbStartLong2++;
               }
            }
         }

         int line2 = 0;

         for (int i = 0; i < 32; i++) {
            for (int j = 0; j < 18; j++) {
               if (this.is_pos[line2] == 7) {
                  if (msStereo) {
                     this.lr[0][i][j] = (this.ro[0][i][j] + this.ro[1][i][j]) * 0.70710677F;
                     this.lr[1][i][j] = (this.ro[0][i][j] - this.ro[1][i][j]) * 0.70710677F;
                  } else {
                     this.lr[0][i][j] = this.ro[0][i][j];
                     this.lr[1][i][j] = this.ro[1][i][j];
                  }
               } else if (iStereo) {
                  if (lsf) {
                     this.lr[0][i][j] = this.ro[0][i][j] * this.k[0][line2];
                     this.lr[1][i][j] = this.ro[0][i][j] * this.k[1][line2];
                  } else {
                     this.lr[1][i][j] = this.ro[0][i][j] / (1.0F + this.is_ratio[line2]);
                     this.lr[0][i][j] = this.lr[1][i][j] * this.is_ratio[line2];
                  }
               }

               line2++;
            }
         }
      }
   }

   private void antialias(int ch, int gr) {
      GranuleInfo grInfo = this.sideInfo.ch[ch].gr[gr];
      if (grInfo.window_switching_flag == 0 || grInfo.block_type != 2 || grInfo.mixed_block_flag != 0) {
         int limit = grInfo.window_switching_flag != 0 && grInfo.mixed_block_flag != 0 && grInfo.block_type == 2 ? 18 : 558;

         for (int i = 0; i < limit; i += 18) {
            for (int j = 0; j < 8; j++) {
               int src = i + 17 - j;
               int dest = i + 18 + j;
               float bu = this.out_1d[src];
               float bd = this.out_1d[dest];
               this.out_1d[src] = bu * cs[j] - bd * ca[j];
               this.out_1d[dest] = bd * cs[j] + bu * ca[j];
            }
         }
      }
   }

   private void hybrid(int ch, int gr) {
      GranuleInfo grInfo = this.sideInfo.ch[ch].gr[gr];

      for (int i = 0; i < 576; i += 18) {
         int blockType = grInfo.window_switching_flag != 0 && grInfo.mixed_block_flag != 0 && i < 36 ? 0 : grInfo.block_type;
         float[] tsOut = this.out_1d;

         for (int j = 0; j < 18; j++) {
            this.tsOutCopy[j] = tsOut[j + i];
         }

         this.inv_mdct(this.tsOutCopy, this.rawout, blockType);

         for (int j = 0; j < 18; j++) {
            tsOut[j + i] = this.tsOutCopy[j];
         }

         float[][] prevblck2 = this.prevblck;
         tsOut[0 + i] = this.rawout[0] + prevblck2[ch][i + 0];
         prevblck2[ch][i + 0] = this.rawout[18];
         tsOut[1 + i] = this.rawout[1] + prevblck2[ch][i + 1];
         prevblck2[ch][i + 1] = this.rawout[19];
         tsOut[2 + i] = this.rawout[2] + prevblck2[ch][i + 2];
         prevblck2[ch][i + 2] = this.rawout[20];
         tsOut[3 + i] = this.rawout[3] + prevblck2[ch][i + 3];
         prevblck2[ch][i + 3] = this.rawout[21];
         tsOut[4 + i] = this.rawout[4] + prevblck2[ch][i + 4];
         prevblck2[ch][i + 4] = this.rawout[22];
         tsOut[5 + i] = this.rawout[5] + prevblck2[ch][i + 5];
         prevblck2[ch][i + 5] = this.rawout[23];
         tsOut[6 + i] = this.rawout[6] + prevblck2[ch][i + 6];
         prevblck2[ch][i + 6] = this.rawout[24];
         tsOut[7 + i] = this.rawout[7] + prevblck2[ch][i + 7];
         prevblck2[ch][i + 7] = this.rawout[25];
         tsOut[8 + i] = this.rawout[8] + prevblck2[ch][i + 8];
         prevblck2[ch][i + 8] = this.rawout[26];
         tsOut[9 + i] = this.rawout[9] + prevblck2[ch][i + 9];
         prevblck2[ch][i + 9] = this.rawout[27];
         tsOut[10 + i] = this.rawout[10] + prevblck2[ch][i + 10];
         prevblck2[ch][i + 10] = this.rawout[28];
         tsOut[11 + i] = this.rawout[11] + prevblck2[ch][i + 11];
         prevblck2[ch][i + 11] = this.rawout[29];
         tsOut[12 + i] = this.rawout[12] + prevblck2[ch][i + 12];
         prevblck2[ch][i + 12] = this.rawout[30];
         tsOut[13 + i] = this.rawout[13] + prevblck2[ch][i + 13];
         prevblck2[ch][i + 13] = this.rawout[31];
         tsOut[14 + i] = this.rawout[14] + prevblck2[ch][i + 14];
         prevblck2[ch][i + 14] = this.rawout[32];
         tsOut[15 + i] = this.rawout[15] + prevblck2[ch][i + 15];
         prevblck2[ch][i + 15] = this.rawout[33];
         tsOut[16 + i] = this.rawout[16] + prevblck2[ch][i + 16];
         prevblck2[ch][i + 16] = this.rawout[34];
         tsOut[17 + i] = this.rawout[17] + prevblck2[ch][i + 17];
         prevblck2[ch][i + 17] = this.rawout[35];
      }
   }

   private void do_downmix() {
      for (int i = 0; i < 18; i++) {
         for (int j = 0; j < 18; j += 3) {
            this.lr[0][i][j] = (this.lr[0][i][j] + this.lr[1][i][j]) * 0.5F;
            this.lr[0][i][j + 1] = (this.lr[0][i][j + 1] + this.lr[1][i][j + 1]) * 0.5F;
            this.lr[0][i][j + 2] = (this.lr[0][i][j + 2] + this.lr[1][i][j + 2]) * 0.5F;
         }
      }
   }

   public void inv_mdct(float[] in, float[] out, int blockType) {
      if (blockType == 2) {
         out[0] = 0.0F;
         out[1] = 0.0F;
         out[2] = 0.0F;
         out[3] = 0.0F;
         out[4] = 0.0F;
         out[5] = 0.0F;
         out[6] = 0.0F;
         out[7] = 0.0F;
         out[8] = 0.0F;
         out[9] = 0.0F;
         out[10] = 0.0F;
         out[11] = 0.0F;
         out[12] = 0.0F;
         out[13] = 0.0F;
         out[14] = 0.0F;
         out[15] = 0.0F;
         out[16] = 0.0F;
         out[17] = 0.0F;
         out[18] = 0.0F;
         out[19] = 0.0F;
         out[20] = 0.0F;
         out[21] = 0.0F;
         out[22] = 0.0F;
         out[23] = 0.0F;
         out[24] = 0.0F;
         out[25] = 0.0F;
         out[26] = 0.0F;
         out[27] = 0.0F;
         out[28] = 0.0F;
         out[29] = 0.0F;
         out[30] = 0.0F;
         out[31] = 0.0F;
         out[32] = 0.0F;
         out[33] = 0.0F;
         out[34] = 0.0F;
         out[35] = 0.0F;
         int t0 = 0;

         for (int i = 0; i < 3; i++) {
            in[15 + i] = in[15 + i] + in[12 + i];
            in[12 + i] = in[12 + i] + in[9 + i];
            in[9 + i] = in[9 + i] + in[6 + i];
            in[6 + i] = in[6 + i] + in[3 + i];
            in[3 + i] = in[3 + i] + in[0 + i];
            in[15 + i] = in[15 + i] + in[9 + i];
            in[9 + i] = in[9 + i] + in[3 + i];
            float t8 = in[12 + i] * 0.5F;
            float t9 = in[6 + i] * 0.8660254F;
            float t10 = in[0 + i] + t8;
            float t11 = in[0 + i] - in[12 + i];
            float t12 = t10 + t9;
            float t13 = t10 - t9;
            float t14 = in[15 + i] * 0.5F;
            float t15 = in[9 + i] * 0.8660254F;
            float t16 = in[3 + i] + t14;
            float t17 = in[3 + i] - in[15 + i];
            float t18 = t16 + t15;
            float t19 = t16 - t15;
            float t20 = t19 * 1.9318516F;
            float t21 = t17 * 0.70710677F;
            float t22 = t18 * 0.5176381F;
            float t23 = t12 + t22;
            float t24 = t12 - t22;
            float t25 = t11 + t21;
            float t26 = t11 - t21;
            float t27 = t13 + t20;
            float t28 = t13 - t20;
            float t29 = t23 * 0.5043145F;
            float t30 = t25 * 0.5411961F;
            float t31 = t27 * 0.6302362F;
            float t32 = t28 * 0.8213398F;
            float t33 = t26 * 1.306563F;
            float t34 = t24 * 3.830649F;
            float t35 = -t29 * 0.7933533F;
            float t36 = -t29 * 0.6087614F;
            float t37 = -t30 * 0.9238795F;
            float t38 = -t30 * 0.38268343F;
            float t39 = -t31 * 0.9914449F;
            float t40 = -t31 * 0.13052619F;
            float t41 = t33 * 0.38268343F;
            float t42 = t34 * 0.6087614F;
            float t43 = -t34 * 0.7933533F;
            float t44 = -t33 * 0.9238795F;
            float t45 = -t32 * 0.9914449F;
            float t46 = t32 * 0.13052619F;
            out[t0 + 6] = out[t0 + 6] + t46;
            out[t0 + 7] = out[t0 + 7] + t41;
            out[t0 + 8] = out[t0 + 8] + t42;
            out[t0 + 9] = out[t0 + 9] + t43;
            out[t0 + 10] = out[t0 + 10] + t44;
            out[t0 + 11] = out[t0 + 11] + t45;
            out[t0 + 12] = out[t0 + 12] + t39;
            out[t0 + 13] = out[t0 + 13] + t37;
            out[t0 + 14] = out[t0 + 14] + t35;
            out[t0 + 15] = out[t0 + 15] + t36;
            out[t0 + 16] = out[t0 + 16] + t38;
            out[t0 + 17] = out[t0 + 17] + t40;
            t0 += 6;
         }
      } else {
         in[17] += in[16];
         in[16] += in[15];
         in[15] += in[14];
         in[14] += in[13];
         in[13] += in[12];
         in[12] += in[11];
         in[11] += in[10];
         in[10] += in[9];
         in[9] += in[8];
         in[8] += in[7];
         in[7] += in[6];
         in[6] += in[5];
         in[5] += in[4];
         in[4] += in[3];
         in[3] += in[2];
         in[2] += in[1];
         in[1] += in[0];
         in[17] += in[15];
         in[15] += in[13];
         in[13] += in[11];
         in[11] += in[9];
         in[9] += in[7];
         in[7] += in[5];
         in[5] += in[3];
         in[3] += in[1];
         float t8 = in[0] + in[0];
         float t59 = t8 + in[12];
         float t60 = t59 + in[4] * 1.8793852F + in[8] * 1.5320889F + in[16] * 0.34729636F;
         float t61 = t8 + in[4] - in[8] - in[12] - in[12] - in[16];
         float t62 = t59 - in[4] * 0.34729636F - in[8] * 1.8793852F + in[16] * 1.5320889F;
         float t63 = t59 - in[4] * 1.5320889F + in[8] * 0.34729636F - in[16] * 1.8793852F;
         float t64 = in[0] - in[4] + in[8] - in[12] + in[16];
         float t65 = in[6] * 1.7320508F;
         float t66 = in[2] * 1.9696155F + t65 + in[10] * 1.2855753F + in[14] * 0.6840403F;
         float t67 = (in[2] - in[10] - in[14]) * 1.7320508F;
         float t68 = in[2] * 1.2855753F - t65 - in[10] * 0.6840403F + in[14] * 1.9696155F;
         float t69 = in[2] * 0.6840403F - t65 + in[10] * 1.9696155F - in[14] * 1.2855753F;
         float t70 = in[1] + in[1];
         float t71 = t70 + in[13];
         float t72 = t71 + in[5] * 1.8793852F + in[9] * 1.5320889F + in[17] * 0.34729636F;
         float t73 = t70 + in[5] - in[9] - in[13] - in[13] - in[17];
         float t74 = t71 - in[5] * 0.34729636F - in[9] * 1.8793852F + in[17] * 1.5320889F;
         float t75 = t71 - in[5] * 1.5320889F + in[9] * 0.34729636F - in[17] * 1.8793852F;
         float t76 = (in[1] - in[5] + in[9] - in[13] + in[17]) * 0.70710677F;
         float t77 = in[7] * 1.7320508F;
         float t78 = in[3] * 1.9696155F + t77 + in[11] * 1.2855753F + in[15] * 0.6840403F;
         float t79 = (in[3] - in[11] - in[15]) * 1.7320508F;
         float t80 = in[3] * 1.2855753F - t77 - in[11] * 0.6840403F + in[15] * 1.9696155F;
         float t81 = in[3] * 0.6840403F - t77 + in[11] * 1.9696155F - in[15] * 1.2855753F;
         float t82 = t60 + t66;
         float t83 = (t72 + t78) * 0.5019099F;
         float t84 = t82 + t83;
         float t85 = t82 - t83;
         float t86 = t61 + t67;
         float t87 = (t73 + t79) * 0.5176381F;
         float t88 = t86 + t87;
         float t89 = t86 - t87;
         float t90 = t62 + t68;
         float t91 = (t74 + t80) * 0.55168897F;
         float t92 = t90 + t91;
         float t93 = t90 - t91;
         float t94 = t63 + t69;
         float t95 = (t75 + t81) * 0.61038727F;
         float t96 = t94 + t95;
         float t97 = t94 - t95;
         float t98 = t64 + t76;
         float t99 = t64 - t76;
         float t100 = t63 - t69;
         float t101 = (t75 - t81) * 0.8717234F;
         float t102 = t100 + t101;
         float t103 = t100 - t101;
         float t104 = t62 - t68;
         float t105 = (t74 - t80) * 1.1831008F;
         float t106 = t104 + t105;
         float t107 = t104 - t105;
         float t108 = t61 - t67;
         float t109 = (t73 - t79) * 1.9318516F;
         float t110 = t108 + t109;
         float t111 = t108 - t109;
         float t112 = t60 - t66;
         float t113 = (t72 - t78) * 5.7368565F;
         float t114 = t112 + t113;
         float t115 = t112 - t113;
         float[] window = win[blockType];
         out[0] = -t115 * window[0];
         out[1] = -t111 * window[1];
         out[2] = -t107 * window[2];
         out[3] = -t103 * window[3];
         out[4] = -t99 * window[4];
         out[5] = -t97 * window[5];
         out[6] = -t93 * window[6];
         out[7] = -t89 * window[7];
         out[8] = -t85 * window[8];
         out[9] = t85 * window[9];
         out[10] = t89 * window[10];
         out[11] = t93 * window[11];
         out[12] = t97 * window[12];
         out[13] = t99 * window[13];
         out[14] = t103 * window[14];
         out[15] = t107 * window[15];
         out[16] = t111 * window[16];
         out[17] = t115 * window[17];
         out[18] = t114 * window[18];
         out[19] = t110 * window[19];
         out[20] = t106 * window[20];
         out[21] = t102 * window[21];
         out[22] = t98 * window[22];
         out[23] = t96 * window[23];
         out[24] = t92 * window[24];
         out[25] = t88 * window[25];
         out[26] = t84 * window[26];
         out[27] = t84 * window[27];
         out[28] = t88 * window[28];
         out[29] = t92 * window[29];
         out[30] = t96 * window[30];
         out[31] = t98 * window[31];
         out[32] = t102 * window[32];
         out[33] = t106 * window[33];
         out[34] = t110 * window[34];
         out[35] = t114 * window[35];
      }
   }

   private static float[] create_t_43() {
      float[] t43 = new float[8192];

      for (int i = 0; i < 8192; i++) {
         t43[i] = (float)Math.pow(i, 1.3333333333333333);
      }

      return t43;
   }

   public static int[] reorder(int[] scalefacBand) {
      int index = 0;
      int[] ix = new int[576];

      for (int i = 0; i < 13; i++) {
         int start = scalefacBand[i];
         int end = scalefacBand[i + 1];

         for (int j = 0; j < 3; j++) {
            for (int k = start; k < end; k++) {
               ix[3 * k + j] = index++;
            }
         }
      }

      return ix;
   }
}
