package tj.aminjon.sadoi;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Experimental Tajik Cyrillic front end. No network, recorded voice or model. */
public final class TajikText {
    private static final String[] ONES = {"сифр","як","ду","се","чор","панҷ","шаш","ҳафт","ҳашт","нуҳ"};
    private static final String[] TEENS = {"даҳ","ёздаҳ","дувоздаҳ","сездаҳ","чордаҳ","понздаҳ","шонздаҳ","ҳабдаҳ","ҳаждаҳ","нуздаҳ"};
    private static final String[] TENS = {"","","бист","сӣ","чил","панҷоҳ","шаст","ҳафтод","ҳаштод","навад"};
    private static final Pattern NUMBERS = Pattern.compile("[0-9]+(?:[.,][0-9]+)?");
    private static final Pattern CLOCK = Pattern.compile("(?iu)(?<![\\p{L}\\p{N}_])(?:соати?[\\s\\u00a0\\u202f]+)?([01]?[0-9]|2[0-3]):([0-5][0-9])(?::([0-5][0-9]))?(?![\\p{L}\\p{N}:])");
    private static final String VOWELS = "aeiouO";
    private TajikText() {}

    public static String number(long n) {
        if (n < 0) return "манфӣ " + number(-n);
        if (n < 10) return ONES[(int)n];
        if (n < 20) return TEENS[(int)n-10];
        if (n < 100) return n%10==0 ? TENS[(int)n/10] : ((n/10==3 ? "сию " : TENS[(int)n/10]+"у ")+number(n%10));
        if (n < 1000) return (n/100 == 1 ? "сад" : number(n/100) + "сад") + (n%100 == 0 ? "" : "у " + number(n%100));
        long unit; String name;
        if (n < 1_000_000L) {unit=1000; name="ҳазор";}
        else if (n < 1_000_000_000L) {unit=1_000_000; name="миллион";}
        else {unit=1_000_000_000L; name="миллиард";}
        return number(n/unit) + " " + name + (n%unit == 0 ? "" : "у " + number(n%unit));
    }

    /** Enclitic conjunction for the hour before minutes; keep vowel endings pronounceable. */
    public static String clockHour(long hour) {
        String value=number(hour);
        return value+(value.endsWith("у")?"ву":value.endsWith("е")?"ю":"у");
    }

    private static final String[] DECIMAL_DENOMINATORS={"","даҳ","сад","ҳазор","даҳ ҳазор","сад ҳазор","миллион","даҳ миллион","сад миллион","миллиард","даҳ миллиард","сад миллиард","триллион"};

    /** Keep the written precision: leading fractional zeros select the denominator. */
    public static String decimal(String whole,String fraction) {
        if(!whole.matches("[0-9]+")||!fraction.matches("[0-9]+"))throw new IllegalArgumentException("decimal");
        if(fraction.length()>=DECIMAL_DENOMINATORS.length)return readInteger(whole)+" вергул "+digits(fraction);
        return readInteger(whole)+" бутуну аз "+DECIMAL_DENOMINATORS[fraction.length()]+" "+number(Long.parseLong(fraction));
    }

    /** Shared clock wording for both the system service and legacy text preparation. */
    public static String clockTime(int hour,int minute,int second) {
        if(hour<0||hour>23||minute<0||minute>59||second< -1||second>59)throw new IllegalArgumentException("clock");
        if(minute==0&&second<=0)return "соат расо "+number(hour);
        return "соат "+clockHour(hour)+" "+number(minute)+" дақиқа"+(second<0?"":" ва "+number(second)+" сония");
    }

    private static String digits(String s) {
        StringBuilder b=new StringBuilder();
        for(char c:s.toCharArray()) if(c>='0'&&c<='9') b.append(ONES[c-'0']).append(' ');
        return b.toString().trim();
    }

