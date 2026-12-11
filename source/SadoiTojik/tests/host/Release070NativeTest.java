import tj.aminjon.sadoi.*;
import com.github.olga_yakovleva.rhvoice.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.atomic.*;

public final class Release070NativeTest {
    static int checks;static void check(boolean v,String why){checks++;if(!v)throw new AssertionError(why);}
    static AdditionalVoicesTest.Audio synth(TTSEngine engine,String model,String text)throws Exception{SynthesisParameters p=new SynthesisParameters();p.setVoiceProfile(model);p.setSSMLMode(true);p.setRate(1);p.setPitch(1);AdditionalVoicesTest.Audio out=new AdditionalVoicesTest.Audio();engine.speak(text,p,out);return out;}
    public static void main(String[] args)throws Exception{
        File out=new File(args[2]);out.mkdirs();AtomicInteger opens=new AtomicInteger();
        WarmVoiceCache cache=new WarmVoiceCache(group->{opens.incrementAndGet();return AdditionalVoicesTest.open("original".equals(group)?args[0]:args[1],new File(out,"config-"+group));});
        try{
            for(String model:LanguagePolicy.ALL_MODELS)cache.warm(model);
            List<Long> latencies=new ArrayList<>();
            for(int i=0;i<100;i++){
                String model=LanguagePolicy.ALL_MODELS.get(i%3);long started=System.nanoTime();final long[] first={0};
                cache.use(model,engine->{SynthesisParameters p=new SynthesisParameters();p.setVoiceProfile(model);p.setRate(1);p.setPitch(1);final int[] samples={0};engine.speak("Салом.",p,new TTSClient(){public boolean setSampleRate(int rate){return rate==24000;}public boolean playSpeech(short[] b){if(first[0]==0)first[0]=System.nanoTime();samples[0]+=b.length;return true;}});check(samples[0]>1000,"correct selected voice yields PCM");});
                check(first[0]>started,"first PCM timestamp");latencies.add((first[0]-started)/1000000);
            }
            Collections.sort(latencies);check(opens.get()==2,"100 switches reuse two native groups");
            System.out.println("Native host hot switch: median_ms="+latencies.get(49)+" p95_ms="+latencies.get(94)+"; Android playback not measured");
            for(String model:LanguagePolicy.ALL_MODELS)cache.use(model,engine->{
                AdditionalVoicesTest.Audio plain=synth(engine,model,SpeechStyle.ssml("Салом, дӯстам. Ман хона ҳастам.",180,100,200,100,100));
                AdditionalVoicesTest.Audio paused=synth(engine,model,SpeechStyle.ssml("Салом, дӯстам. Ман хона ҳастам.",180,300,600,300,100));
                System.out.println(model+" punctuation plain_bytes="+plain.pcm.size()+" paused_bytes="+paused.pcm.size());
                check(paused.rate==24000&&paused.pcm.size()>plain.pcm.size()+12000,"longer configured pauses increase real audio duration "+model);
                AdditionalVoicesTest.wav(new File(out,model+"-pauses.wav"),paused);
            });
            List<BilingualText.Part> parts=Arrays.asList(new BilingualText.Part("tg","Салом, дӯстам."),new BilingualText.Part("tg","Ман хубам."),new BilingualText.Part("tg","Тоҷикистон хонаи мост."));
            AdditionalVoicesTest.Audio original=new AdditionalVoicesTest.Audio(),processed=new AdditionalVoicesTest.Audio();
            BilingualSynthesis.Speaker speaker=(model,text,client)->cache.use(model,engine->{SynthesisParameters p=new SynthesisParameters();p.setVoiceProfile(model);p.setRate(1);p.setPitch(1);engine.speak(text,p,client);});
            check(BilingualSynthesis.render(parts,"Firdavs",speaker,original,()->false),"original mixed stream completes");
            check(BilingualSynthesis.render(parts,"Firdavs",speaker,processed,()->false,true,true),"processed mixed stream completes");
            check(original.pcm.size()==processed.pcm.size()&&processed.rate==24000,"processing preserves duration and sample rate");
            check(processed.clipped()==0&&processed.rms()>100,"processed PCM audible level and no saturation");
            AdditionalVoicesTest.wav(new File(out,"mixed-original.wav"),original);AdditionalVoicesTest.wav(new File(out,"mixed-processed.wav"),processed);
            AtomicBoolean cancelled=new AtomicBoolean();AtomicInteger chunks=new AtomicInteger();
            TTSClient stop=new TTSClient(){public boolean setSampleRate(int rate){return true;}public boolean playSpeech(short[] b){chunks.incrementAndGet();cancelled.set(true);return false;}};
            check(!BilingualSynthesis.render(parts,"Firdavs",speaker,stop,cancelled::get,true,true)&&chunks.get()==1,"cancelled processing does not drain buffered tail or next language");
        }finally{cache.close();}
        System.out.println("PASS "+checks+" real RHVoice release 070 checks");
    }
}
