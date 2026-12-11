package tj.aminjon.sadoi;

/** Bounded, per-utterance mono PCM16 processing. No device volume or full-text buffering. */
public final class PcmProcessor {
    private static final double CEILING=29204; // approximately -1 dBFS sample peak
    private final double envelopeAlpha,gainAlpha;
    private double square,gain=1;private long count;
    public PcmProcessor(int sampleRate){if(sampleRate<=0)throw new IllegalArgumentException("sample_rate");envelopeAlpha=1-Math.exp(-1.0/(sampleRate*.25));gainAlpha=1-Math.exp(-1.0/(sampleRate*.1));}
    public short sample(short input){
        double x=input;square+=envelopeAlpha*(x*x-square);count++;
        double rms=Math.sqrt(Math.max(0,square));
        // Do not raise silence, and let the estimate settle before correcting level.
        if(rms>250&&count>1200){double desired=Math.max(.7,Math.min(1.4,4000/rms));gain+=gainAlpha*(desired-gain);}
        double y=x*gain,absolute=Math.abs(y);
        if(absolute>CEILING*.8)y=Math.copySign(CEILING*(.8+.2*Math.tanh((absolute/CEILING-.8)/.2)),y);
        return (short)Math.round(Math.max(-CEILING,Math.min(CEILING,y)));
    }
}
