package tj.aminjon.sadoi;

import android.media.AudioFormat;
import android.speech.tts.SynthesisCallback;
import android.speech.tts.SynthesisRequest;
import android.speech.tts.TextToSpeech;
import android.speech.tts.TextToSpeechService;
import android.speech.tts.Voice;
import java.util.Collections;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;

/** Android owns playback/queuing; cancellation invalidates only the active generation. */
public final class TajikTtsService extends TextToSpeechService {
    public static final String VOICE=LanguagePolicy.ROBOT;
    public static final String FIRDAVS=LanguagePolicy.FIRDAVS;
    private final FirdavsEngine firdavs=new FirdavsEngine();
    private final AtomicLong generation=new AtomicLong();
    private final java.util.concurrent.ExecutorService preloader=java.util.concurrent.Executors.newSingleThreadExecutor();
    private android.content.SharedPreferences settings;
    private android.content.SharedPreferences.OnSharedPreferenceChangeListener settingsListener;
    private volatile boolean closing;
    private final java.util.Set<String> pendingWarm=java.util.concurrent.ConcurrentHashMap.newKeySet();
    private String selected(){return LanguagePolicy.selectedVoice(getSharedPreferences("sadoi",MODE_PRIVATE).getString("voice",FIRDAVS));}
    private boolean follow(){return getSharedPreferences("sadoi",MODE_PRIVATE).getBoolean("follow_app_voice",true);}
    private void warm(String model){
        if(closing||!pendingWarm.add(model))return;
        try{preloader.execute(()->{
            if(closing||Thread.currentThread().isInterrupted()){pendingWarm.remove(model);return;}
            try{long start=android.os.SystemClock.elapsedRealtime();firdavs.prepare(this,model);DiagnosticLog.event(this,"VOICE_WARM","model="+model+" ms="+(android.os.SystemClock.elapsedRealtime()-start));}
            catch(Exception|LinkageError e){if(!closing)DiagnosticLog.fault(this,"VOICE_WARM_FAILED",e);}finally{pendingWarm.remove(model);}
        });}catch(java.util.concurrent.RejectedExecutionException ignored){pendingWarm.remove(model);}
    }
    @Override public void onCreate(){
        super.onCreate();DiagnosticLog.event(this,"SERVICE_CREATE","pid="+android.os.Process.myPid());
        settings=getSharedPreferences("sadoi",MODE_PRIVATE);
        settingsListener=(prefs,key)->{
            if("voice".equals(key)||"follow_app_voice".equals(key)){
                // Cancellation is checked against the selection captured by each request.
                // A delayed UI preference callback must not invalidate an already-new request.
                DiagnosticLog.event(this,"VOICE_SWITCH","selected="+selected()+" follow_app="+follow());
                warm(LanguagePolicy.nativeVoice(selected()));
            }
        };
        settings.registerOnSharedPreferenceChangeListener(settingsListener);
        String first=LanguagePolicy.nativeVoice(selected());warm(first);
        for(String model:LanguagePolicy.ALL_MODELS)if(!model.equals(first))warm(model);
    }
    @Override public android.os.IBinder onBind(android.content.Intent intent){DiagnosticLog.event(this,"SERVICE_BIND",intent==null?"null":"TTS_BIND");return super.onBind(intent);}
    @Override protected String[] onGetLanguage(){return new String[]{"tgk","TJK",""};}
    @Override protected int onIsLanguageAvailable(String lang,String country,String variant){
        LanguagePolicy.Availability availability=LanguagePolicy.available(lang,country,false);
        if(availability==LanguagePolicy.Availability.NONE){
            DiagnosticLog.event(this,"LANG_UNSUPPORTED","language="+DiagnosticLog.localeToken(lang)+" country="+DiagnosticLog.localeToken(country)+" variant="+DiagnosticLog.localeToken(variant));
            return TextToSpeech.LANG_NOT_SUPPORTED;
        }
        return availability==LanguagePolicy.Availability.COUNTRY?TextToSpeech.LANG_COUNTRY_AVAILABLE:TextToSpeech.LANG_AVAILABLE;
    }
    @Override protected int onLoadLanguage(String lang,String country,String variant){int status=onIsLanguageAvailable(lang,country,variant);DiagnosticLog.event(this,"LOAD_LANGUAGE","lang="+DiagnosticLog.localeToken(lang)+" country="+DiagnosticLog.localeToken(country)+" result="+status);return status;}
    @Override public List<Voice> onGetVoices(){
        List<Voice> voices=new java.util.ArrayList<>();
        for(String name:LanguagePolicy.MODELS){
            voices.add(new Voice("tg-TJ-"+name,new Locale("tg","TJ"),Voice.QUALITY_NORMAL,Voice.LATENCY_NORMAL,false,Collections.emptySet()));
        }
        voices.add(new Voice(VOICE,new Locale("tg","TJ"),Voice.QUALITY_NORMAL,Voice.LATENCY_NORMAL,false,Collections.singleton("tj.aminjon.sadoi.legacy-alias-firdavs")));
        return voices;
    }
    @Override public String onGetDefaultVoiceNameFor(String lang,String country,String variant){
        String voice=LanguagePolicy.defaultVoice(lang,country,false,selected());
        DiagnosticLog.event(this,"DEFAULT_VOICE","lang="+DiagnosticLog.localeToken(lang)+" country="+DiagnosticLog.localeToken(country)+" voice="+voice);return voice;
    }
    @Override public int onIsValidVoiceName(String name){return LanguagePolicy.valid(name,false)?TextToSpeech.SUCCESS:TextToSpeech.ERROR;}
    @Override public int onLoadVoice(String name){
        DiagnosticLog.event(this,"LOAD_VOICE","voice="+(LanguagePolicy.own(name)?name:"unknown"));
        if(onIsValidVoiceName(name)!=TextToSpeech.SUCCESS)return TextToSpeech.ERROR;
        String effective=LanguagePolicy.effectiveVoice(name,"tg","TJ",false,selected(),follow());
        try{firdavs.prepare(this,LanguagePolicy.nativeVoice(effective));}catch(Exception|LinkageError e){DiagnosticLog.fault(this,"VOICE_LOAD_FAILED",e);return TextToSpeech.ERROR;}
        return onIsValidVoiceName(name);
    }
    @Override protected void onStop(){generation.incrementAndGet();DiagnosticLog.event(this,"SERVICE_STOP","");}
    @Override protected void onSynthesizeText(SynthesisRequest request,SynthesisCallback callback){
        final long requestStarted=System.nanoTime();
        final long token=generation.get();
        DiagnosticCallback monitored=new DiagnosticCallback(this,callback,"","unknown",requestStarted);
        java.util.function.BooleanSupplier cancelled=()->token!=generation.get()||closing;
        try{
            String id=request.getParams()==null?"":request.getParams().getString(DiagnosticLog.NONCE,"");
            final String selectionAtStart=selected();
            final boolean followAtStart=follow();
            String voice=LanguagePolicy.effectiveVoice(request.getVoiceName(),request.getLanguage(),request.getCountry(),false,selectionAtStart,followAtStart);
            monitored.identify(id,LanguagePolicy.own(voice)?LanguagePolicy.nativeVoice(voice):"unknown");
            DiagnosticLog.event(this,"SYNTH_CALLER",CallerIdentity.describe(this,request.getCallerUid()));
            DiagnosticLog.event(this,"SYNTH_REQUEST","voice="+(LanguagePolicy.own(voice)?voice:"invalid_or_missing")+" requested_voice="+(LanguagePolicy.own(request.getVoiceName())?request.getVoiceName():"unknown")+" follow_app="+follow()+" lang="+DiagnosticLog.localeToken(request.getLanguage())+" country="+DiagnosticLog.localeToken(request.getCountry())+" rate="+request.getSpeechRate()+" pitch="+request.getPitch()+" chars="+request.getCharSequenceText().length()+" test="+DiagnosticLog.nonce(id));
            int mode=BilingualText.TAJIK;
            int punctuation=getSharedPreferences("sadoi",MODE_PRIVATE).getInt("punctuation_mode",TajikSymbols.ALL);
            boolean spell=request.getParams()!=null&&request.getParams().getBoolean(DiagnosticLog.PACKAGE+":spell",false);
            PronunciationRules rules=request.getParams()!=null&&request.getParams().getBoolean(DiagnosticLog.PACKAGE+":skip_dictionary",false)?PronunciationRules.EMPTY:PronunciationStore.rules(this,voice);
            boolean ignoreEmojis=getSharedPreferences("sadoi",MODE_PRIVATE).getBoolean("ignore_emojis",false);
            int phoneMode=PhoneNumbers.mode(getSharedPreferences("sadoi",MODE_PRIVATE).getInt("phone_number_mode",PhoneNumbers.GROUPED));
            String mutedSymbols=getSharedPreferences("sadoi",MODE_PRIVATE).getString(SymbolPreferences.KEY,"");
            BuiltinEdits builtin=request.getParams()!=null&&request.getParams().getBoolean(DiagnosticLog.PACKAGE+":skip_builtin_dictionary",false)&&request.getCallerUid()==android.os.Process.myUid()?BuiltinEdits.EMPTY:BuiltinDictionaryStore.forSpeech(this);
            List<BilingualText.Part> parts=BuiltinEdits.use(builtin,()->BilingualText.prepare(request.getCharSequenceText().toString(),"tg",mode,punctuation,spell,false,rules,ignoreEmojis,phoneMode,mutedSymbols));
            final boolean affectsTajik=followAtStart&&parts.stream().anyMatch(part->"tg".equals(part.language));
            cancelled=()->RequestGuard.cancelled(token,generation.get(),closing,affectsTajik,selectionAtStart,selected());
            String nativeRequested=LanguagePolicy.nativeVoice(voice);
            String tajik=LanguagePolicy.MODELS.contains(nativeRequested)?nativeRequested:LanguagePolicy.nativeVoice(selected());
            DiagnosticLog.event(this,"BILINGUAL_PLAN","dictionary_rules="+rules.size()+" parts="+parts.size()+" models="+BilingualSynthesis.models(parts,tajik)+" mode="+mode);
            monitored.identify(id,BilingualSynthesis.models(parts,tajik));
            synthesize(request,monitored,cancelled,voice,parts,tajik);
        }catch(RuntimeException|LinkageError e){
            if(token==generation.get()&&!closing){
                DiagnosticLog.fault(this,"SYNTH_UNEXPECTED",e);
                monitored.noteDetailedFailure();monitored.error(TextToSpeech.ERROR_SYNTHESIS);
            }
        }finally{
            // Framework completion is required after error(), rejected PCM and stop,
            // including failures in text/dictionary preparation before native synthesis.
            monitored.complete(cancelled.getAsBoolean());
        }
    }

