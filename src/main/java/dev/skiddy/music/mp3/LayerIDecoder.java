package dev.skiddy.music.mp3;

public class LayerIDecoder implements FrameDecoder {
   public Bitstream bitstream;
   public Header header;
   public SynthesisFilter filter1;
   public SynthesisFilter filter2;
   public Obuffer obuffer;
   public int which_channels;
   public int mode;
   public int num_subbands;
   public Subband[] subbands;
   public Crc16 crc16 = new Crc16();

   public void create(Bitstream bitstream, Header header, SynthesisFilter filter1, SynthesisFilter filter2, Obuffer obuffer) {
      int channels = 0;
      this.bitstream = bitstream;
      this.header = header;
      this.filter1 = filter1;
      this.filter2 = filter2;
      this.obuffer = obuffer;
      this.which_channels = channels;
   }

   @Override
   public void decodeFrame() throws DecoderException {
      this.num_subbands = this.header.numberOfSubbands();
      this.subbands = new Subband[32];
      this.mode = this.header.mode();
      this.createSubbands();
      this.readAllocation();
      this.readScaleFactorSelection();
      if (this.crc16 != null || this.header.checksumOk()) {
         this.readScaleFactors();
         this.readSampleData();
      }
   }

   public void createSubbands() {
      if (this.mode == 3) {
         for (int i = 0; i < this.num_subbands; i++) {
            this.subbands[i] = new SubbandLayer1(i);
         }
      } else if (this.mode == 1) {
         int subbandnumber;
         for (subbandnumber = 0; subbandnumber < this.header.intensityStereoBound(); subbandnumber++) {
            this.subbands[subbandnumber] = new SubbandLayer1Stereo(subbandnumber);
         }

         while (subbandnumber < this.num_subbands) {
            this.subbands[subbandnumber] = new SubbandLayer1IntensityStereo(subbandnumber);
            subbandnumber++;
         }
      } else {
         for (int i = 0; i < this.num_subbands; i++) {
            this.subbands[i] = new SubbandLayer1Stereo(i);
         }
      }
   }

   public void readAllocation() throws DecoderException {
      for (int i = 0; i < this.num_subbands; i++) {
         this.subbands[i].read_allocation(this.bitstream, this.header, this.crc16);
      }
   }

   public void readScaleFactorSelection() {
   }

   public void readScaleFactors() {
      for (int i = 0; i < this.num_subbands; i++) {
         this.subbands[i].read_scalefactor(this.bitstream, this.header);
      }
   }

   public void readSampleData() {
      boolean readReady = false;
      boolean writeReady = false;
      int mode = this.header.mode();

      do {
         for (int i = 0; i < this.num_subbands; i++) {
            readReady = this.subbands[i].read_sampledata(this.bitstream);
         }

         do {
            for (int i = 0; i < this.num_subbands; i++) {
               writeReady = this.subbands[i].put_next_sample(this.which_channels, this.filter1, this.filter2);
            }

            this.filter1.calculate_pcm_samples(this.obuffer);
            if (this.which_channels == 0 && mode != 3) {
               this.filter2.calculate_pcm_samples(this.obuffer);
            }
         } while (!writeReady);
      } while (!readReady);
   }
}
