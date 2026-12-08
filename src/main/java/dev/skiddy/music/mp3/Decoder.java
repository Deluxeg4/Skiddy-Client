package dev.skiddy.music.mp3;

public class Decoder implements DecoderErrors {
   private static final DecoderParams DEFAULT_PARAMS = new DecoderParams();
   private Obuffer obuffer;
   private SynthesisFilter filter1;
   private SynthesisFilter filter2;
   private LayerIIIDecoder layerIIIDecoder;
   private LayerIIDecoder layerIIDecoder;
   private LayerIDecoder layerIDecoder;
   private int outputFrequency;
   private int outputChannels;
   private Equalizer equalizer = new Equalizer();
   private DecoderParams params;
   private boolean initialized;

   public Decoder() {
      this(null);
   }

   public Decoder(DecoderParams params) {
      if (params == null) {
         params = DEFAULT_PARAMS;
      }

      this.params = params;
      Equalizer equalizer = this.params.getEqualizer();
      if (equalizer != null) {
         this.equalizer.setFrom(equalizer);
      }
   }

   public static DecoderParams getDefaultParams() {
      return (DecoderParams)DEFAULT_PARAMS.clone();
   }

   public void setEqualizer(Equalizer equalizer) {
      if (equalizer == null) {
         equalizer = Equalizer.equalizer;
      }

      this.equalizer.setFrom(equalizer);
      float[] bandFactors = this.equalizer.getBandFactors();
      if (this.filter1 != null) {
         this.filter1.setEQ(bandFactors);
      }

      if (this.filter2 != null) {
         this.filter2.setEQ(bandFactors);
      }
   }

   public Obuffer decodeFrame(Header header, Bitstream bitstream) throws DecoderException {
      if (!this.initialized) {
         this.initialize(header);
      }

      int layer = header.layer();
      this.obuffer.clear_buffer();
      this.retrieveDecoder(header, bitstream, layer).decodeFrame();
      this.obuffer.write_buffer();
      return this.obuffer;
   }

   public void setObuffer(Obuffer obuffer) {
      this.obuffer = obuffer;
   }

   public int getOutputFrequency() {
      return this.outputFrequency;
   }

   public int getOutputChannels() {
      return this.outputChannels;
   }

   public int getOutputBlockSize() {
      return 2304;
   }

   public DecoderException newDecoderException(int errorcode) {
      return new DecoderException(errorcode, null);
   }

   public DecoderException newDecoderException(Throwable throwable) {
      return new DecoderException(513, throwable);
   }

   public FrameDecoder retrieveDecoder(Header header, Bitstream bitstream, int layer) throws DecoderException {
      FrameDecoder interface_9M = null;
      switch (layer) {
         case 1:
            if (this.layerIDecoder == null) {
               this.layerIDecoder = new LayerIDecoder();
               this.layerIDecoder.create(bitstream, header, this.filter1, this.filter2, this.obuffer);
            }

            interface_9M = this.layerIDecoder;
            break;
         case 2:
            if (this.layerIIDecoder == null) {
               this.layerIIDecoder = new LayerIIDecoder();
               this.layerIIDecoder.create(bitstream, header, this.filter1, this.filter2, this.obuffer);
            }

            interface_9M = this.layerIIDecoder;
            break;
         case 3:
            if (this.layerIIIDecoder == null) {
               this.layerIIIDecoder = new LayerIIIDecoder(bitstream, header, this.filter1, this.filter2, this.obuffer);
            }

            interface_9M = this.layerIIIDecoder;
      }

      if (interface_9M == null) {
         throw this.newDecoderException(null);
      } else {
         return interface_9M;
      }
   }

   private void initialize(Header header) throws DecoderException {
      float scalefactor = 32700.0F;
      int mode = header.mode();
      header.layer();
      int channels = mode == 3 ? 1 : 2;
      if (this.obuffer == null) {
         this.obuffer = new SampleBuffer(header.frequency(), channels);
      }

      float[] bandFactors = this.equalizer.getBandFactors();
      this.filter1 = new SynthesisFilter(0, scalefactor, bandFactors);
      if (channels == 2) {
         this.filter2 = new SynthesisFilter(1, scalefactor, bandFactors);
      }

      this.outputChannels = channels;
      this.outputFrequency = header.frequency();
      this.initialized = true;
   }
}
