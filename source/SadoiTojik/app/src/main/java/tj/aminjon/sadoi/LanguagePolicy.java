package tj.aminjon.sadoi;

/** Only the bundled Tajik voices are advertised to Android and external clients. */
public final class LanguagePolicy {
    public static final String ROBOT="tg-TJ-formant-robot",FIRDAVS="tg-TJ-Firdavs",FIRUZ="tg-TJ-Firuz",SAFARHUJA="tg-TJ-Safarhuja",NEURAL="tg-TJ-Neural";
    // NEURAL is retained only as a retired identifier for settings/backups/client compatibility.
    public static final java.util.List<String> MODELS=java.util.Collections.unmodifiableList(java.util.Arrays.asList("Firdavs","Firuz","Safarhuja"));
    public static final java.util.List<String> ALL_MODELS=java.util.Collections.unmodifiableList(java.util.Arrays.asList("Firdavs","Firuz","Safarhuja"));
    public enum Availability { NONE,LANGUAGE,COUNTRY }
    public static boolean tajik(String lang){return "tg".equalsIgnoreCase(lang)||"tgk".equalsIgnoreCase(lang)||"tjk".equalsIgnoreCase(lang);}
    /** System-locale adapter only: every returned voice still has a Tajik locale. */
    public static boolean systemLocaleBridge(String lang){return "ru".equalsIgnoreCase(lang)||"rus".equalsIgnoreCase(lang);}
    public static Availability available(String lang,String country,boolean ignored){
        boolean bridge=systemLocaleBridge(lang);
        if(!tajik(lang)&&!bridge)return Availability.NONE;
        if(country==null||country.isEmpty())return Availability.LANGUAGE;
        boolean matches=bridge?("RU".equalsIgnoreCase(country)||"RUS".equalsIgnoreCase(country)):("TJ".equalsIgnoreCase(country)||"TJK".equalsIgnoreCase(country));
        return matches?Availability.COUNTRY:Availability.LANGUAGE;
    }
    public static String defaultVoice(String lang,String country,boolean ignored){return defaultVoice(lang,country,false,FIRDAVS);}
    public static String defaultVoice(String lang,String country,boolean ignored,String selected){
        if(available(lang,country,false)==Availability.NONE)return null;
        return "tg-TJ-"+nativeVoice(selectedVoice(selected));
    }
    public static String selectedVoice(String saved){return FIRUZ.equals(saved)||SAFARHUJA.equals(saved)?saved:FIRDAVS;}
    public static String effectiveVoice(String requested,String lang,String country,boolean ignored,String selected,boolean follow){
        // An explicit supported voice defines its own language. Some intermediary
        // clients retain the phone locale even after selecting a Tajik voice.
        if(requested!=null&&!requested.isEmpty()){
            if(!own(requested))return requested;
            return follow?selectedVoice(selected):NEURAL.equals(requested)?FIRDAVS:requested;
        }
        return defaultVoice(lang,country,false,selected);
    }
    public static String requestError(String requested,String lang,String country,String effective){
        if(requested!=null&&!requested.isEmpty())return own(requested)&&own(effective)?null:"invalid_voice";
        if(available(lang,country,false)==Availability.NONE)return "unsupported_language";
        return own(effective)?null:"invalid_voice";
    }
    public static String nativeVoice(String voice){
        if(ROBOT.equals(voice)||NEURAL.equals(voice))return "Firdavs";
        for(String name:MODELS)if(("tg-TJ-"+name).equals(voice))return name;
        return null;
    }
    public static String displayName(String voice,boolean tajik){
        String model=nativeVoice(voice);
        if("Firuz".equals(model))return tajik?"Фирӯз":"Фируз";
        if("Safarhuja".equals(model))return tajik?"Сафархӯҷа":"Сафархуджа";
        return "Фирдавс";
    }
    public static boolean valid(String voice,boolean ignored){return own(voice);}
    public static boolean own(String voice){return nativeVoice(voice)!=null;}
    public static boolean firdavs(String voice){return "Firdavs".equals(nativeVoice(voice));}
    private LanguagePolicy(){}
}
