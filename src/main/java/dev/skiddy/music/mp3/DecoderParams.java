package dev.skiddy.music.mp3;

public class DecoderParams implements Cloneable {
   private OutputChannels outputChannels = OutputChannels.BOTH;
   private Equalizer equalizer = new Equalizer();

   @Override
   public Object clone() {
      try {
         return super.clone();
      } catch (CloneNotSupportedException exception) {
         throw new InternalError(this + ": " + exception);
      }
   }

   public void setOutputChannels(OutputChannels outputChannels) {
      if (outputChannels == null) {
         throw new NullPointerException("out");
      }

      this.outputChannels = outputChannels;
   }

   public OutputChannels getOutputChannels() {
      return this.outputChannels;
   }

   public Equalizer getEqualizer() {
      return this.equalizer;
   }
}
