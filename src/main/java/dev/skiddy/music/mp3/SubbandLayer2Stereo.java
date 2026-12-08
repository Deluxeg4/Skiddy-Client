package dev.skiddy.music.mp3;

public class SubbandLayer2Stereo extends SubbandLayer2 {
   public int channel2_allocation;
   public int channel2_scfsi;
   public float channel2_scalefactor1;
   public float channel2_scalefactor2;
   public float channel2_scalefactor3;
   public int[] channel2_codelength = new int[]{0};
   public float[] channel2_factor = new float[]{0.0F};
   public float[] channel2_samples;
   public float[] channel2_c = new float[]{0.0F};
   public float[] channel2_d = new float[]{0.0F};

   public SubbandLayer2Stereo(int subbandnumber) {
      super(subbandnumber);
      this.channel2_samples = new float[3];
   }

   @Override
   public void read_allocation(Bitstream bitstream, Header header, Crc16 crc16) {
      int numberOfBits = this.get_allocationlength(header);
      this.allocation = bitstream.getBits(numberOfBits);
      this.channel2_allocation = bitstream.getBits(numberOfBits);
      if (crc16 != null) {
         crc16.add_bits(this.allocation, numberOfBits);
         crc16.add_bits(this.channel2_allocation, numberOfBits);
      }
   }

   @Override
   public void read_scalefactor_selection(Bitstream bitstream, Crc16 crc16) {
      if (this.allocation != 0) {
         this.scfsi = bitstream.getBits(2);
         if (crc16 != null) {
            crc16.add_bits(this.scfsi, 2);
         }
      }

      if (this.channel2_allocation != 0) {
         this.channel2_scfsi = bitstream.getBits(2);
         if (crc16 != null) {
            crc16.add_bits(this.channel2_scfsi, 2);
         }
      }
   }

   @Override
   public void read_scalefactor(Bitstream bitstream, Header header) {
      super.read_scalefactor(bitstream, header);
      if (this.channel2_allocation != 0) {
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

         this.prepare_sample_data(header, this.channel2_allocation, 1, this.channel2_factor, this.channel2_codelength, this.channel2_c, this.channel2_d);
      }
   }

   @Override
   public boolean read_sampledata(Bitstream bitstream) {
      boolean returnValue = super.read_sampledata(bitstream);
      if (this.channel2_allocation != 0) {
         if (this.groupingtable[1] != null) {
            int samplecode = bitstream.getBits(this.channel2_codelength[0]);
            int value = samplecode + (samplecode << 1);
            float[] groupingTable = this.channel2_samples;
            float[] offset = this.groupingtable[1];
            int tmp = 0;
            int index = value;
            groupingTable[tmp] = offset[index];
            groupingTable[++tmp] = offset[++index];
            groupingTable[++tmp] = offset[++index];
         } else {
            this.channel2_samples[0] = (float)(bitstream.getBits(this.channel2_codelength[0]) * this.channel2_factor[0] - 1.0);
            this.channel2_samples[1] = (float)(bitstream.getBits(this.channel2_codelength[0]) * this.channel2_factor[0] - 1.0);
            this.channel2_samples[2] = (float)(bitstream.getBits(this.channel2_codelength[0]) * this.channel2_factor[0] - 1.0);
         }
      }

      return returnValue;
   }

   @Override
   public boolean put_next_sample(int channels, SynthesisFilter filter1, SynthesisFilter filter2) {
      boolean returnValue = super.put_next_sample(channels, filter1, filter2);
      if (this.channel2_allocation != 0 && channels != 1) {
         float sample = this.channel2_samples[this.samplenumber - 1];
         if (this.groupingtable[1] == null) {
            sample = (sample + this.channel2_d[0]) * this.channel2_c[0];
         }

         float sample1 = this.groupnumber <= 4
            ? sample * this.channel2_scalefactor1
            : (this.groupnumber <= 8 ? sample * this.channel2_scalefactor2 : sample * this.channel2_scalefactor3);
         if (channels == 0) {
            filter2.input_sample(sample1, this.subbandnumber);
         } else {
            filter1.input_sample(sample1, this.subbandnumber);
         }
      }

      return returnValue;
   }
}
