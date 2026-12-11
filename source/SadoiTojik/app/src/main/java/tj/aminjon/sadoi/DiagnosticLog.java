package tj.aminjon.sadoi;

import android.content.Context;
import android.os.Build;
import android.os.Process;
import android.media.AudioManager;
import android.provider.Settings;
import android.system.Os;
import android.system.OsConstants;
import android.content.ComponentName;
import android.content.pm.ServiceInfo;
import android.view.accessibility.AccessibilityManager;
import android.accessibilityservice.AccessibilityServiceInfo;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

/** Local, bounded journal: event metadata only. Never receives the spoken text. */
public final class DiagnosticLog {
    public static final String PACKAGE=AppIdentity.PACKAGE;
    public static final String NONCE=PACKAGE+":diagnostic_id";
    private static final Object LOCK=new Object();
    private static final LinkedHashMap<String,Receipt> receipts=new LinkedHashMap<>();
    public static final class Receipt {
        public final String voice,status;public final long bytes;public final int sampleRate;
        Receipt(String voice,String status,long bytes,int rate){this.voice=voice;this.status=status;this.bytes=bytes;sampleRate=rate;}
    }
    private static DiagnosticStore store(Context c){return new DiagnosticStore(c.getFilesDir());}
    public static boolean enabled(Context c){return c.getSharedPreferences("diagnostics",Context.MODE_PRIVATE).getBoolean("journal_enabled",false);}
    public static void setEnabled(Context c,boolean value){c.getSharedPreferences("diagnostics",Context.MODE_PRIVATE).edit().putBoolean("journal_enabled",value).commit();}
    public static void event(Context c,String code,String metadata){
        try{store(c).event(enabled(c),code,metadata);
            if("RHVOICE_NATIVE_ERROR".equals(code))store(c).issue(code,"native_type=ERROR; native_message=omitted",true,false);
        }catch(RuntimeException ignored){}
    }
    public static void fault(Context c,String stage,Throwable error){
        boolean engine=stage.startsWith("VOICE_")||"SYNTH_UNEXPECTED".equals(stage);
        problem(c,stage,DiagnosticStore.safeThrowable(error),engine,false);
    }
    public static void problem(Context c,String stage,String metadata,boolean engine,boolean preserveRecent){
        try{store(c).issue(stage,metadata,engine,preserveRecent);}catch(RuntimeException ignored){}
    }
    public static void engineError(Context c,int code,String voice){
        problem(c,"SYNTH_ERROR","code="+code+" voice="+(LanguagePolicy.MODELS.contains(voice)?voice:"mixed_or_unknown"),true,false);
    }
    public static String lastError(Context c){return UiText.display(store(c).lastError());}
    public static void clearLastError(Context c){store(c).clearLastError();}
    public static String localeToken(String value){return value==null?"null":value.matches("[A-Za-z]{0,3}")?value:"other";}
    public static String nonce(String value){return value!=null&&value.matches("[a-zA-Z0-9-]{1,64}")?value:"";}
    public static void receipt(Context c,String id,String voice,String status,long bytes,int sampleRate){
        id=nonce(id);if(id.isEmpty())return;
        synchronized(LOCK){
            receipts.put(id,new Receipt(voice,status,bytes,sampleRate));
            while(receipts.size()>24)receipts.remove(receipts.keySet().iterator().next());
        }
        event(c,"TEST_RECEIPT","id="+id+" voice="+voice+" status="+status+" pcm_bytes="+bytes+" sample_rate="+sampleRate);
    }
    public static Receipt receipt(String id){synchronized(LOCK){return receipts.get(id);}}
    public static String journal(Context c){
        return UiText.display("REGULAR_EVENTS journal_enabled="+enabled(c)+"\n"+store(c).events()+"\nERRORS_AND_UI_DELAYS (saved independently)\n"+store(c).issues());
    }
    public static void clear(Context c){
        store(c).clearJournal();c.getSharedPreferences("diagnostics",Context.MODE_PRIVATE).edit().putLong("exit_after",System.currentTimeMillis()).commit();
        synchronized(LOCK){receipts.clear();}
    }
    public static String systemEngine(Context c){
        try{String v=Settings.Secure.getString(c.getContentResolver(),"tts_default_synth");return v==null?"(не задан / муайян нашудааст)":v;}
        catch(RuntimeException e){return "(недоступно / дастнорас)";}
    }
    public static String snapshot(Context c){
        StringBuilder b=new StringBuilder();
        b.append("Садои тоҷик "+AppVersion.NAME+" — диагностика / ташхис\n");
        b.append("Diagnostic journal enabled: ").append(enabled(c)).append("; errors saved independently\n");
        b.append("Caller identity: immediate UID/package only; active accessibility service is not caller proof.\n");
        b.append("Дата / Сана: ").append(new Date()).append("\n");
        b.append("Телефон / Телефон: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append("\n");
        b.append("Android: ").append(Build.VERSION.RELEASE).append("; API ").append(Build.VERSION.SDK_INT).append("\n");
        b.append("ABI: ").append(Arrays.toString(Build.SUPPORTED_ABIS)).append("; process64=").append(Process.is64Bit()).append("\n");
        try{b.append("Memory page size: ").append(Os.sysconf(OsConstants._SC_PAGESIZE)).append("\n");}catch(Exception ignored){}
        b.append("Язык телефона / Забони телефон: ").append(Locale.getDefault().toLanguageTag()).append("\n");
        b.append("Языки моделей / Забонҳои модел: tg-TJ (tgk-TJK)\n");
        b.append("System locale adapter: ru/rus -> selected tg-TJ voice; Russian acoustic voice absent\n");
        b.append("Voice profile: quality=max; natural_pitch=").append(c.getSharedPreferences("sadoi",Context.MODE_PRIVATE).getBoolean("natural_pitch",true)).append("; punctuation_mode=").append(c.getSharedPreferences("sadoi",Context.MODE_PRIVATE).getInt("punctuation_mode",TajikSymbols.ALL)).append("; symbol_names=").append(TajikSymbols.mappedCount()).append("; emoji_names=").append(TajikEmotions.mappedCount()).append("; reading_forms=031\n");
        String chosen=LanguagePolicy.selectedVoice(c.getSharedPreferences("sadoi",Context.MODE_PRIVATE).getString("voice",LanguagePolicy.FIRDAVS));
        b.append("Выбранный голос / Овози интихобшуда: ").append(chosen).append("; follow_app_voice=").append(c.getSharedPreferences("sadoi",Context.MODE_PRIVATE).getBoolean("follow_app_voice",true)).append("; reading_language=tg; cache_policy=retain_two_groups\n");
        b.append("Speech profile 070: dictionary_rules=").append(PronunciationStore.rules(c).size()).append("; natural_phrasing=").append(c.getSharedPreferences("sadoi",Context.MODE_PRIVATE).getBoolean("natural_phrasing",true)).append("; paragraph_pause_ms=").append(c.getSharedPreferences("sadoi",Context.MODE_PRIVATE).getInt("paragraph_pause",180)).append("\n");
        android.content.SharedPreferences prefs=c.getSharedPreferences("sadoi",Context.MODE_PRIVATE);
        b.append("Text options: ignore_emojis=").append(prefs.getBoolean("ignore_emojis",false)).append("; phone_number_mode=").append(PhoneNumbers.mode(prefs.getInt("phone_number_mode",PhoneNumbers.GROUPED))).append(" (0=digits,1=grouped,2=pairs)\n");
        b.append("Symbol selection: excluded_count=").append(SymbolPreferences.decode(prefs.getString(SymbolPreferences.KEY,"")).size()).append("; explicit_spelling=all_symbols\n");
        b.append("Output volume: ").append(SpeechVolume.percent(prefs.getInt("speech_volume",SpeechVolume.DEFAULT))).append("%; boosted_peaks=soft_limited; system_volume=unchanged\n");
        b.append("Reading preset: ").append(prefs.getString("reading_preset","custom")).append("; comma_ms=").append(prefs.getInt("comma_pause",0)).append("; sentence_ms=").append(prefs.getInt("sentence_pause",0)).append("; colon_ms=").append(prefs.getInt("colon_pause",0)).append("; scale_percent=").append(prefs.getInt("pause_scale",100)).append("; leveling=").append(prefs.getBoolean("audio_leveling",false)).append("; smooth_joins=").append(prefs.getBoolean("smooth_joins",false)).append("\n");
        b.append("Системный выбор / Интихоби система: ").append(systemEngine(c)).append("\n");
        b.append("Наш пакет / Бастаи мо: ").append(PACKAGE).append("\n");
        try{
            ServiceInfo s=c.getPackageManager().getServiceInfo(new ComponentName(c,TajikTtsService.class),0);
            b.append("Сервис / Хизмат: enabled=").append(s.enabled).append("; exported=").append(s.exported).append("; appEnabled=").append(s.applicationInfo.enabled).append("\n");
        }catch(Exception e){b.append("Сервис / Хизмат: ").append(e.getClass().getSimpleName()).append("\n");}
        try{
            AudioManager a=(AudioManager)c.getSystemService(Context.AUDIO_SERVICE);
            b.append("Громкость / Баландии садо: media=").append(a.getStreamVolume(AudioManager.STREAM_MUSIC)).append('/').append(a.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
            b.append("; accessibility=").append(a.getStreamVolume(AudioManager.STREAM_ACCESSIBILITY)).append('/').append(a.getStreamMaxVolume(AudioManager.STREAM_ACCESSIBILITY)).append("\n");
        }catch(RuntimeException e){b.append("Volume unavailable\n");}
        try{
            AccessibilityManager a=(AccessibilityManager)c.getSystemService(Context.ACCESSIBILITY_SERVICE);
            b.append("Активное экранное чтение / Хондани экран: ");
            List<AccessibilityServiceInfo> list=a.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_SPOKEN);
            if(list.isEmpty())b.append("нет / нест");
            for(AccessibilityServiceInfo s:list)b.append(s.getId()).append(' ');b.append("\n");
        }catch(RuntimeException e){b.append("Accessibility status unavailable\n");}
        for(String model:LanguagePolicy.ALL_MODELS){
            File root=new File(c.getFilesDir(),FirdavsEngine.dataRoot(model));
            b.append("Распакованные данные / Маълумоти овоз: model=").append(model).append("; ready=").append(new File(root,"ready").isFile());
            b.append("; voice.data=").append(new File(root,"voices/"+model+"/24000/voice.data").length());
            b.append("; g2p.fst=").append(new File(root,"languages/Tajik/g2p.fst").length()).append("\n");
        }
        b.append("Свободная память / Хотираи озод: ").append(c.getFilesDir().getUsableSpace()).append(" bytes\n");
        return UiText.display(b.toString());
    }
    public static String export(Context c){return UiText.display(snapshot(c)+"\nLAST_ENGINE_ERROR\n"+lastError(c)+"\n"+journal(c)+"\n"+ProcessExitSummary.describe(c));}
}
