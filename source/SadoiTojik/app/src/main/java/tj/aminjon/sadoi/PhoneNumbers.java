package tj.aminjon.sadoi;

import java.util.regex.*;

/** Conservative phone-number preparation, before punctuation and general numbers. */
public final class PhoneNumbers {
    public static final int DIGITS=0,GROUPED=1,PAIRS=2;
    private static final Pattern CANDIDATE=Pattern.compile("(?<![\\p{L}\\p{N}_./:+−-])\\+?(?:\\([0-9]{1,4}\\)|[0-9])[0-9() \\u00a0\\u202f\\-\\u2011]*[0-9](?![\\p{L}\\p{N}_]|[./:−-][0-9]|[() \\u00a0\\u202f\\-\\u2011]*[0-9])");
    private static final Pattern CONTEXT=Pattern.compile("(?iu).*(?:телефон|тел\\.?|номер|рақам|phone|mobile|мобилӣ|мобильный)\\s*[:№]?\\s*$");
    public static int mode(int value){return value>=DIGITS&&value<=PAIRS?value:GROUPED;}
    private static boolean phone(String token,String before){
        String digits=token.replaceAll("[^0-9]","");
        if(digits.length()<7||digits.length()>15)return false;
        // Dates, even malformed dates, remain the responsibility of TajikReading.
        if(token.matches("[0-9]{1,4}[-\\u2011][0-9]{1,2}[-\\u2011][0-9]{1,4}"))return false;
        int depth=0;for(char c:token.toCharArray()){if(c=='(')depth++;if(c==')'&&--depth<0)return false;}if(depth!=0)return false;
        boolean explicit=token.startsWith("+")||token.indexOf('(')>=0||CONTEXT.matcher(before).matches();
        if(explicit)return true;
        // Preserve grouped quantities such as 1 234 567 and 123 456 789.
        if(token.matches("[0-9]{1,3}(?:[ \\u00a0\\u202f][0-9]{3})+"))return false;
        return true;
    }
    private static String group(String digits){
        if(digits.length()>3||(digits.length()>1&&digits.charAt(0)=='0'))return TajikReading.digits(digits);
        return TajikText.number(Integer.parseInt(digits));
    }
    private static void append(StringBuilder out,String digits){if(!digits.isEmpty())out.append(group(digits)).append(' ');}
    private static String read(String token,int mode){
        String digits=token.replaceAll("[^0-9]","");StringBuilder out=new StringBuilder(token.startsWith("+")?"ҷамъ ":"");
        if(mode==DIGITS)return out.append(TajikReading.digits(digits)).toString();
        // Anchor the final two pairs at the end, including when an earlier group
        // crosses that boundary or the total number of digits is odd.
        int prefix=digits.length()-4;
        if(mode==GROUPED){
            int remaining=prefix;
            for(String part:token.replaceFirst("^\\+","").split("[^0-9]+")){
                int take=Math.min(part.length(),remaining);if(take>0)append(out,part.substring(0,take));remaining-=take;if(remaining==0)break;
            }
        }else for(int i=0;i<prefix;i+=2)append(out,digits.substring(i,Math.min(i+2,prefix)));
        append(out,digits.substring(prefix,prefix+2));append(out,digits.substring(prefix+2));
        return out.toString().trim();
    }
    private static boolean shortGroups(String token){
        // Two-digit identifiers are not dates, signed arithmetic or thousands.
        if(token.matches("[0-9]{1,4}[-\\u2011][0-9]{1,2}[-\\u2011][0-9]{1,4}"))return false;
        return token.matches("[0-9]{2}(?:(?:[ \\u00a0\\u202f]+|[-\\u2011])[0-9]{2}){1,2}");
    }
    private static String readShortGroups(String token){StringBuilder out=new StringBuilder();for(String part:token.split("[^0-9]+"))append(out,part);return out.toString().trim();}
    public static String prepare(String raw,int value){
        if(raw==null||raw.isEmpty())return raw==null?"":raw;
        StringBuilder ascii=new StringBuilder();
        for(int i=0;i<raw.length();){int cp=raw.codePointAt(i);i+=Character.charCount(cp);int n=Character.digit(cp,10);if(Character.isDigit(cp)&&n>=0)ascii.append((char)('0'+n));else ascii.appendCodePoint(cp);}
        String text=ascii.toString();Matcher matcher=CANDIDATE.matcher(text);StringBuffer out=new StringBuffer();
        while(matcher.find()){
            String token=matcher.group(),before=text.substring(Math.max(0,matcher.start()-40),matcher.start());
            if(phone(token,before))matcher.appendReplacement(out,Matcher.quoteReplacement(read(token,mode(value))));
            else if(shortGroups(token))matcher.appendReplacement(out,Matcher.quoteReplacement(readShortGroups(token)));
        }
        matcher.appendTail(out);return out.toString();
    }
    private PhoneNumbers(){}
}
