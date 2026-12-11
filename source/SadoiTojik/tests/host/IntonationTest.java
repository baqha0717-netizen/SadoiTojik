import com.github.olga_yakovleva.rhvoice.*;
import tj.aminjon.sadoi.*;
import java.io.*;
import java.util.*;

/** Real bundled JNI/models: compare old and edited language pitch targets. */
public final class IntonationTest {
    static int checks;
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        File output=new File(args[2]);output.mkdirs();
        String[] phrases={"Ту имрӯз меоӣ.","Ту имрӯз меоӣ?","Ту имрӯз меоӣ!","Оё шумо забони тоҷикиро медонед?","Чаро барнома кор намекунад?","Салом!","Ту имрӯз меоӣ?!","Ту имрӯз меоӣ? Ман имрӯз меоям."};
        for(String model:LanguagePolicy.ALL_MODELS){
            String group="Firdavs".equals(model)?"rhvoice":"rhvoice-extra";
            TTSEngine before=AdditionalVoicesTest.open(new File(args[0],group).toString(),new File(output,"old-"+model));
            TTSEngine after=AdditionalVoicesTest.open(new File(args[1],group).toString(),new File(output,"new-"+model));
            for(int i=0;i<phrases.length;i++){
                // Same path as normal reading: preserve question mark, escape SSML.
                String text=TajikSymbols.prepare(phrases[i],TajikSymbols.ISOLATED,false);
                String ssml=SpeechStyle.ssml(text,180);
                AdditionalVoicesTest.Audio a=SpeechQualityTest.synth(before,model,ssml,true),b=SpeechQualityTest.synth(after,model,ssml,true);
                check(a.rate==24000&&b.rate==24000,"sample rate "+model);
                check(a.pcm.size()==b.pcm.size(),"pitch edit preserves timing "+model+" "+i);
                check(b.rms()>100&&b.clipped()==0,"audible without saturation "+model+" "+i);
                if(i==0)check(Arrays.equals(a.pcm.toByteArray(),b.pcm.toByteArray()),"statement remains identical "+model);
                else check(!Arrays.equals(a.pcm.toByteArray(),b.pcm.toByteArray()),"intonation changes waveform "+model+" "+i);
                AdditionalVoicesTest.wav(new File(output,model+"-"+i+"-before.wav"),a);
                AdditionalVoicesTest.wav(new File(output,model+"-"+i+"-after.wav"),b);
            }
            // Cancellation must still stop native synthesis and permit immediate reuse.
            AdditionalVoicesTest.Audio stopped=AdditionalVoicesTest.speak(after,model,phrases[3],1,1,1);
            check(stopped.blocks==2,"cancellation "+model);
            check(AdditionalVoicesTest.speak(after,model,phrases[1],1.8,1,10000).rms()>100,"fast reuse "+model);
            before.shutdown();after.shutdown();
        }
        System.out.println("PASS "+checks+" actual JNI intonation checks across all three voices");
    }
}
