package tj.aminjon.sadoi;

import java.util.*;

/** Whitelist excludes document text, diagnostics, paths, caches and migration flags. */
public final class SettingsSchema {
    public static final Set<String> BOOLEANS=Collections.unmodifiableSet(new HashSet<>(Arrays.asList("tajik","check_updates","natural_pitch","follow_app_voice","dictionary_enabled","natural_phrasing","audio_leveling","smooth_joins","ignore_emojis","tone_enabled")));
    private static final Map<String,int[]> INTS=new LinkedHashMap<>();
    static{
        INTS.put("tone_bass",new int[]{-12,12});INTS.put("tone_brightness",new int[]{-6,6});INTS.put("tone_contrast",new int[]{0,100});INTS.put("rate",new int[]{50,250});INTS.put("pitch",new int[]{50,200});INTS.put("punctuation_mode",new int[]{0,1});
        INTS.put("phone_number_mode",new int[]{0,2});
        INTS.put("speech_volume",new int[]{50,200});
        INTS.put("paragraph_pause",new int[]{0,800});INTS.put("comma_pause",new int[]{0,400});INTS.put("sentence_pause",new int[]{0,800});INTS.put("colon_pause",new int[]{0,600});INTS.put("pause_scale",new int[]{50,200});
    }
    public static Map<String,Object> validate(Map<String,?> values){
        Map<String,Object> out=new LinkedHashMap<>();
        for(Map.Entry<String,?> entry:values.entrySet()){
            String key=entry.getKey();Object value=entry.getValue();
            // Old backups remain restorable, but cannot reactivate removed voice modes.
            if("ru_compat".equals(key)){if(!(value instanceof Boolean))throw new IllegalArgumentException("setting_type");continue;}
            if("reading_language".equals(key)){
                if(!(value instanceof Number))throw new IllegalArgumentException("setting_type");
                double n=((Number)value).doubleValue();if(!Double.isFinite(n)||n!=Math.rint(n)||n<0||n>2)throw new IllegalArgumentException("setting_range");continue;
            }
            if(BOOLEANS.contains(key)){if(!(value instanceof Boolean))throw new IllegalArgumentException("setting_type");out.put(key,value);}
            else if(INTS.containsKey(key)){
                if(!(value instanceof Number))throw new IllegalArgumentException("setting_type");double d=((Number)value).doubleValue();int[] range=INTS.get(key);
                if(!Double.isFinite(d)||d!=Math.rint(d)||d<range[0]||d>range[1])throw new IllegalArgumentException("setting_range");out.put(key,(int)d);
            }else if(BuiltinEdits.KEY.equals(key)){
                if(!(value instanceof String))throw new IllegalArgumentException("setting_type");out.put(key,BuiltinEdits.decode((String)value).encode());
            }else if(SymbolPreferences.KEY.equals(key)){
                if(!(value instanceof String))throw new IllegalArgumentException("setting_type");out.put(key,SymbolPreferences.normalize((String)value));
            }else if("ui_language".equals(key)){
                if(!(value instanceof String)||!Arrays.asList("system","ru","tg","en","fa").contains(value))throw new IllegalArgumentException("ui_language");out.put(key,value);
            }else if("voice".equals(key)){
                if(LanguagePolicy.NEURAL.equals(value)){out.put(key,LanguagePolicy.FIRDAVS);continue;}
                if(!(value instanceof String)||!LanguagePolicy.selectedVoice((String)value).equals(value))throw new IllegalArgumentException("voice");out.put(key,value);
            }else if("reading_preset".equals(key)){
                if(!(value instanceof String)||!Arrays.asList("custom","fast","study","slow","book").contains(value))throw new IllegalArgumentException("preset");out.put(key,value);
            }else throw new IllegalArgumentException("unknown_setting");
        }return out;
    }
    public static Set<String> keys(){Set<String> all=new HashSet<>(BOOLEANS);all.addAll(INTS.keySet());all.add("ui_language");all.add("voice");all.add("reading_preset");all.add(SymbolPreferences.KEY);all.add(BuiltinEdits.KEY);return all;}
    private SettingsSchema(){}
}
