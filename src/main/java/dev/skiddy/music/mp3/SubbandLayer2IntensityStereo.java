package dev.skiddy.music.mp3;

public class SubbandLayer2IntensityStereo extends SubbandLayer2 {
   public int channel2_scfsi;
   public float channel2_scalefactor1;
   public float channel2_scalefactor2;
   public float channel2_scalefactor3;

   public SubbandLayer2IntensityStereo(int subbandnumber) {
      super(subbandnumber);
   }

   @Override
   public void read_allocation(Bitstream bitstream, Header header, Crc16 crc16) {
      super.read_allocation(bitstream, header, crc16);
   }

   @Override
   public void read_scalefactor_selection(Bitstream bitstream, Crc16 crc16) {
      if (this.allocation != 0) {
         this.scfsi = bitstream.getBits(2);
         this.channel2_scfsi = bitstream.getBits(2);
         if (crc16 != null) {
            crc16.add_bits(this.scfsi, 2);
            crc16.add_bits(this.channel2_scfsi, 2);
         }
      }
   }

   @Override
   public void read_scalefactor(Bitstream bitstream, Header header) {
      if (this.allocation != 0) {
         super.read_scalefactor(bitstream, header);
         switch (this.channel2_scfsi) {
            case 0:
               this.channel2_scalefactor1 = scalefactors[bitstream.getBits(6)];
               this.channel2_scalefactor2 = scalefactors[bitstream.getBits(6)];
               this.channel2_scalefactor3 = scalefactors[bitstream.getBits(6)];
               break;
            case 1:
               this.channel2_scalefactor1 = this.channel2_scalefactor2 = scalefactors[bitstream.getBits(6)];
               this.channel2_scalefactor3 = scalefactors[bitstream.getBits(6)];
               break;
            case 2:
               this.channel2_scalefactor2 = this.channel2_scalefactor3 = scalefactors[bitstream.getBits(6)];
               this.channel2_scalefactor1 = this.channel2_scalefactor3;
               break;
            case 3:
               this.channel2_scalefactor1 = scalefactors[bitstream.getBits(6)];
               this.channel2_scalefactor2 = this.channel2_scalefactor3 = scalefactors[bitstream.getBits(6)];
         }
      }
   }

   @Override
   public boolean read_sampledata(Bitstream bitstream) {
      return super.read_sampledata(bitstream);
   }

   @Override
   public boolean put_next_sample(int channels, SynthesisFilter filter1, SynthesisFilter filter2) {
      if (this.allocation != 0) {
         float sample = this.samples[this.samplenumber];
         if (this.groupingtable[0] == null) {
            sample = (sample + this.d[0]) * this.c[0];
         }

         if (channels == 0) {
            float sample3 = sample;
            float sample1;
            float sample2;
            if (this.groupnumber <= 4) {
               sample2 = sample * this.scalefactor1;
               sample1 = sample3 * this.channel2_scalefactor1;
            } else if (this.groupnumber <= 8) {
               sample2 = sample * this.scalefactor2;
               sample1 = sample3 * this.channel2_scalefactor2;
            } else {
               sample2 = sample * this.scalefactor3;
               sample1 = sample3 * this.channel2_scalefactor3;
            }

            filter1.input_sample(sample2, this.subbandnumber);
            filter2.input_sample(sample1, this.subbandnumber);
         } else if (channels == 1) {
            filter1.input_sample(
               this.groupnumber <= 4 ? sample * this.scalefactor1 : (this.groupnumber <= 8 ? sample * this.scalefactor2 : sample * this.scalefactor3),
               this.subbandnumber
            );
         } else {
            filter1.input_sample(
               this.groupnumber <= 4
                  ? sample * this.channel2_scalefactor1
                  : (this.groupnumber <= 8 ? sample * this.channel2_scalefactor2 : sample * this.channel2_scalefactor3),
               this.subbandnumber
            );
         }
      }

      return ++this.samplenumber == 3;
   }
}
