import tj.aminjon.sadoi.*;
import com.github.olga_yakovleva.rhvoice.*;
import java.io.File;
import java.util.*;
public final class OrthographyVoiceTest {
 public static void main(String[] args)throws Exception {
  File output=new File(args[2]);output.mkdirs();Set<Integer> different=new HashSet<>();
  String text=TajikSymbols.prepare("Й Қ Ғ Ҳ Ҷ Б Ӯ Ӣ",TajikSymbols.ISOLATED,true)+" "+TajikSymbols.prepare("8-уми март. 30-юмин солгард. 3-то китоб.",TajikSymbols.ISOLATED,false);
  for(String model:LanguagePolicy.ALL_MODELS){
   TTSEngine engine=AdditionalVoicesTest.open("Firdavs".equals(model)?args[0]:args[1],new File(output,"config-"+model));
   try{
    AdditionalVoicesTest.Audio audio=AdditionalVoicesTest.speak(engine,model,text,1,1,Integer.MAX_VALUE);
    if(audio.rate!=24000||audio.pcm.size()<24000||audio.rms()<100)throw new AssertionError("No usable native PCM: "+model);
    different.add(Arrays.hashCode(audio.pcm.toByteArray()));
    AdditionalVoicesTest.wav(new File(output,model+"-orthography.wav"),audio);
    System.out.println("PASS "+model+" new orthography native PCM bytes="+audio.pcm.size()+" rms="+audio.rms());
   }finally{engine.shutdown();}
  }
  if(different.size()!=3)throw new AssertionError("Distinct voices required");
  System.out.println("PASS native synthesis for all 3 voices; physical Android listening not tested");
 }
}
