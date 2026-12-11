import com.github.olga_yakovleva.rhvoice.*;
import tj.aminjon.sadoi.FirdavsProfile;
import tj.aminjon.sadoi.TajikSymbols;
import java.io.*;
import java.util.*;

public final class FirdavsTest {
    static int checks=0;
    static void check(boolean ok,String msg){checks++;if(!ok)throw new AssertionError(msg);}
    static final class Audio implements TTSClient {
        ByteArrayOutputStream pcm=new ByteArrayOutputStream();int rate=0,blocks=0,limit=Integer.MAX_VALUE;
        @Override public boolean setSampleRate(int value){rate=value;return true;}
        @Override public boolean playSpeech(short[] samples){
            blocks++;if(blocks>limit)return false;
            for(short s:samples){pcm.write(s&255);pcm.write((s>>8)&255);}return true;
        }
    }
    static Audio synth(TTSEngine engine,String text,double rate,double pitch,int blocks)throws Exception{
        SynthesisParameters p=new SynthesisParameters();p.setVoiceProfile("Firdavs");p.setRate(rate);p.setPitch(pitch);
        Audio a=new Audio();a.limit=blocks;engine.speak(text,p,a);return a;
    }
    static void wav(File target,Audio a)throws Exception{
        byte[] pcm=a.pcm.toByteArray();
        try(DataOutputStream out=new DataOutputStream(new FileOutputStream(target))){
            out.writeBytes("RIFF");out.writeInt(Integer.reverseBytes(36+pcm.length));out.writeBytes("WAVEfmt ");out.writeInt(Integer.reverseBytes(16));
            out.writeShort(Short.reverseBytes((short)1));out.writeShort(Short.reverseBytes((short)1));out.writeInt(Integer.reverseBytes(a.rate));
            out.writeInt(Integer.reverseBytes(a.rate*2));out.writeShort(Short.reverseBytes((short)2));out.writeShort(Short.reverseBytes((short)16));
            out.writeBytes("data");out.writeInt(Integer.reverseBytes(pcm.length));out.write(pcm);
        }
    }
    public static void main(String[] args)throws Exception{
        File out=new File(args[1]);out.mkdirs();
        TTSEngine engine=new TTSEngine(args[0],out.getAbsolutePath(),new String[0],"",(tag,level,msg)->{if(level==LogLevel.ERROR)System.err.println(tag+": "+msg);});
        FirdavsProfile.configure(engine);
        check(engine.getVoices().size()==1,"one bundled voice");VoiceInfo voice=engine.getVoices().get(0);
        check(voice.getName().equals("Firdavs"),"Firdavs found");check(voice.getLanguage().getAlpha2Code().equals("tg"),"Tajik locale");
        String text="Салом! Ин овози Фирдавс аст. Ман ба забони тоҷикӣ сухан мегӯям. Соати чордаҳ ва сӣ дақиқа. Қалам. Ғазал. Ҳаво. Ҷаҳон. Рӯз. Тоҷикӣ.";
        Audio normal=synth(engine,text,1,1,Integer.MAX_VALUE),fast=synth(engine,text,1.8,1,Integer.MAX_VALUE),slow=synth(engine,text,.7,1,Integer.MAX_VALUE),high=synth(engine,"Салом!",1,1.5,Integer.MAX_VALUE);
        check(normal.rate==24000,"24kHz");check(normal.pcm.size()>24000,"nonempty audio");
        check(fast.pcm.size()<normal.pcm.size()&&normal.pcm.size()<slow.pcm.size(),"speed controls duration");
        check(high.pcm.size()>1000,"pitch works");
        Audio numbers=synth(engine,"14:30. 2026. 35 фоиз.",1,1,Integer.MAX_VALUE);check(numbers.pcm.size()>10000,"native numbers frontend");
        Audio cancel=synth(engine,text,1,1,2);check(cancel.blocks==3,"cancellation obeyed");check(cancel.pcm.size()<normal.pcm.size(),"cancel shortens output");
        String punctuation=TajikSymbols.prepare("!? . , : ; \"\" ( ) [ ] { } @ # %",TajikSymbols.ALL,false);
        Audio named=synth(engine,punctuation,1,1,Integer.MAX_VALUE);check(named.pcm.size()>24000,"Tajik punctuation labels synthesize");
        wav(new File(out,"Firdavs-Tajik-Symbols.wav"),named);
        String emotions=TajikSymbols.prepare("Салом 😊 😢 😡 😍 😱 👨‍👩‍👧‍👦 👍🏽 🇹🇯 :-)",TajikSymbols.ISOLATED,false);
        Audio feelings=synth(engine,emotions,1,1,Integer.MAX_VALUE);
        check(feelings.rate==24000&&feelings.pcm.size()>24000,"Tajik emotion names produce PCM");
        wav(new File(out,"Firdavs-Tajik-Emotions.wav"),feelings);
        String reading=TajikSymbols.prepare("31.10.2026. Соати 14:30. 12,5 фоиз. 25км. ҶТ.",TajikSymbols.ISOLATED,false);
        Audio expanded=synth(engine,reading,1,1,Integer.MAX_VALUE);
        check(expanded.pcm.size()>24000,"expanded dates and numbers produce PCM");
        wav(new File(out,"Firdavs-Tajik-Reading.wav"),expanded);
        Audio again=synth(engine,"Салом, Тоҷикистон!",1,1,Integer.MAX_VALUE);check(again.pcm.size()>1000,"engine reusable after cancellation");
        byte[] b=normal.pcm.toByteArray();long sum=0;int peak=0;
        for(int i=0;i<b.length;i+=2){short n=(short)((b[i]&255)|(b[i+1]<<8));sum+=(long)n*n;peak=Math.max(peak,Math.abs((int)n));}
        double rms=Math.sqrt(sum/(b.length/2.0));check(rms>100,"audible PCM");
        wav(new File(out,"Firdavs-Preview.wav"),normal);wav(new File(out,"Firdavs-Slow.wav"),slow);wav(new File(out,"Firdavs-Numbers.wav"),numbers);
        engine.shutdown();System.out.println("PASS "+checks+" Firdavs integration checks; sampleRate="+normal.rate+"; duration="+(normal.pcm.size()/(normal.rate*2.0))+"; peak="+peak+"; rms="+rms);
    }
}
