package dev.skiddy.music.mp3;

public class SubbandLayer1IntensityStereo extends SubbandLayer1 {
   public float channel2_scalefactor;

   public SubbandLayer1IntensityStereo(int subbandnumber) {
      super(subbandnumber);
   }

   @Override
   public void read_allocation(Bitstream bitstream, Header header, Crc16 crc16) throws DecoderException {
      super.read_allocation(bitstream, header, crc16);
   }

   @Override
   public void read_scalefactor(Bitstream bitstream, Header header) {
      if (this.allocation != 0) {
         this.scalefactor = scalefactors[bitstream.getBits(6)];
         this.channel2_scalefactor = scalefactors[bitstream.getBits(6)];
      }
   }

   @Override
   public boolean read_sampledata(Bitstream bitstream) {
      return super.read_sampledata(bitstream);
   }

   @Override
   public boolean put_next_sample(int channels, SynthesisFilter filter1, SynthesisFilter filter2) {
      if (this.allocation != 0) {
         this.sample = this.sample * this.factor + this.offset;
         if (channels == 0) {
            float sample1 = this.sample * this.scalefactor;
            float sample2 = this.sample * this.channel2_scalefactor;
            filter1.input_sample(sample1, this.subbandnumber);
            filter2.input_sample(sample2, this.subbandnumber);
         } else if (channels == 1) {
            float sample1 = this.sample * this.scalefactor;
            filter1.input_sample(sample1, this.subbandnumber);
         } else {
            filter1.input_sample(this.sample * this.channel2_scalefactor, this.subbandnumber);
         }
      }

      return true;
   }
}
