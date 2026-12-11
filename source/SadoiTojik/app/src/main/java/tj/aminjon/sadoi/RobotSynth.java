package tj.aminjon.sadoi;

import java.util.List;
import java.util.Random;

/** Small streaming formant synthesizer. Initial values require native-speaker tuning. */
public final class RobotSynth {
    public static final int SAMPLE_RATE=22050;
    public interface Sink { boolean write(byte[] pcm,int size); }
    public interface Stop { boolean requested(); }
    private static final double TAU=Math.PI*2;
    private final Random random=new Random(421);
    private double phase=0,previousNoise=0,dc=0;
    private final Resonator[] resonators={new Resonator(),new Resonator(),new Resonator()};
    private final byte[] buffer=new byte[2048];
    private int used=0;

    private static final class Resonator {
        double a,b,gain,y1,y2;
        void tune(double frequency,double bandwidth) {
            double r=Math.exp(-Math.PI*bandwidth/SAMPLE_RATE);
            a=2*r*Math.cos(TAU*frequency/SAMPLE_RATE);b=-r*r;
            gain=1-r;
        }
        double process(double x) {double y=gain*x+a*y1+b*y2;y2=y1;y1=y;return y;}
        void reset(){y1=0;y2=0;}
    }
    private static double[] formants(char c) {
        switch(c) {
            case 'a':return new double[]{740,1250,2500};
            case 'e':return new double[]{460,1900,2700};
            case 'i':case 'j':return new double[]{280,2250,3000};
            case 'o':return new double[]{530,850,2500};
            case 'u':return new double[]{330,700,2350};
            case 'O':return new double[]{420,1250,2450};
            case 'm':return new double[]{250,1050,2150};
            case 'n':return new double[]{280,1500,2500};
            case 'l':return new double[]{360,1250,2650};
            case 'r':return new double[]{430,1450,2200};
            case 'b':case 'p':case 'f':case 'v':return new double[]{320,800,2200};
            case 'g':case 'k':return new double[]{400,1650,2400};
            case 'q':case 'G':case 'x':return new double[]{530,1200,2400};
            case 's':case 'z':return new double[]{700,3800,6500};
            case 'S':case 'Z':return new double[]{600,2200,3500};
            default:return new double[]{400,1700,2800};
        }
    }
    private boolean emit(double value,Sink sink) {
        // Soft saturation and a conservative peak ceiling avoid digital clipping.
        int sample=(int)(Math.tanh(value)*25000);
        buffer[used++]=(byte)sample;buffer[used++]=(byte)(sample>>8);
        if(used==buffer.length) {boolean ok=sink.write(buffer,used);used=0;return ok;}
        return true;
    }
    public boolean speak(String text,int ratePercent,int pitchPercent,Sink sink,Stop stop) {
        List<TajikText.Phone> phones=TajikText.phones(text);
        double rate=Math.max(0.5,Math.min(2.5,ratePercent/100.0));
        double f0=128*Math.max(0.5,Math.min(2.0,pitchPercent/100.0));
        phase=0;dc=0;previousNoise=0;used=0;
        for(Resonator r:resonators)r.reset();
        double[] current={500,1500,2500};
        for(int p=0;p<phones.size();p++) {
            if(stop.requested())return false;
            TajikText.Phone phone=phones.get(p);char c=phone.symbol;
            boolean pause=c=='_'||c=='\'';
            boolean plosive="pbtdkgq".indexOf(c)>=0;
            boolean fricative="szSZfvxhG".indexOf(c)>=0;
            boolean voiced=phone.vowel()||"bdgGzZv mnlrj".replace(" ","").indexOf(c)>=0;
            int duration=(int)(SAMPLE_RATE*(phone.ms*(phone.stressed?1.19:1))/1000.0/rate);
            if(c=='\'')duration=(int)(SAMPLE_RATE*0.025/rate);
            double[] target=formants(c),next=target;
            if(p+1<phones.size() && phones.get(p+1).symbol!='_')next=formants(phones.get(p+1).symbol);
            for(int n=0;n<duration;n++) {
                if((n&255)==0 && stop.requested())return false;
                if(pause) {if(!emit(0,sink))return false;continue;}
                double t=(double)n/Math.max(1,duration-1);
                if(n%80==0) {
                    for(int f=0;f<3;f++) {
                        // Smooth onset and anticipation of the following phone.
                        double aim=target[f]+(next[f]-target[f])*Math.max(0,(t-.65)/.35)*.42;
                        current[f]+=(aim-current[f])*.42;
                        resonators[f].tune(current[f],fricative ? 350+f*180 : 75+f*45);
                    }
                }
                double noise=random.nextDouble()*2-1;
                double highNoise=(noise-previousNoise)*0.5;previousNoise=noise;
                double freq=f0*(phone.stressed?1.045:1.0);
                // Slight phrase declination; question intonation is not implemented yet.
                freq*=1.035-.06*(p/(double)Math.max(1,phones.size()));
                phase+=freq/SAMPLE_RATE;if(phase>=1)phase-=1;
                double excitation=2*phase-1;
                double source=voiced ? excitation : 0;
                if(fricative)source=source*.35+highNoise*.75;
                if(c=='h')source=noise*.6;
                if(c=='r')source*=.45+.55*Math.abs(Math.sin(TAU*27*n/SAMPLE_RATE));
                double envelope=Math.min(1,n/(SAMPLE_RATE*.006))*Math.min(1,(duration-1-n)/(SAMPLE_RATE*.007));
                if(plosive) {
                    if(t<.58)source*=voiced?.12:0;
                    else if(t<.72)source=highNoise*1.6;
                    else source*=.25;
                }
                double y=resonators[0].process(source)*1.3+resonators[1].process(source)*.65+resonators[2].process(source)*.28;
                if(fricative)y+=highNoise*(c=='s'||c=='z'?.11:.04);
                if(plosive && t>=.58 && t<.72)y+=highNoise*.2;
                if("mnl".indexOf(c)>=0)y*=.8;
                dc=.998*dc+.002*y;
                if(!emit((y-dc)*envelope*1.15,sink))return false;
            }
            if(pause)for(Resonator r:resonators)r.reset();
        }
        if(stop.requested())return false;
        if(used>0) {boolean ok=sink.write(buffer,used);used=0;return ok;}
        return true;
    }
}
