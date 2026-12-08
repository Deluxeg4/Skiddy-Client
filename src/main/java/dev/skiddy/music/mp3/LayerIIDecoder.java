package dev.skiddy.music.mp3;

public class LayerIIDecoder extends LayerIDecoder implements FrameDecoder {
   @Override
   public void createSubbands() {
      if (this.mode == 3) {
         for (int i = 0; i < this.num_subbands; i++) {
            this.subbands[i] = new SubbandLayer2(i);
         }
      } else if (this.mode == 1) {
         int subbandnumber;
         for (subbandnumber = 0; subbandnumber < this.header.intensityStereoBound(); subbandnumber++) {
            this.subbands[subbandnumber] = new SubbandLayer2Stereo(subbandnumber);
         }

         while (subbandnumber < this.num_subbands) {
            this.subbands[subbandnumber] = new SubbandLayer2IntensityStereo(subbandnumber);
            subbandnumber++;
         }
      } else {
         for (int i = 0; i < this.num_subbands; i++) {
            this.subbands[i] = new SubbandLayer2Stereo(i);
         }
      }
   }

   @Override
   public void readScaleFactorSelection() {
      for (int i = 0; i < this.num_subbands; i++) {
         ((SubbandLayer2)this.subbands[i]).read_scalefactor_selection(this.bitstream, this.crc16);
      }
   }
}
