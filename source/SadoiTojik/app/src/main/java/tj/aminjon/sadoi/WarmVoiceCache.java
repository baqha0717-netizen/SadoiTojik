package tj.aminjon.sadoi;

import com.github.olga_yakovleva.rhvoice.*;
import java.util.*;

/** Two compatible Tajik data groups stay open; native calls serialize per engine. */
public final class WarmVoiceCache implements AutoCloseable {
    public interface Factory { TTSEngine open(String group)throws Exception; }
    public interface Operation { void run(TTSEngine engine)throws Exception; }
    private static final class Slot {
        TTSEngine engine;final Set<String> warm=new HashSet<>();
    }
    private final Factory factory;
    private final Slot original=new Slot(),extra=new Slot();
    private volatile boolean closed;
    public WarmVoiceCache(Factory factory){this.factory=factory;}
    public static String group(String model){
        if(!LanguagePolicy.ALL_MODELS.contains(model))throw new IllegalArgumentException("Unknown voice");
        return "Firdavs".equals(model)?"original":"extra";
    }
    private Slot slot(String model){String group=group(model);return "original".equals(group)?original:extra;}
    private TTSEngine engine(Slot slot,String model)throws Exception{
        if(closed)throw new IllegalStateException("Voice cache closed");
        if(slot.engine==null)slot.engine=factory.open(group(model));
        return slot.engine;
    }
    public void use(String model,Operation operation)throws Exception{
        Slot slot=slot(model);
        synchronized(slot){operation.run(engine(slot,model));slot.warm.add(model);}
    }
    public void warm(String model)throws Exception{
        Slot slot=slot(model);
        synchronized(slot){
            TTSEngine engine=engine(slot,model);
            if(slot.warm.contains(model))return;
            SynthesisParameters params=new SynthesisParameters();params.setVoiceProfile(model);params.setRate(1);params.setPitch(1);params.setVolume(1);
            // Real synthesis initializes the acoustic model. Discard the audio;
            // constructing TTSEngine/getVoices alone only loads its metadata.
            engine.speak("а",params,new TTSClient(){
                public boolean setSampleRate(int rate){return !closed&&!Thread.currentThread().isInterrupted();}
                public boolean playSpeech(short[] samples){return !closed&&!Thread.currentThread().isInterrupted();}
            });
            if(!closed&&!Thread.currentThread().isInterrupted())slot.warm.add(model);
        }
    }
    @Override public void close(){
        closed=true;
        for(Slot slot:new Slot[]{original,extra})synchronized(slot){
            if(slot.engine!=null){slot.engine.shutdown();slot.engine=null;}
            slot.warm.clear();
        }
    }
}
