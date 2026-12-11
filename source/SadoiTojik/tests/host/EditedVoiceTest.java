import tj.aminjon.sadoi.*;
import com.github.olga_yakovleva.rhvoice.*;
import java.io.File;
import java.util.*;

/** Check the changed names through the text front end and each bundled Tajik voice. */
public final class EditedVoiceTest {
    public static void main(String[] args)throws Exception{
        String text=TajikSymbols.prepare("🙂 ✔ 🥇",TajikSymbols.ISOLATED,false)+" "+TajikSymbols.character('A')+" "+TajikSymbols.character('Ӣ');
        for(String expected:Arrays.asList("рӯи каме хандон","аломати тасдиқ","медал барои ҷойи якум","ҳарфи калони лотинии эй","ҳарфи калони ӣ"))
            if(!text.contains(expected))throw new AssertionError("changed text not used: "+expected);
        File out=new File(args[2]);out.mkdirs();Set<Integer> waveforms=new HashSet<>();
        for(String model:LanguagePolicy.ALL_MODELS){
            TTSEngine engine=AdditionalVoicesTest.open("Firdavs".equals(model)?args[0]:args[1],new File(out,"config-"+model));
            try{
                AdditionalVoicesTest.Audio audio=AdditionalVoicesTest.speak(engine,model,text,1,1,Integer.MAX_VALUE);
                if(audio.rate!=24000||audio.pcm.size()<24000||audio.rms()<100)throw new AssertionError("edited dictionary PCM "+model);
                waveforms.add(Arrays.hashCode(audio.pcm.toByteArray()));
                AdditionalVoicesTest.wav(new File(out,model+"-edited-dictionary.wav"),audio);
                System.out.println("PASS "+model+" edited dictionary PCM bytes="+audio.pcm.size()+" sample_rate="+audio.rate);
            }finally{engine.shutdown();}
        }
        if(waveforms.size()!=3)throw new AssertionError("distinct voice waveforms");
    }
}
