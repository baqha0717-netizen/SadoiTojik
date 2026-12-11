package tj.aminjon.sadoi;

import com.github.olga_yakovleva.rhvoice.TTSClient;

/** Holds at most 5 ms for join fading; returns every sample exactly once. */
public final class PcmStream implements TTSClient {
    private final TTSClient target;private final boolean leveling,smooth;
    private final int volume;
    private int rate,fadeIn,fadePosition;private short[] tail=new short[0];private int tailCount;
    private final ToneSettings tone;private ToneFilter filter;private PcmProcessor processor;private boolean stopped;
    public PcmStream(TTSClient target,boolean leveling,boolean smooth){this(target,leveling,smooth,100);}
    public PcmStream(TTSClient target,boolean leveling,boolean smooth,int volume){this(target,leveling,smooth,volume,ToneSettings.NEUTRAL);}
    public PcmStream(TTSClient target,boolean leveling,boolean smooth,int volume,ToneSettings tone){this.target=target;this.leveling=leveling;this.smooth=smooth;this.volume=SpeechVolume.percent(volume);this.tone=tone;}
    @Override public boolean setSampleRate(int value){
        if(stopped)return false;
        if(rate!=0){if(rate!=value)throw new IllegalStateException("sample_rate_change");return true;}
        rate=value;processor=new PcmProcessor(value);filter=tone.active()?new ToneFilter(value,tone):null;tail=new short[smooth?Math.max(1,value/200):0];
        if(!target.setSampleRate(value))stopped=true;return !stopped;
    }
    public void beginPart(boolean afterBoundary){fadePosition=0;fadeIn=smooth&&afterBoundary?Math.max(1,rate/200):0;}
    @Override public boolean playSpeech(short[] samples){
        if(stopped)return false;if(rate==0&&!setSampleRate(24000))return false;
        short[] joined=new short[tailCount+samples.length];System.arraycopy(tail,0,joined,0,tailCount);
        for(int i=0;i<samples.length;i++){
            short value=filter==null?samples[i]:filter.sample(samples[i]);if(leveling)value=processor.sample(value);
            if(volume!=100)value=SpeechVolume.sample(value,volume);
            if(fadePosition<fadeIn)value=(short)Math.round(value*(++fadePosition/(double)fadeIn));
            joined[tailCount+i]=value;
        }
        int keep=Math.min(tail.length,joined.length),emit=joined.length-keep;
        if(emit>0){short[] output=new short[emit];System.arraycopy(joined,0,output,0,emit);if(!target.playSpeech(output)){stopped=true;tailCount=0;return false;}}
        System.arraycopy(joined,emit,tail,0,keep);tailCount=keep;return true;
    }
    public boolean endPart(boolean followedByAnother){
        if(stopped)return false;
        if(tailCount>0){short[] output=new short[tailCount];System.arraycopy(tail,0,output,0,tailCount);
            if(smooth&&followedByAnother)for(int i=0;i<output.length;i++)output[i]=(short)Math.round(output[i]*((output.length-1-i)/(double)output.length));
            tailCount=0;if(!target.playSpeech(output))stopped=true;
        }return !stopped;
    }
}
