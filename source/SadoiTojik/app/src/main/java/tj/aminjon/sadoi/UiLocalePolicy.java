package tj.aminjon.sadoi;

/** Interface locales only. This policy never changes the speech model or TTS language. */
public final class UiLocalePolicy {
    public static String supported(String tag){
        if(tag==null)return "";
        String language=tag.replace('_','-').split("-",2)[0].toLowerCase(java.util.Locale.ROOT);
        if("ru".equals(language)||"rus".equals(language))return "ru";
        if("tg".equals(language)||"tgk".equals(language)||"tjk".equals(language))return "tg";
        if("fa".equals(language)||"fas".equals(language)||"per".equals(language))return "fa";
        if("en".equals(language)||"eng".equals(language))return "en";
        return "";
    }
    public static String resolve(String preference,String... systemTags){
        String manual=supported(preference);
        if(!manual.isEmpty())return manual;
        if(systemTags!=null)for(String tag:systemTags){String result=supported(tag);if(!result.isEmpty())return result;}
        return "en";
    }
    public static boolean rtl(String language){return "fa".equals(language);}
    private UiLocalePolicy(){}
}