    public static String normalize(String raw) {
        if(raw == null) return "";
        String s=Normalizer.normalize(raw,Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
        Matcher clock=CLOCK.matcher(s); StringBuffer b=new StringBuffer();
        while(clock.find()) {
            int h=Integer.parseInt(clock.group(1)),m=Integer.parseInt(clock.group(2)),seconds=clock.group(3)==null?-1:Integer.parseInt(clock.group(3));
            clock.appendReplacement(b,Matcher.quoteReplacement(clockTime(h,m,seconds)));
        }
        clock.appendTail(b); s=b.toString(); b=new StringBuffer();
        Matcher numbers=NUMBERS.matcher(s);
        while(numbers.find()) {
            String token=numbers.group(), replacement;
            int decimal=Math.max(token.indexOf('.'),token.indexOf(','));
            if(decimal>=0) replacement=decimal(token.substring(0,decimal),token.substring(decimal+1));
            else replacement=readInteger(token);
            numbers.appendReplacement(b,Matcher.quoteReplacement(" "+replacement+" "));
        }
        numbers.appendTail(b);
        return b.toString().replace("%"," фоиз ").replace("+"," ҷамъ ").replace("="," баробар ")
            .replace("@"," эт ").replace("&"," ва ").replace("№"," рақами ")
            .replaceAll("[\\t\\r ]+"," ").trim();
    }

    private static String readInteger(String s) {
        if(s.length()>12 || (s.length()>1 && s.charAt(0)=='0')) return digits(s);
        return number(Long.parseLong(s));
    }

    /** Symbol durations use milliseconds; stress is final-vowel approximation. */
    public static final class Phone {
        public final char symbol; public final int ms; public boolean stressed;
        Phone(char symbol,int ms) {this.symbol=symbol; this.ms=ms;}
        public boolean vowel() {return VOWELS.indexOf(symbol)>=0;}
    }
    private static void add(List<Phone> out,char c) {
        int ms=VOWELS.indexOf(c)>=0 ? 102 : "szSZxfhvG".indexOf(c)>=0 ? 90 : "pbtdkgq".indexOf(c)>=0 ? 67 : 75;
        out.add(new Phone(c,ms));
    }
    private static void word(List<Phone> out,String word) {
        int start=out.size();
        for(char c:word.toCharArray()) {
            String phones;
            switch(c) {
                case 'а':phones="a";break; case 'о':phones="o";break;
                case 'е':case 'э':phones="e";break; case 'и':case 'ӣ':case 'ы':phones="i";break;
                case 'у':phones="u";break; case 'ӯ':phones="O";break;
                case 'ё':phones="jo";break; case 'ю':phones="ju";break; case 'я':phones="ja";break;
                case 'й':phones="j";break; case 'б':phones="b";break;case 'п':phones="p";break;
                case 'д':phones="d";break;case 'т':phones="t";break;case 'к':phones="k";break;
                case 'г':phones="g";break;case 'қ':phones="q";break;case 'ғ':phones="G";break;
                case 'с':phones="s";break;case 'з':phones="z";break;case 'ш':phones="S";break;
                case 'ж':phones="Z";break;case 'ч':phones="tS";break;case 'ҷ':phones="dZ";break;
                case 'щ':phones="StS";break;case 'ц':phones="ts";break;case 'ф':phones="f";break;
                case 'в':phones="v";break;case 'х':phones="x";break;case 'ҳ':phones="h";break;
                case 'м':phones="m";break;case 'н':phones="n";break;case 'л':phones="l";break;
                case 'р':phones="r";break;case 'ъ':phones="'";break;case 'ь':phones="";break;
                default: phones=latin(c);break;
            }
            for(char p:phones.toCharArray())add(out,p);
        }
        // Function words usually carry no independent lexical stress.
        if(!(" ба аз дар ва ки бо то ").contains(" "+word+" ")) {
            for(int i=out.size()-1;i>=start;i--) if(out.get(i).vowel()) {out.get(i).stressed=true;break;}
        }
    }
    private static String latin(char c) {
        if("aeioubpd tkg szfvhmnlrj".replace(" ","").indexOf(c)>=0)return String.valueOf(c);
        switch(c) {case 'c':return "k";case 'q':return "q";case 'w':return "v";case 'y':return "j";case 'x':return "ks"; default:return "";}
    }

    public static List<Phone> phones(String raw) {
        String s=normalize(raw); List<Phone> out=new ArrayList<>(); StringBuilder word=new StringBuilder();
        for(int i=0;i<=s.length();i++) {
            char c=i==s.length()?' ':s.charAt(i);
            if(Character.isLetter(c)) {word.append(c);continue;}
            if(word.length()>0) {word(out,word.toString());word.setLength(0);}
            int pause=".!?\n".indexOf(c)>=0 ? 220 : ",;:".indexOf(c)>=0 ? 110 : Character.isWhitespace(c) ? 48 : 0;
            if(pause>0) {
                if(!out.isEmpty() && out.get(out.size()-1).symbol=='_') {
                    Phone last=out.remove(out.size()-1);out.add(new Phone('_',Math.max(last.ms,pause)));
                } else out.add(new Phone('_',pause));
            }
        }
        return out;
    }
}
