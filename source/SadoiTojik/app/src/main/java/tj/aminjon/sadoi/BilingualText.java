package tj.aminjon.sadoi;

import java.util.*;

/** Tajik-only preparation. Legacy method parameters cannot enable a removed voice. */
public final class BilingualText {
    public static final int TAJIK=1;
    public static final class Part {
        public final String language,text;
        public Part(String language,String text){this.language=language;this.text=text;}
    }
    public static List<Part> prepare(String raw,String ignoredLanguage,int ignoredMode,int punctuation,boolean spell,boolean ignored){
        return prepare(raw,ignoredLanguage,ignoredMode,punctuation,spell,ignored,PronunciationRules.EMPTY);
    }
    public static List<Part> prepare(String raw,String ignoredLanguage,int ignoredMode,int punctuation,boolean spell,boolean ignored,PronunciationRules rules){
        return prepare(raw,ignoredLanguage,ignoredMode,punctuation,spell,ignored,rules,false,PhoneNumbers.GROUPED);
    }
    public static List<Part> prepare(String raw,String ignoredLanguage,int ignoredMode,int punctuation,boolean spell,boolean ignored,PronunciationRules rules,boolean ignoreEmojis,int phoneMode){
        return prepare(raw,ignoredLanguage,ignoredMode,punctuation,spell,ignored,rules,ignoreEmojis,phoneMode,"");
    }
    public static List<Part> prepare(String raw,String ignoredLanguage,int ignoredMode,int punctuation,boolean spell,boolean ignored,PronunciationRules rules,boolean ignoreEmojis,int phoneMode,String mutedSymbols){
        if(raw==null||raw.isEmpty())return Collections.emptyList();
        String source=spell?raw:rules.apply(raw);
        if(ignoreEmojis){String filtered=TajikEmotions.strip(source);if(!filtered.equals(source)&&filtered.trim().isEmpty())return Collections.emptyList();source=filtered;}
        if(!spell)source=PhoneNumbers.prepare(source,phoneMode);
        String text=TajikSymbols.prepare(source,punctuation,spell,SymbolPreferences.decode(mutedSymbols));
        return text.isEmpty()?Collections.emptyList():Collections.singletonList(new Part("tg",text));
    }
    private BilingualText(){}
}
