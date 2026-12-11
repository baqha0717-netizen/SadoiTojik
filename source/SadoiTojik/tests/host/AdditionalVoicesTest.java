import com.github.olga_yakovleva.rhvoice.*;
import tj.aminjon.sadoi.*;
import java.io.*;
import java.util.*;

/** Exercises the exact supplied models with their own supplied language data. */
public final class AdditionalVoicesTest {
    static int checks;
    static void check(boolean ok,String reason){checks++;if(!ok)throw new AssertionError(reason);}
    static final class Audio implements TTSClient {
        final ByteArrayOutputStream pcm=new ByteArrayOutputStream();int rate,blocks,limit=Integer.MAX_VALUE;
        public boolean setSampleRate(int value){rate=value;return true;}
        public boolean playSpeech(short[] samples){blocks++;if(blocks>limit)return false;for(short s:samples){pcm.write(s&255);pcm.write((s>>8)&255);}return true;}
        double rms(){byte[] b=pcm.toByteArray();double sum=0;for(int i=0;i<b.length;i+=2){short v=(short)((b[i]&255)|(b[i+1]<<8));sum+=(double)v*v;}return b.length==0?0:Math.sqrt(sum/(b.length/2));}
        int clipped(){byte[] b=pcm.toByteArray();int count=0;for(int i=0;i<b.length;i+=2){int v=(short)((b[i]&255)|(b[i+1]<<8));if(Math.abs(v)>=32760)count++;}return count;}
    }
    static Audio speak(TTSEngine engine,String model,String text,double speed,double pitch,int limit)throws Exception{
        SynthesisParameters p=new SynthesisParameters();p.setVoiceProfile(model);p.setRate(speed);p.setPitch(FirdavsProfile.pitch((int)(pitch*100),false));p.setVolume(1);
        Audio out=new Audio();out.limit=limit;engine.speak(text,p,out);return out;
    }
    static TTSEngine open(String path,File config)throws Exception{
        config.mkdirs();TTSEngine engine=new TTSEngine(path,config.toString(),new String[0],"",(tag,level,msg)->{if(level==LogLevel.ERROR)System.err.println(tag+": "+msg);});
        FirdavsProfile.configure(engine);return engine;
    }
    static void wav(File file,Audio a)throws Exception{
        byte[] pcm=a.pcm.toByteArray();try(DataOutputStream out=new DataOutputStream(new FileOutputStream(file))){
            out.writeBytes("RIFF");out.writeInt(Integer.reverseBytes(36+pcm.length));out.writeBytes("WAVEfmt ");out.writeInt(Integer.reverseBytes(16));
            out.writeShort(Short.reverseBytes((short)1));out.writeShort(Short.reverseBytes((short)1));out.writeInt(Integer.reverseBytes(a.rate));out.writeInt(Integer.reverseBytes(a.rate*2));
            out.writeShort(Short.reverseBytes((short)2));out.writeShort(Short.reverseBytes((short)16));out.writeBytes("data");out.writeInt(Integer.reverseBytes(pcm.length));out.write(pcm);
        }
    }
    public static void main(String[] args)throws Exception{
        File out=new File(args[2]);out.mkdirs();
        String prose="Салом, Тоҷикистон! Қалам. Ғазал. Ҳаво. Ҷаҳон. Рӯз. Тоҷикӣ. Ман ба забони тоҷикӣ сухан мегӯям.";
        String rich=TajikSymbols.prepare("😊 😢 😡 😂 👍🏽 🇹🇯 !? 31.10.2026. Соати 14:30. 12,5 фоиз. 25км.",TajikSymbols.ALL,false);
        TTSEngine engine=open(args[1],new File(out,"config-extra"));
        Set<String> loaded=new HashSet<>();for(VoiceInfo voice:engine.getVoices()){loaded.add(voice.getName());check("tg".equals(voice.getLanguage().getAlpha2Code()),"actual voice locale");}
        check(loaded.equals(new HashSet<>(Arrays.asList("Firuz","Safarhuja"))),"both new models loaded with supplied language");
        byte[] previous=null;
        for(String model:new String[]{"Firuz","Safarhuja"}){
            Audio normal=speak(engine,model,prose,1,1,Integer.MAX_VALUE);
            check(normal.rate==24000&&normal.pcm.size()>24000,"real PCM "+model);check(normal.rms()>100,"non-silent model "+model);
            check(normal.clipped()==0,"no saturated samples in prose "+model);
            if(previous!=null)check(!Arrays.equals(previous,normal.pcm.toByteArray()),"voices produce different waveforms");previous=normal.pcm.toByteArray();
            Audio fast=speak(engine,model,prose,1.8,1,Integer.MAX_VALUE);check(fast.pcm.size()<normal.pcm.size(),"speed works "+model);
            Audio changedPitch=speak(engine,model,"Салом, Тоҷикистон!",1,1.25,Integer.MAX_VALUE);check(changedPitch.pcm.size()>1000,"manual pitch works "+model);
            Audio named=speak(engine,model,rich,1,1,Integer.MAX_VALUE);check(named.pcm.size()>24000&&named.rms()>100,"emoji punctuation dates numbers "+model);
            check(named.clipped()==0,"no saturated samples in expanded names "+model);
            Audio spelled=speak(engine,model,TajikSymbols.prepare("қғҳҷӯӣ !?",TajikSymbols.ALL,true),1,1,Integer.MAX_VALUE);check(spelled.pcm.size()>24000,"character reading "+model);
            Audio cancelled=speak(engine,model,prose,1,1,2);check(cancelled.blocks==3&&cancelled.pcm.size()<normal.pcm.size(),"cancellation obeyed "+model);
            Audio again=speak(engine,model,"Раҳмат!",1,1,Integer.MAX_VALUE);check(again.pcm.size()>1000,"reuse after stop "+model);
            wav(new File(out,model+"-Preview.wav"),normal);wav(new File(out,model+"-Emotions-and-Reading.wav"),named);
            System.out.println(model+" duration="+normal.pcm.size()/(normal.rate*2.0)+" RMS="+normal.rms());
        }
        // Exercise native release/reinitialization across the two distinct Tajik
        // phoneme inventories. The app likewise retains only one bundle at once.
        engine.shutdown();
        for(String model:new String[]{"Firdavs","Firuz","Firdavs","Safarhuja"}){
            boolean old="Firdavs".equals(model);engine=open(old?args[0]:args[1],new File(out,old?"config-original":"config-extra"));
            Audio a=speak(engine,model,"Салом, ҷаҳон!",1,1,Integer.MAX_VALUE);check(a.pcm.size()>1000&&a.rms()>100,"bundle switch "+model);engine.shutdown();
        }
        System.out.println("PASS "+checks+" new-voice native integration checks");
    }
}
