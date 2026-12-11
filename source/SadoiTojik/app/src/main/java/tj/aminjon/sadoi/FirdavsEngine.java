package tj.aminjon.sadoi;

import android.content.Context;
import android.content.res.AssetManager;
import com.github.olga_yakovleva.rhvoice.TTSEngine;
import com.github.olga_yakovleva.rhvoice.TTSClient;
import com.github.olga_yakovleva.rhvoice.SynthesisParameters;
import com.github.olga_yakovleva.rhvoice.VoiceInfo;
import java.io.*;

/** Keeps both compatible voice groups ready for switching without reinitialization. */
public final class FirdavsEngine {
    public static final String ORIGINAL_ROOT="rhvoice-firdavs-profile061",EXTRA_ROOT="rhvoice-extra-profile061";
    private WarmVoiceCache cache;
    private boolean closed;
    public static String dataRoot(String model){return "Firdavs".equals(model)?ORIGINAL_ROOT:EXTRA_ROOT;}
    private synchronized WarmVoiceCache cache(Context context){
        if(closed)throw new IllegalStateException("Voice service closed");
        if(cache==null){Context app=context.getApplicationContext();cache=new WarmVoiceCache(group->open(app,group));}
        return cache;
    }
    public void prepare(Context context,String model)throws Exception{cache(context).warm(model);}
    private TTSEngine open(Context context,String group)throws Exception{
        String bundle="original".equals(group)?ORIGINAL_ROOT:EXTRA_ROOT;
        DiagnosticLog.event(context,"VOICE_PREPARE","bundle="+bundle);
        File root=new File(context.getFilesDir(),bundle);
        if(!new File(root,"ready").isFile()){
            DiagnosticLog.event(context,"VOICE_EXTRACT","begin bundle="+bundle);
            File staging=new File(context.getFilesDir(),bundle+"-installing");
            remove(staging);if(!staging.mkdirs())throw new IOException("Cannot create voice directory");
            copy(context.getAssets(),ORIGINAL_ROOT.equals(bundle)?"rhvoice":"rhvoice-extra",staging);
            for(String name:LanguagePolicy.ALL_MODELS)if(dataRoot(name).equals(bundle)&&!new File(staging,"voices/"+name+"/24000/voice.data").isFile())throw new IOException("Incomplete voice resources");
            if(!new File(staging,"languages/Tajik/g2p.fst").isFile())throw new IOException("Incomplete language resources");
            try(FileOutputStream out=new FileOutputStream(new File(staging,"ready"))){out.write(1);}
            remove(root);if(!staging.renameTo(root))throw new IOException("Cannot finish voice installation");
            DiagnosticLog.event(context,"VOICE_EXTRACT","complete");
        }
        File config=new File(context.getFilesDir(),"rhvoice-config-"+bundle);
        if(!config.isDirectory()&&!config.mkdirs())throw new IOException("Cannot create voice configuration");
        TTSEngine candidate=new TTSEngine(root.getAbsolutePath(),config.getAbsolutePath(),new String[0],"",(tag,level,message)->{
            if(level==com.github.olga_yakovleva.rhvoice.LogLevel.ERROR){DiagnosticLog.event(context,"RHVOICE_NATIVE_ERROR","type=ERROR (native message excluded)");}
        });
        try{FirdavsProfile.configure(candidate);}catch(RuntimeException e){candidate.shutdown();throw e;}
        for(String name:LanguagePolicy.ALL_MODELS)if(dataRoot(name).equals(bundle)){
            boolean found=false;for(VoiceInfo info:candidate.getVoices())if(name.equals(info.getName()))found=true;
            if(!found){candidate.shutdown();throw new IOException("Bundled voice was not loaded by RHVoice");}
        }
        DiagnosticLog.event(context,"VOICE_READY","bundle="+bundle+" native=loaded");
        return candidate;
    }
    public static final class Options {
        public final ToneSettings tone;public final boolean natural,smooth,leveling,joins;public final int paragraph,comma,sentence,colon,scale,volume;
        public Options(Context context){
            java.util.Map<String,?> values=context.getSharedPreferences("sadoi",Context.MODE_PRIVATE).getAll();
            tone=ToneSettings.from(values);natural=bool(values,"natural_pitch",true);smooth=bool(values,"natural_phrasing",true);leveling=bool(values,"audio_leveling",false);joins=bool(values,"smooth_joins",false);
            paragraph=number(values,"paragraph_pause",180);comma=number(values,"comma_pause",0);sentence=number(values,"sentence_pause",0);colon=number(values,"colon_pause",0);scale=number(values,"pause_scale",100);
            volume=SpeechVolume.percent(number(values,"speech_volume",SpeechVolume.DEFAULT));
        }
        private static boolean bool(java.util.Map<String,?> values,String key,boolean fallback){Object v=values.get(key);return v instanceof Boolean?(Boolean)v:fallback;}
        private static int number(java.util.Map<String,?> values,String key,int fallback){Object v=values.get(key);return v instanceof Integer?(Integer)v:fallback;}
    }
    public void speak(Context context,String model,String text,int rate,int pitch,TTSClient client)throws Exception{
        speak(context,model,text,rate,pitch,client,new Options(context));
    }
    public void speak(Context context,String model,String text,int rate,int pitch,TTSClient client,Options options)throws Exception{
        cache(context).use(model,engine->{
            SynthesisParameters params=new SynthesisParameters();params.setVoiceProfile(model);
            boolean natural=options.natural;
            params.setRate(Math.max(.5,Math.min(2.5,rate/100.0)));params.setPitch(FirdavsProfile.pitch(pitch,natural));params.setVolume(1);
            DiagnosticLog.event(context,"VOICE_PROFILE","model="+model+" quality=max native_punctuation=none natural_pitch="+natural+" requested_pitch="+pitch+" effective_pitch="+params.getPitch()+" intonation=questions_exclamations_v1");
            boolean smooth=LanguagePolicy.MODELS.contains(model)&&options.smooth;
            params.setSSMLMode(smooth);
            String spoken=smooth?SpeechStyle.ssml(text,options.paragraph,options.comma,options.sentence,options.colon,options.scale):text;
            engine.speak(spoken,params,client);
        });
    }
    public void close(){
        WarmVoiceCache current;synchronized(this){closed=true;current=cache;}
        if(current!=null)current.close();
    }
    private static void copy(AssetManager assets,String path,File target)throws IOException{
        String[] children=assets.list(path);
        if(children!=null&&children.length>0){
            if(!target.isDirectory()&&!target.mkdirs())throw new IOException("Cannot create "+target.getName());
            for(String name:children)copy(assets,path+"/"+name,new File(target,name));
        }else{
            try(InputStream in=assets.open(path);OutputStream out=new FileOutputStream(target)){
                byte[] bytes=new byte[32768];int n;while((n=in.read(bytes))!=-1)out.write(bytes,0,n);
            }
        }
    }
    private static void remove(File file)throws IOException{
        if(!file.exists())return;
        File[] children=file.listFiles();if(children!=null)for(File child:children)remove(child);
        if(!file.delete())throw new IOException("Cannot remove incomplete voice data");
    }
}
