import tj.aminjon.sadoi.*;
import com.github.olga_yakovleva.rhvoice.*;
import java.io.*;
import java.util.*;

/** Exercises the reported clock phrase through all three bundled Tajik models. */
public final class ClockReadingTest {
    public static void main(String[] args)throws Exception{
        String expanded=TajikReading.expand("Соат 16:56");
        if(!expanded.equals("Соат шонздаҳу панҷоҳу шаш дақиқа"))throw new AssertionError("clock expansion");
        if(!expanded.equals(TajikReading.expand("Соати 16:56")))throw new AssertionError("legacy prefix");
        File out=new File(args[2]);out.mkdirs();Set<Integer> waveforms=new HashSet<>();
        for(String model:LanguagePolicy.ALL_MODELS){
            TTSEngine engine=AdditionalVoicesTest.open("Firdavs".equals(model)?args[0]:args[1],new File(out,"config-"+model));
            try{
                AdditionalVoicesTest.Audio audio=AdditionalVoicesTest.speak(engine,model,expanded,1,1,Integer.MAX_VALUE);
                if(audio.rate!=24000||audio.pcm.size()<24000||audio.rms()<100)throw new AssertionError("clock PCM "+model);
                waveforms.add(Arrays.hashCode(audio.pcm.toByteArray()));
                AdditionalVoicesTest.wav(new File(out,model+"-16-56.wav"),audio);
                System.out.println("PASS "+model+" clock PCM bytes="+audio.pcm.size()+" rate="+audio.rate);
            }finally{engine.shutdown();}
        }
        if(waveforms.size()!=3)throw new AssertionError("distinct voices");
        System.out.println("PASS reported time synthesized with all three Tajik voices; subjective pronunciation not assessed");
    }
}
