package tj.aminjon.sadoi;

import com.github.olga_yakovleva.rhvoice.TTSClient;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Streams Tajik speech parts as one utterance, with one PCM format. */
public final class BilingualSynthesis {
    public interface Speaker { void speak(String model,String text,TTSClient client)throws Exception; }
    public static String models(List<BilingualText.Part> parts,String tajik){
        Set<String> models=new LinkedHashSet<>();for(BilingualText.Part p:parts)models.add(tajik);
        return String.join("+",models);
    }
    public static boolean render(List<BilingualText.Part> parts,String tajik,Speaker speaker,TTSClient output,BooleanSupplier cancelled)throws Exception{
        return render(parts,tajik,speaker,output,cancelled,false,false);
    }
    public static boolean render(List<BilingualText.Part> parts,String tajik,Speaker speaker,TTSClient output,BooleanSupplier cancelled,boolean leveling,boolean smooth)throws Exception{
        return render(parts,tajik,speaker,output,cancelled,leveling,smooth,100);
    }
    public static boolean render(List<BilingualText.Part> parts,String tajik,Speaker speaker,TTSClient output,BooleanSupplier cancelled,boolean leveling,boolean smooth,int volume)throws Exception{
        return render(parts,tajik,speaker,output,cancelled,leveling,smooth,volume,ToneSettings.NEUTRAL);
    }
    public static boolean render(List<BilingualText.Part> parts,String tajik,Speaker speaker,TTSClient output,BooleanSupplier cancelled,boolean leveling,boolean smooth,int volume,ToneSettings tone)throws Exception{
        final int[] rate={0};final boolean[] stopped={false};
        TTSClient bridge=new TTSClient(){
            public boolean setSampleRate(int value){
                if(stopped[0]||cancelled.getAsBoolean())return false;
                if(rate[0]!=0&&value!=rate[0])throw new IllegalStateException("Incompatible voice sample rates");
                if(rate[0]==0){rate[0]=value;if(!output.setSampleRate(value))stopped[0]=true;}
                return !stopped[0];
            }
            public boolean playSpeech(short[] samples){
                if(stopped[0]||cancelled.getAsBoolean())return false;
                if(!output.playSpeech(samples))stopped[0]=true;
                return !stopped[0];
            }
        };
        PcmStream processed=leveling||smooth||SpeechVolume.percent(volume)!=100||tone.active()?new PcmStream(bridge,leveling,smooth,volume,tone):null;
        for(int index=0;index<parts.size();index++){
            BilingualText.Part p=parts.get(index);
            if(stopped[0]||cancelled.getAsBoolean())return false;
            if(processed!=null)processed.beginPart(index>0);
            speaker.speak(tajik,p.text,processed==null?bridge:processed);
            if(stopped[0]||cancelled.getAsBoolean())return false;
            if(processed!=null&&!processed.endPart(index+1<parts.size()))return false;
        }
        return !stopped[0]&&!cancelled.getAsBoolean();
    }
    private BilingualSynthesis(){}
}
