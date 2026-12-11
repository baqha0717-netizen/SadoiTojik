package tj.aminjon.sadoi;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.LocaleList;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.json.JSONObject;

public final class UiLanguage {
    public static final String KEY="ui_language",SYSTEM="system";
    public static final String[] MODES={SYSTEM,"ru","tg","en","fa"};
    private static final Map<String,JSONObject> translations=new HashMap<>();
    public static String mode(Context c){return c.getSharedPreferences("sadoi",0).getString(KEY,SYSTEM);}
    public static String language(Context c){
        LocaleList locales=Resources.getSystem().getConfiguration().getLocales();
        String[] tags=new String[locales.size()];for(int i=0;i<tags.length;i++)tags[i]=locales.get(i).toLanguageTag();
        return UiLocalePolicy.resolve(c==null?SYSTEM:mode(c),tags);
    }
    public static Context wrap(Context c){
        Configuration config=new Configuration(c.getResources().getConfiguration());
        Locale locale=Locale.forLanguageTag(language(c));config.setLocale(locale);config.setLayoutDirection(locale);
        return c.createConfigurationContext(config);
    }
    public static boolean tajik(Context c){return "tg".equals(language(c));}
    public static String choose(Context c,String ru,String tg,String en,String fa){
        switch(language(c)){case "ru":return ru;case "tg":return tg;case "fa":return fa;default:return en;}
    }
    public static String text(Context c,String ru,String tg){
        String language=language(c);
        if("ru".equals(language))return ru;if("tg".equals(language))return tg;
        synchronized(translations){
            JSONObject dictionary=translations.get(language);
            if(dictionary==null&&c!=null){
                try(InputStream in=c.getAssets().open("ui_"+language+".json")){
                    java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();byte[] block=new byte[4096];int n;
                    while((n=in.read(block))!=-1)bytes.write(block,0,n);
                    dictionary=new JSONObject(new String(bytes.toByteArray(),StandardCharsets.UTF_8));
                    translations.put(language,dictionary);
                }catch(Exception error){android.util.Log.e("SadoiTojik","Interface translations unavailable",error);}
            }
            return dictionary==null?ru:dictionary.optString(ru,ru);
        }
    }
    public static String[] options(Context c){return new String[]{choose(c,"Как в телефоне","Мувофиқи телефон","Follow phone language","مطابق زبان تلفن"),"Русский","Тоҷикӣ","English","فارسی"};}
    public static String selectedLabel(Context c){String mode=mode(c);for(int i=0;i<MODES.length;i++)if(MODES[i].equals(mode))return options(c)[i];return options(c)[0];}
    public static String asset(Context c,String prefix){return prefix+"_"+language(c)+".txt";}
    public static String voice(Context c,String voice){
        String model=voice!=null&&voice.startsWith("tg-TJ-")?voice.substring(6):"Firdavs";
        if("en".equals(language(c)))return "Safarhuja".equals(model)?"Safarhuja":"Firuz".equals(model)?"Firuz":"Firdavs";
        if("fa".equals(language(c)))return "Safarhuja".equals(model)?"سفرخواجه":"Firuz".equals(model)?"فیروز":"فردوس";
        return LanguagePolicy.displayName(voice,tajik(c));
    }
    private UiLanguage(){}
}