    private void synthesize(SynthesisRequest request,SynthesisCallback callback,java.util.function.BooleanSupplier cancelled,String voice,List<BilingualText.Part> parts,String tajik){
        String reason=LanguagePolicy.requestError(request.getVoiceName(),request.getLanguage(),request.getCountry(),voice);
        if(reason!=null){
            DiagnosticLog.problem(this,"SYNTH_REJECTED","code=-8 reason="+reason
                +" requested_voice="+(LanguagePolicy.own(request.getVoiceName())?request.getVoiceName():"unknown_or_missing")
                +" lang="+DiagnosticLog.localeToken(request.getLanguage())+" country="+DiagnosticLog.localeToken(request.getCountry()),true,false);
            if(callback instanceof DiagnosticCallback)((DiagnosticCallback)callback).noteDetailedFailure();
            callback.error(TextToSpeech.ERROR_INVALID_REQUEST);return;
        }
        if(LanguagePolicy.own(request.getVoiceName())&&!LanguagePolicy.tajik(request.getLanguage())){
            DiagnosticLog.event(this,"EXPLICIT_VOICE_LANGUAGE","requested_lang="+DiagnosticLog.localeToken(request.getLanguage())+" actual_language=tg voice="+voice);
        }
        if((request.getVoiceName()==null||request.getVoiceName().isEmpty())&&LanguagePolicy.systemLocaleBridge(request.getLanguage())){
            DiagnosticLog.event(this,"SYSTEM_LOCALE_BRIDGE","requested_lang="+DiagnosticLog.localeToken(request.getLanguage())+" actual_language=tg voice="+voice);
        }
        if(LanguagePolicy.own(voice)){
            if(VOICE.equals(voice))DiagnosticLog.event(this,"LEGACY_ROBOT_REDIRECT","native_voice=Firdavs");
            speakFirdavs(request,callback,cancelled,parts,tajik);return;
        }
        callback.error(TextToSpeech.ERROR_INVALID_REQUEST);
    }
    private String voiceFor(SynthesisRequest request){
        String voice=request.getVoiceName();
        return LanguagePolicy.effectiveVoice(voice,request.getLanguage(),request.getCountry(),false,selected(),follow());
    }
    private void speakFirdavs(SynthesisRequest request,SynthesisCallback callback,java.util.function.BooleanSupplier cancelled,List<BilingualText.Part> parts,String tajik){
        final boolean[] started={false},failed={false};
        final FirdavsEngine.Options options=new FirdavsEngine.Options(this);
        try{
            if(cancelled.getAsBoolean())return;
            BilingualSynthesis.render(parts,tajik,(model,text,client)->{
                DiagnosticLog.event(this,"BILINGUAL_PART","model="+model+" chars="+text.length());
                firdavs.speak(this,model,text,request.getSpeechRate(),request.getPitch(),client,options);
            },new com.github.olga_yakovleva.rhvoice.TTSClient(){
                @Override public boolean setSampleRate(int rate){
                    if(cancelled.getAsBoolean())return false;
                    if(started[0])return true;
                    started[0]=callback.start(rate,AudioFormat.ENCODING_PCM_16BIT,1)==TextToSpeech.SUCCESS;
                    if(!started[0])failed[0]=true;
                    return started[0];
                }
                @Override public boolean playSpeech(short[] samples){
                    if(cancelled.getAsBoolean()||failed[0])return false;
                    if(!started[0]&&!setSampleRate(24000))return false;
                    int max=callback.getMaxBufferSize()&~1;
                    if(max<=0){failed[0]=true;return false;}
                    byte[] bytes=new byte[Math.min(max,Math.max(2,samples.length*2))];
                    for(int pos=0;pos<samples.length;){
                        if(cancelled.getAsBoolean())return false;
                        int n=Math.min(bytes.length/2,samples.length-pos);
                        for(int i=0;i<n;i++){short value=samples[pos+i];bytes[2*i]=(byte)value;bytes[2*i+1]=(byte)(value>>8);}
                        if(callback.audioAvailable(bytes,0,n*2)!=TextToSpeech.SUCCESS){failed[0]=true;return false;}
                        pos+=n;
                    }
                    return true;
                }
            },cancelled,options.leveling,options.joins,options.volume,options.tone);
            if(!cancelled.getAsBoolean()){
                if(!started[0]&&!failed[0])started[0]=callback.start(24000,AudioFormat.ENCODING_PCM_16BIT,1)==TextToSpeech.SUCCESS;
                if(started[0]&&!failed[0])callback.done();else callback.error(TextToSpeech.ERROR_OUTPUT);
            }
        }catch(Exception|LinkageError e){if(!cancelled.getAsBoolean()){DiagnosticLog.fault(this,"VOICE_SYNTH_FAILED",e);if(callback instanceof DiagnosticCallback)((DiagnosticCallback)callback).noteDetailedFailure();callback.error(TextToSpeech.ERROR_SYNTHESIS);}}
    }
    @Override public void onDestroy(){closing=true;generation.incrementAndGet();if(settings!=null&&settingsListener!=null)settings.unregisterOnSharedPreferenceChangeListener(settingsListener);preloader.shutdownNow();firdavs.close();super.onDestroy();DiagnosticLog.event(this,"SERVICE_DESTROY","");}
}
