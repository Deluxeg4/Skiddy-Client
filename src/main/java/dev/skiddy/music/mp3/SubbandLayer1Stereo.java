package dev.skiddy.music.mp3;

public class SubbandLayer1Stereo extends SubbandLayer1 {
   public int channel2_allocation;
   public float channel2_scalefactor;
   public int channel2_samplelength;
   public float channel2_sample;
   public float channel2_factor;
   public float channel2_offset;

   public SubbandLayer1Stereo(int subbandnumber) {
      super(subbandnumber);
   }

   @Override
   public void read_allocation(Bitstream bitstream, Header header, Crc16 crc16) throws DecoderException {
      this.allocation = bitstream.getBits(4);
      this.channel2_allocation = bitstream.getBits(4);
      if (crc16 != null) {
         crc16.add_bits(this.allocation, 4);
         crc16.add_bits(this.channel2_allocation, 4);
      }

      if (this.allocation != 0) {
         this.samplelength = this.allocation + 1;
         this.factor = table_factor[this.allocation];
         this.offset = table_offset[this.allocation];
      }

      if (this.channel2_allocation != 0) {
         this.channel2_samplelength = this.channel2_allocation + 1;
         this.channel2_factor = table_factor[this.channel2_allocation];
         this.channel2_offset = table_offset[this.channel2_allocation];
      }
   }

   @Override
   public void read_scalefactor(Bitstream bitstream, Header header) {
      if (this.allocation != 0) {
         this.scalefactor = scalefactors[bitstream.getBits(6)];
      }

      if (this.channel2_allocation != 0) {
         this.channel2_scalefactor = scalefactors[bitstream.getBits(6)];
      }
   }

   @Override
   public boolean read_sampledata(Bitstream bitstream) {
      boolean returnValue = super.read_sampledata(bitstream);
      if (this.channel2_allocation != 0) {
         this.channel2_sample = bitstream.getBits(this.channel2_samplelength);
      }

      return returnValue;
   }

   @Override
   public boolean put_next_sample(int channels, SynthesisFilter filter1, SynthesisFilter filter2) {
      super.put_next_sample(channels, filter1, filter2);
      if (this.channel2_allocation != 0 && channels != 1) {
         float sample2 = (this.channel2_sample * this.channel2_factor + this.channel2_offset) * this.channel2_scalefactor;
         if (channels == 0) {
            filter2.input_sample(sample2, this.subbandnumber);
         } else {
            filter1.input_sample(sample2, this.subbandnumber);
         }
      }

      return true;
   }
}
