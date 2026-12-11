import com.github.olga_yakovleva.rhvoice.*;
import tj.aminjon.sadoi.*;
import java.io.*;
import java.util.*;

public final class SpeechQualityTest {
    static int checks;
    static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    static AdditionalVoicesTest.Audio synth(TTSEngine engine,String model,String text,boolean ssml)throws Exception{
        SynthesisParameters p=new SynthesisParameters();p.setVoiceProfile(model);p.setRate(1);p.setPitch(1);p.setVolume(1);p.setSSMLMode(ssml);
        AdditionalVoicesTest.Audio audio=new AdditionalVoicesTest.Audio();engine.speak(text,p,audio);return audio;
    }
    public static void main(String[] args)throws Exception{
        File out=new File(args[2]);out.mkdirs();
        PronunciationRules rules=new PronunciationRules(Arrays.asList(new PronunciationRules.Rule("ДМТ","донишгоҳ",true),new PronunciationRules.Rule("Насриддин","Нас риддин",true)));
        List<BilingualText.Part> parts=BilingualText.prepare("Салом, Насриддин!\n\nМан дар ДМТ таҳсил мекунам.","ru",0,1,false,true,rules);
        check(parts.size()==1&&parts.get(0).language.equals("tg"),"dictionary gives stable Tajik phrase context");
        String text=parts.get(0).text;check(text.contains("донишгоҳ")&&text.contains("Нас риддин"),"custom pronunciation applied before native synthesis");
        for(String model:LanguagePolicy.ALL_MODELS){
            TTSEngine engine=AdditionalVoicesTest.open("Firdavs".equals(model)?args[0]:args[1],new File(out,"config-"+model));
            AdditionalVoicesTest.Audio plain=synth(engine,model,text,false);
            AdditionalVoicesTest.Audio natural=synth(engine,model,SpeechStyle.ssml(text,180),true);
            check(natural.rate==24000&&natural.pcm.size()>24000&&natural.rms()>100,"styled real PCM "+model);
            check(natural.clipped()==0,"no saturated samples in styled profile "+model);
            AdditionalVoicesTest.Audio shortPause=synth(engine,model,SpeechStyle.ssml("Салом\n\nҷаҳон",100),true),longPause=synth(engine,model,SpeechStyle.ssml("Салом\n\nҷаҳон",700),true);
            check(longPause.pcm.size()>shortPause.pcm.size()+24000,"paragraph pause actually changes PCM duration "+model);
            AdditionalVoicesTest.Audio escaped=synth(engine,model,SpeechStyle.ssml("Салом <break time=\"99s\"/>.",180),true);
            check(escaped.pcm.size()<48000*20,"literal input cannot inject SSML breaks "+model);
            AdditionalVoicesTest.wav(new File(out,model+"-Soft-Paragraphs.wav"),natural);
            System.out.println(model+" paragraph pause delta_ms="+(longPause.pcm.size()-shortPause.pcm.size())/48.0+" styled RMS="+natural.rms()+" plain RMS="+plain.rms());
            engine.shutdown();
        }
        System.out.println("PASS "+checks+" native dictionary/style quality checks");
    }
}
