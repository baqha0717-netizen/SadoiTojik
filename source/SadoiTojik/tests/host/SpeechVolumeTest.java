package tj.aminjon.sadoi;

import com.github.olga_yakovleva.rhvoice.TTSClient;
import java.util.*;

public final class SpeechVolumeTest {
    private static int checks;
    private static void check(boolean value,String reason){checks++;if(!value)throw new AssertionError(reason);}
    private static final class Audio implements TTSClient {
        final List<Short> data=new ArrayList<>();int rate;boolean reject;
        public boolean setSampleRate(int value){rate=value;return true;}
        public boolean playSpeech(short[] samples){if(reject)return false;for(short n:samples)data.add(n);return true;}
    }
    public static void main(String[] args)throws Exception{
        check(SpeechVolume.DEFAULT>100,"requested increase is active by default");
        for(int i=Short.MIN_VALUE;i<=Short.MAX_VALUE;i++)check(SpeechVolume.sample((short)i,100)==i,"100 percent bit-exact bypass");
        for(int percent:new int[]{50,75,100,125,150,200})check(SpeechVolume.sample((short)0,percent)==0,"digital silence stays silent");
        for(int percent:new int[]{125,150,200}){
            int previous=-32768;
            for(int i=Short.MIN_VALUE;i<=Short.MAX_VALUE;i++){
                int value=SpeechVolume.sample((short)i,percent);
                check(value>=-29204&&value<=29204,"boosted sample never overflows or reaches PCM clipping rail");
                check(value>=previous,"limiter remains monotonic across entire PCM16 range");previous=value;
            }
        }
        double base=0,raised=0;
        for(int i=0;i<24000;i++){
            short n=(short)Math.round(5000*Math.sin(2*Math.PI*220*i/24000.0));
            short gained=SpeechVolume.sample(n,125);base+=(double)n*n;raised+=(double)gained*gained;
        }
        double ratio=Math.sqrt(raised/base);check(Math.abs(ratio-1.25)<0.001,"quiet speech RMS rises by 25 percent");
        check(SpeechVolume.sample((short)10000,50)==5000,"attenuation works");
        check(SpeechVolume.sample((short)10000,200)==20000,"up to double linear gain below limiter knee");
        check(SpeechVolume.percent(-100)==50&&SpeechVolume.percent(999)==200,"damaged values clamped");
        short[] input={200,100,-200,0,25000,32767,-32768,1300};
        Audio output=new Audio();PcmStream stream=new PcmStream(output,false,false,125);check(stream.setSampleRate(24000),"format accepted");
        stream.playSpeech(Arrays.copyOfRange(input,0,4));stream.playSpeech(Arrays.copyOfRange(input,4,input.length));stream.endPart(false);
        check(output.data.size()==input.length&&output.rate==24000,"gain does not change PCM duration or format");
        for(int i=0;i<input.length;i++)check(output.data.get(i)==SpeechVolume.sample(input[i],125),"stream gain is applied once to each sample");
        Audio smooth=new Audio();PcmStream joined=new PcmStream(smooth,false,true,125);joined.setSampleRate(24000);joined.beginPart(false);joined.playSpeech(input);joined.endPart(false);
        check(smooth.data.equals(output.data),"buffered join tail never receives gain twice");
        List<BilingualText.Part> parts=Arrays.asList(new BilingualText.Part("tg","a"),new BilingualText.Part("tg","b"));
        Audio rendered=new Audio();boolean okay=BilingualSynthesis.render(parts,"Firdavs",(model,text,client)->{client.setSampleRate(24000);client.playSpeech(new short[]{1000,-1000});},rendered,()->false,false,false,125);
        check(okay&&rendered.data.equals(Arrays.asList((short)1250,(short)-1250,(short)1250,(short)-1250)),"render applies output gain to every fragment once");
        Audio stopped=new Audio();stopped.reject=true;PcmStream refused=new PcmStream(stopped,false,false,125);refused.setSampleRate(24000);
        check(!refused.playSpeech(input)&&!refused.playSpeech(input),"downstream cancellation remains terminal");
        Map<String,Object> settings=new HashMap<>();settings.put("speech_volume",160);check(SettingsSchema.validate(settings).get("speech_volume").equals(160),"backup schema accepts volume");
        for(Object invalid:new Object[]{0,49,201,500,Double.NaN,100.5,"125"}){settings.put("speech_volume",invalid);boolean rejected=false;try{SettingsSchema.validate(settings);}catch(IllegalArgumentException e){rejected=true;}check(rejected,"invalid backup gain rejected");}
        System.out.println("PASS "+checks+" volume/PCM16 bounds/RMS/streaming/cancellation/backup checks; quiet RMS ratio="+ratio);
    }
}
