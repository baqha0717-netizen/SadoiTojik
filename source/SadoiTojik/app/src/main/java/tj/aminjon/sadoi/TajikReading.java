package tj.aminjon.sadoi;

import java.time.LocalDate;
import java.time.DateTimeException;
import java.util.*;
import java.util.regex.*;

/** Expand common Tajik reading forms before punctuation is named. */
public final class TajikReading {
    private static final String[] MONTHS={"январ","феврал","март","апрел","май","июн","июл","август","сентябр","октябр","ноябр","декабр"};
    private static final String[] DAYS={"","якуми","дуюми","сеюми","чоруми","панҷуми","шашуми","ҳафтуми","ҳаштуми","нуҳуми","даҳуми","ёздаҳуми","дувоздаҳуми","сездаҳуми","чордаҳуми","понздаҳуми","шонздаҳуми","ҳабдаҳуми","ҳаждаҳуми","нуздаҳуми","бистуми","бисту якуми","бисту дуюми","бисту сеюми","бисту чоруми","бисту панҷуми","бисту шашуми","бисту ҳафтуми","бисту ҳаштуми","бисту нуҳуми","сиюми","сию якуми"};
    private static final Pattern TOKEN=Pattern.compile("(?<![\\p{L}\\p{N}])(?:\\+992(?:[ -]?[0-9]){9}(?![0-9])|[0-9]+(?:[./-][0-9]+){2,}|[0-9]{1,2}:[0-9]{2}(?::[0-9]{2})?|[−-]?(?:[0-9]{1,3}(?:[ \\u00a0\\u202f][0-9]{3})+|[0-9]+)(?:[.,][0-9]+)?)(?![\\p{L}\\p{N}])");
    // Rules 27 and 30: written numeric suffixes belong to the spoken numeral.
    // Exclude signed numbers, dates, paths, versions and embedded identifiers.
    private static final Pattern INFLECTED=Pattern.compile("(?<![\\p{L}\\p{N}_+./:\\-])([0-9]{1,12})[-\\u2010\\u2011](юмин|умин|юми|уми|юм|ум|то)(?![\\p{L}\\p{N}_./:\\-])",Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE);
    private static String ordinal(long n){
        String word=TajikText.number(n);
        if(word.endsWith("ду")||word.endsWith("се"))return word+"юм";
        if(word.endsWith("сӣ"))return word.substring(0,word.length()-1)+"июм";
        return word+"ум";
    }
    private static String inflected(String text){
        Matcher m=INFLECTED.matcher(text);StringBuffer out=new StringBuffer();
        while(m.find()){
            String digits=m.group(1),suffix=m.group(2).toLowerCase(Locale.ROOT),replacement=m.group();
            if(digits.charAt(0)!='0'){
                long n=Long.parseLong(digits);
                if(suffix.equals("то")){
                    String word=TajikText.number(n);
                    replacement=(word.endsWith("ӣ")?word.substring(0,word.length()-1)+"и":word)+"то";
                }else replacement=ordinal(n)+(suffix.endsWith("мин")?"ин":suffix.endsWith("и")?"и":"");
            }
            m.appendReplacement(out,Matcher.quoteReplacement(replacement));
        }
        m.appendTail(out);return out.toString();
    }
    private static final Map<String,String> UNITS=new LinkedHashMap<>();
    static {
        UNITS.put("км/соат","километр дар як соат");UNITS.put("м/с","метр дар як сония");
        UNITS.put("км","километр");UNITS.put("кг","килограмм");UNITS.put("см","сантиметр");UNITS.put("мм","миллиметр");
        UNITS.put("мл","миллилитр");UNITS.put("м²","метри мураббаъ");UNITS.put("м³","метри мукааб");
    }
    private static final Map<String,String> ABBREVIATIONS=new LinkedHashMap<>();
    static {ABBREVIATIONS.put("ҶДММ","Ҷамъияти дорои масъулияти маҳдуд");ABBREVIATIONS.put("ҶТ","Ҷумҳурии Тоҷикистон");ABBREVIATIONS.put("СММ","Созмони Милали Муттаҳид");ABBREVIATIONS.put("ДМТ","Донишгоҳи миллии Тоҷикистон");}
    public static Map<String,String> dictionaryEntries(String category){
        Map<String,String> out=new LinkedHashMap<>();
        if(category.equals("units"))out.putAll(UNITS);else if(category.equals("abbreviations"))out.putAll(ABBREVIATIONS);
        else if(category.equals("months"))for(int i=0;i<MONTHS.length;i++)out.put(Integer.toString(i+1),MONTHS[i]);
        else if(category.equals("days"))for(int i=1;i<DAYS.length;i++)out.put(Integer.toString(i),DAYS[i]);return out;
    }
    public static String digits(String token){
        StringBuilder b=new StringBuilder();
        for(int i=0;i<token.length();i++){char c=token.charAt(i);if(c>='0'&&c<='9'){if(b.length()>0)b.append(' ');b.append(TajikText.number(c-'0'));}}
        return b.toString();
    }
    private static String integer(String token){
        if(token.length()>12||(token.length()>1&&token.charAt(0)=='0'))return digits(token);
        return TajikText.number(Long.parseLong(token));
    }
    private static String number(String token){
        String s=token.replaceAll("[ \\u00a0\\u202f]","");
        String sign="";if(s.startsWith("-")||s.startsWith("−")){sign="манфӣ ";s=s.substring(1);}
        int decimal=Math.max(s.indexOf('.'),s.indexOf(','));
        return sign+(decimal<0?integer(s):TajikText.decimal(s.substring(0,decimal),s.substring(decimal+1)));
    }
    private static String expandToken(String token,boolean alreadyClock){
        if(token.startsWith("+992"))return "ҷамъ "+digits(token);
        if(token.indexOf(':')>=0){
            String[] parts=token.split(":");int h=Integer.parseInt(parts[0]),m=Integer.parseInt(parts[1]),s=parts.length==3?Integer.parseInt(parts[2]):-1;
            if(h>23||m>59||s>59)return token;
            String spoken=TajikText.clockTime(h,m,s);
            return alreadyClock?spoken.substring("соат ".length()):spoken;
        }
        if(token.matches("[0-9]+([./-][0-9]+){2,}")){
            String[] parts=token.split("[./-]");
            if(parts.length!=3)return token;
            try {
                int day,month,year;
                if(parts[0].length()==4){year=Integer.parseInt(parts[0]);month=Integer.parseInt(parts[1]);day=Integer.parseInt(parts[2]);}
                else if(parts[2].length()==4){day=Integer.parseInt(parts[0]);month=Integer.parseInt(parts[1]);year=Integer.parseInt(parts[2]);}
                else return token;
                if(year<1)return token;
                LocalDate.of(year,month,day);
                return BuiltinEdits.value("days",DAYS[day])+" "+BuiltinEdits.value("months",MONTHS[month-1])+"и соли "+TajikText.number(year);
            } catch(DateTimeException|NumberFormatException e){return token;}
        }
        return number(token);
    }
    public static String expand(String raw){
        StringBuilder ascii=new StringBuilder();
        for(int i=0;i<raw.length();){int cp=raw.codePointAt(i);i+=Character.charCount(cp);int d=Character.digit(cp,10);if(Character.isDigit(cp)&&d>=0)ascii.append((char)('0'+d));else ascii.appendCodePoint(cp);}
        String text=ascii.toString().replaceAll("(?<=\\d)٫(?=\\d)",".").replaceAll("(?<=\\d)٬(?=\\d)","");
        text=inflected(text);
        for(Map.Entry<String,String> row:UNITS.entrySet())text=text.replaceAll("(?<=\\d)\\s*"+Pattern.quote(row.getKey())+"(?![\\p{L}\\p{N}])",java.util.regex.Matcher.quoteReplacement(" "+BuiltinEdits.value("units",row.getValue())));
        for(Map.Entry<String,String> row:ABBREVIATIONS.entrySet())text=text.replaceAll("(?<![\\p{L}\\p{N}])"+Pattern.quote(row.getKey())+"(?![\\p{L}\\p{N}])",Matcher.quoteReplacement(BuiltinEdits.value("abbreviations",row.getValue())));
        // Normalize only a clock label immediately before a valid HH:mm[:ss].
        // Keep ordinary Tajik phrases such as «соати корӣ» unchanged.
        text=text.replaceAll("(?iu)(?<![\\p{L}\\p{N}_])(соат)и(?=[\\s\\u00a0\\u202f]+(?:[01]?[0-9]|2[0-3]):[0-5][0-9](?::[0-5][0-9])?(?![\\p{L}\\p{N}:]))","$1");
        Matcher matcher=TOKEN.matcher(text);StringBuffer out=new StringBuffer();
        while(matcher.find()){
            boolean clock=text.substring(Math.max(0,matcher.start()-20),matcher.start()).matches("(?isu).*(?<![\\p{L}\\p{N}_])соат[\\s\\u00a0\\u202f]*");
            matcher.appendReplacement(out,Matcher.quoteReplacement(expandToken(matcher.group(),clock)));
        }
        matcher.appendTail(out);return out.toString();
    }
    private TajikReading(){}
}
