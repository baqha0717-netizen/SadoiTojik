package tj.aminjon.sadoi;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.*;

/** Tajik spoken names, shared by character navigation and normal TTS requests. */
public final class TajikSymbols {
    public static final int ALL=0,ISOLATED=1,NONE=2;
    private static final Map<Integer,String> NAMES=new LinkedHashMap<>();
    private static final Map<Integer,String> RUSSIAN_NAMES=new LinkedHashMap<>();
    private static final Map<String,String> LABELS=new HashMap<>();
    private static final Map<Integer,String> LETTERS=new HashMap<>();
    private static final List<String> INLINE=new ArrayList<>();
    private static final Map<Pattern,String> INLINE_RULES=new LinkedHashMap<>();
    static {
        symbol("!！","аломати нидо","восклицательный знак","знак восклицания","восклицание","exclamation mark");
        symbol("?？؟","аломати савол","вопросительный знак","знак вопроса","вопрос","question mark");
        symbol(".。","нуқта","точка","full stop","period");
        symbol(",،，","вергул","запятая","comma");
        symbol(":：","дунуқта","двоеточие","colon");
        symbol(";؛；","нуқтавергул","точка с запятой","semicolon");
        symbol("…","сенуқта","многоточие","ellipsis","...");
        symbol("-‐‑","нимтире","дефис","hyphen");
        symbol("–—―","тире","тире","длинное тире","короткое тире","dash");
        symbol("−","аломати тарҳ","минус","minus");
        symbol("+＋","аломати ҷамъ","плюс","plus");
        symbol("=＝","аломати баробарӣ","равно","знак равенства","equals");
        symbol("<＜","хурдтар","меньше","знак меньше","less than");
        symbol(">＞","калонтар","больше","знак больше","greater than");
        symbol("≤","хурдтар ё баробар","меньше или равно");symbol("≥","калонтар ё баробар","больше или равно");
        symbol("≠","нобаробар","не равно");symbol("≈","тақрибан баробар","приблизительно равно");
        symbol("±","ҷамъ ё тарҳ","плюс минус","плюс-минус");
        symbol("×✕","аломати зарб","знак умножения","умножить");symbol("÷","аломати тақсим","знак деления","разделить");
        symbol("∞","беохирӣ","бесконечность");symbol("√","решаи квадратӣ","квадратный корень");
        symbol("%％","фоиз","процент","процентов","percent");symbol("‰","ҳазоряк","промилле");
        symbol("@＠","аломати почтаи электронӣ","собака","собачка","знак собаки","at sign");
        symbol("#＃","панҷара","решетка","решётка","хеш","hash");
        symbol("$＄","доллар","доллар","dollar");symbol("€","евро","евро");symbol("₽","рубл","рубль","рублей");
        symbol("£","фунт","фунт","фунт стерлингов");symbol("¥","иена","иена");symbol("¢","сент","цент");
        symbol("&＆","аломати ва","амперсанд","знак и","ampersand");
        symbol("*＊","ситорача","звездочка","звёздочка","звезда","asterisk");
        symbol("^＾","аломати дараҷа","крышка","циркумфлекс","карет","caret");
        symbol("_＿","хатти поён","подчеркивание","подчёркивание","нижнее подчеркивание","нижнее подчёркивание","underscore");
        symbol("~～","мавҷак","тильда","tilde");
        symbol("/／","хатти каҷ","косая черта","слеш","slash");
        symbol("\\＼","хатти каҷи баръакс","обратная косая черта","обратный слеш","бэкслеш","backslash");
        symbol("|｜","хатти амудӣ","вертикальная черта","вертикальная линия","vertical bar");
        symbol("¦","хатти амудии канда","разорванная вертикальная черта");
        symbol("\"","нохунак","кавычка","кавычки","двойная кавычка","double quote");
        symbol("'ʼ","нохунаки якка","апостроф","одинарная кавычка","apostrophe");
        symbol("`","нохунаки баръакс","обратная кавычка","гравис","backtick");
        symbol("«“„‹‘‚","нохунаки кушода","открывающая кавычка","левая кавычка","открывающие кавычки");
        symbol("»”›’","нохунаки пӯшида","закрывающая кавычка","правая кавычка","закрывающие кавычки");
        symbol("(（","қавси даврашакли кушода","левая скобка","открывающая скобка","левая круглая скобка","открывающая круглая скобка");
        symbol(")）","қавси даврашакли пӯшида","правая скобка","закрывающая скобка","правая круглая скобка","закрывающая круглая скобка");
        symbol("[［","қавси мураббаи кушода","левая квадратная скобка","открывающая квадратная скобка");
        symbol("]］","қавси мураббаи пӯшида","правая квадратная скобка","закрывающая квадратная скобка");
        symbol("{｛","қавси шаклдори кушода","левая фигурная скобка","открывающая фигурная скобка");
        symbol("}｝","қавси шаклдори пӯшида","правая фигурная скобка","закрывающая фигурная скобка");
        symbol("°","дараҷа","градус","знак градуса");symbol("№","рақам","номер","знак номера");
        symbol("§","банд","параграф","знак параграфа");symbol("©","ҳуқуқи муаллиф","копирайт","знак авторского права");
        symbol("®","тамғаи бақайдгирифташуда","зарегистрированный товарный знак");symbol("™","тамғаи тиҷоратӣ","товарный знак");
        symbol("•·‣▪◦","нуқтаи рӯйхат","маркер","маркер списка","bullet");
        symbol("→","тирча ба рост","стрелка вправо");symbol("←","тирча ба чап","стрелка влево");
        symbol("↑","тирча ба боло","стрелка вверх");symbol("↓","тирча ба поён","стрелка вниз");
        symbol("↔","тирча ба ду тараф","двунаправленная стрелка");
        symbol("✓✔","аломати тасдиқ","галочка");symbol("✗✘","аломати рад","крестик");
        symbol("😀😃😄🙂😊","чеҳраи хандон","улыбающееся лицо","смайлик");
        symbol("😂🤣","ханда бо ашк","смех до слез","смех до слёз");symbol("😢😭","чеҳраи гирён","плачущее лицо");
        symbol("❤♥","дил","красное сердце","сердце");symbol("👍","ангушти тасдиқ","палец вверх");symbol("👎","ангушти рад","палец вниз");
        symbol("⚠","огоҳӣ","предупреждение");symbol("☀","офтоб","солнце");symbol("☁","абр","облако");
        alias("фосила","пробел","space");alias("сатри нав","новая строка","перевод строки","line feed");
        alias("табулятсия","табуляция","tab");
        String[][] alphabet={{"а","а"},{"б","бе"},{"в","ве"},{"г","ге"},{"ғ","ғе"},{"д","де"},{"е","йэ"},{"ё","йо"},{"ж","же"},{"з","зе"},{"и","и"},{"ӣ","ӣ"},{"й","йот"},{"к","ка"},{"қ","қе"},{"л","ле"},{"м","ме"},{"н","не"},{"о","о"},{"п","пе"},{"р","ре"},{"с","се"},{"т","те"},{"у","у"},{"ӯ","ӯ"},{"ф","фе"},{"х","хе"},{"ҳ","ҳе"},{"ч","че"},{"ҷ","ҷе"},{"ш","ше"},{"ъ","сакта"},{"э","э"},{"ю","йу"},{"я","йа"},{"ы","и"},{"ь","аломати нармӣ"},{"щ","шч"},{"ц","тсэ"}};
        for(String[] row:alphabet)LETTERS.put(row[0].codePointAt(0),row[1]);
        String[] latin={"эй","би","си","ди","и","эф","ҷи","эйч","ай","ҷей","кей","эл","эм","эн","оу","пи","кю","ар","эс","ти","ю","ви","дабл ю","икс","уай","зэд"};
        for(int i=0;i<26;i++)LETTERS.put((int)'a'+i,"ҳарфи лотинии "+latin[i]);
        for(String label:LABELS.keySet())if(label.indexOf(' ')>0)INLINE.add(label);
        Collections.sort(INLINE,(a,b)->Integer.compare(b.length(),a.length()));
        for(String label:INLINE)INLINE_RULES.put(Pattern.compile("(?iu)(?<![\\p{L}\\p{N}])"+Pattern.quote(label).replace("е","\\E[её]\\Q")+"(?![\\p{L}\\p{N}])"),LABELS.get(label));
    }
    private static void symbol(String chars,String name,String... labels){for(int i=0;i<chars.length();){int c=chars.codePointAt(i);i+=Character.charCount(c);NAMES.put(c,name);RUSSIAN_NAMES.put(c,labels.length==0?name:labels[0]);}alias(name,labels);}
    public static Map<Integer,String> catalog(boolean tajik){return Collections.unmodifiableMap(tajik?NAMES:RUSSIAN_NAMES);}
    public static Map<String,String> dictionarySymbols(){Map<String,String> out=new LinkedHashMap<>();for(Map.Entry<Integer,String> e:NAMES.entrySet()){String glyph=new String(Character.toChars(e.getKey()));TajikEmotions.Match m=TajikEmotions.match(glyph,0);if(m==null||m.end!=glyph.length())out.put(glyph,e.getValue());}out.put("пробел","фосила");out.put("новая строка","сатри нав");out.put("табуляция","табулятсия");return out;}
    public static Map<String,String> dictionaryLetters(){Map<String,String> out=new TreeMap<>();for(Map.Entry<Integer,String> e:LETTERS.entrySet())out.put(new String(Character.toChars(e.getKey())),e.getValue());return out;}
    private static String spoken(String name){return name==null?null:BuiltinEdits.value("symbols",name);}
    private static boolean allowedLabel(String name,Set<Integer> muted){
        // Names supplied by a screen reader do not identify a width variant.
        // Use the first (usual) glyph for that spoken name.
        for(Map.Entry<Integer,String> entry:NAMES.entrySet())if(entry.getValue().equals(name))return !muted.contains(entry.getKey());
        return true;
    }
    private static String silent(int cp){
        String name=NAMES.get(cp);
        for(int cue:new int[]{'.',',','!','?',':',';','…'})if(name!=null&&name.equals(NAMES.get(cue)))return cue=='…'?"...":String.valueOf((char)cue);
        return " ";
    }
    private static String emojiNames(String text,Set<Integer> muted){
        StringBuilder out=new StringBuilder();
        for(int i=0;i<text.length();){
            TajikEmotions.Match e=TajikEmotions.match(text,i);
            if(e!=null){int cp=text.codePointAt(i);boolean skip=muted.contains(cp)&&Character.getType(cp)==Character.OTHER_SYMBOL;out.append(' ');if(!skip)out.append(e.name).append(' ');i=e.end;}
            else{int cp=text.codePointAt(i);i+=Character.charCount(cp);out.appendCodePoint(cp);}
        }
        return out.toString().replaceAll("[ \\t]+"," ").trim();
    }
    private static void alias(String name,String... labels){for(String label:labels)LABELS.put(key(label),name);}
    private static String key(String s){return Normalizer.normalize(s,Normalizer.Form.NFC).toLowerCase(Locale.ROOT).replace('ё','е').trim().replaceAll("\\s+"," ");}
    public static String character(int cp){
        if(cp==' '||cp==0xA0)return spoken("фосила");
        if(cp=='\n'||cp=='\r')return spoken("сатри нав");if(cp=='\t')return spoken("табулятсия");
        String glyph=new String(Character.toChars(cp));
        TajikEmotions.Match emotion=TajikEmotions.match(glyph,0);
        if(emotion!=null&&emotion.end==glyph.length())return emotion.name;
        String name=NAMES.get(cp);if(name!=null)return spoken(name);
        String letter=LETTERS.get(Character.toLowerCase(cp));if(letter!=null){String reading=BuiltinEdits.value("letters",letter);return Character.isUpperCase(cp)?(reading.startsWith("ҳарфи лотинии ")?"ҳарфи калони лотинии "+reading.substring("ҳарфи лотинии ".length()):"ҳарфи калони "+reading):reading;}
        if(Character.isDigit(cp))return TajikText.number(Character.digit(cp,10));
        if(Character.isLetter(cp))return "ҳарфи юникод "+TajikText.number(cp);
        return "рамзи юникод "+TajikText.number(cp);
    }
    private static boolean invisible(int cp){return cp==0xFE0F||cp==0xFE0E||cp==0x200D||Character.getType(cp)==Character.FORMAT;}
    private static boolean symbolic(int cp){int t=Character.getType(cp);return NAMES.containsKey(cp)||t==Character.MATH_SYMBOL||t==Character.CURRENCY_SYMBOL||t==Character.MODIFIER_SYMBOL||t==Character.OTHER_SYMBOL||t==Character.CONNECTOR_PUNCTUATION||t==Character.DASH_PUNCTUATION||t==Character.START_PUNCTUATION||t==Character.END_PUNCTUATION||t==Character.INITIAL_QUOTE_PUNCTUATION||t==Character.FINAL_QUOTE_PUNCTUATION||t==Character.OTHER_PUNCTUATION;}
    private static boolean onlySymbols(String text){boolean found=false;for(int i=0;i<text.length();){int cp=text.codePointAt(i);i+=Character.charCount(cp);if(Character.isWhitespace(cp)||invisible(cp))continue;if(!symbolic(cp))return false;found=true;}return found;}
    public static boolean isSymbol(int cp){return symbolic(cp);}
    public static boolean isInvisible(int cp){return invisible(cp);}
    public static boolean onlySymbolRequest(String text){return onlySymbols(text);}
    public static String translateLabels(String text){
        String s=TajikEmotions.labels(text),translated=LABELS.get(key(s));if(translated!=null)return spoken(translated);
        for(Map.Entry<Pattern,String> rule:INLINE_RULES.entrySet())s=rule.getKey().matcher(s).replaceAll(Matcher.quoteReplacement(spoken(rule.getValue())));
        return s;
    }
    public static String wholeLabel(String text){String emotion=TajikEmotions.exactLabel(text);return emotion!=null?emotion:spoken(LABELS.get(key(text)));}
    public static String prepare(String raw,int mode,boolean spell){
        return prepare(raw,mode,spell,Collections.emptySet());
    }
    public static String prepare(String raw,int mode,boolean spell,Set<Integer> muted){
        if(raw==null||raw.isEmpty())return "";
        String s=Normalizer.normalize(raw,Normalizer.Form.NFC);
        if("\r\n".equals(s))return spoken("сатри нав");
        if(spell){StringBuilder b=new StringBuilder();for(int i=0;i<s.length();){TajikEmotions.Match e=TajikEmotions.match(s,i);if(e!=null){b.append(e.name).append(". ");i=e.end;continue;}int cp=s.codePointAt(i);i+=Character.charCount(cp);if(!invisible(cp))b.append(character(cp)).append(". ");}return b.toString().trim();}
        if(s.codePointCount(0,s.length())==1){int cp=s.codePointAt(0);return symbolic(cp)&&muted.contains(cp)?"":character(cp);}
        boolean symbolRequest=onlySymbols(s);
        s=TajikEmotions.labels(s);
        String translated=LABELS.get(key(s));if(translated!=null)return allowedLabel(translated,muted)?spoken(translated):"";
        // Distinct multiword labels can be inserted into a sentence by a screen reader.
        // Ambiguous words such as "точка" are translated only as a whole utterance.
        for(Map.Entry<Pattern,String> rule:INLINE_RULES.entrySet())s=rule.getKey().matcher(s).replaceAll(Matcher.quoteReplacement(allowedLabel(rule.getValue(),muted)?spoken(rule.getValue()):" "));
        s=TajikReading.expand(emojiNames(s,muted));
        boolean expand=mode==ALL||symbolRequest;
        if(!expand&&muted.isEmpty())return s;
        StringBuilder out=new StringBuilder();
        boolean named=false;
        for(int i=0;i<s.length();){
            if(s.startsWith("...",i)&&expand){if(!muted.contains((int)'…')){out.append(' ').append(spoken("сенуқта")).append("... ");named=true;}else out.append("...");i+=3;continue;}
            int cp=s.codePointAt(i);i+=Character.charCount(cp);
            if(invisible(cp))continue;
            if(symbolic(cp)){
                if(muted.contains(cp)){out.append(silent(cp));continue;}
                if(!expand){out.appendCodePoint(cp);continue;}
                out.append(' ').append(character(cp));named=true;
                // Keep sentence boundaries as silent prosody cues for RHVoice.
                if(cp=='.'||cp=='!'||cp=='?'||cp==','||cp==';'||cp==':')out.appendCodePoint(cp);
                out.append(' ');
            }else out.appendCodePoint(cp);
        }
        if(symbolRequest&&!named&&!muted.isEmpty()&&onlySymbols(out.toString()))return "";
        return out.toString().replaceAll("[ \\t]+"," ").trim();
    }
    public static int mappedCount(){return NAMES.size();}
    private TajikSymbols(){}
}
