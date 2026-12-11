package tj.aminjon.sadoi;

import java.util.regex.*;

/** Safe SSML wrapper: keep native sentence intonation, add paragraph breathing. */
public final class SpeechStyle {
    private static final Pattern PARAGRAPH=Pattern.compile("\\n[ \\t]*\\n(?:[ \\t]*\\n)*");
    public static String escape(String text){
        StringBuilder out=new StringBuilder();
        for(int i=0;i<text.length();){int cp=text.codePointAt(i);i+=Character.charCount(cp);
            if(cp=='&')out.append("&amp;");else if(cp=='<')out.append("&lt;");else if(cp=='>')out.append("&gt;");
            else if(cp==9||cp==10||cp==13||cp>=32&&cp<=0xD7FF||cp>=0xE000&&cp<=0xFFFD||cp>=0x10000&&cp<=0x10FFFF)out.appendCodePoint(cp);
        }
        return out.toString();
    }
    public static String ssml(String text,int pauseMs){
        String normalized=text.replace("\r\n","\n").replace('\r','\n');Matcher matcher=PARAGRAPH.matcher(normalized);
        StringBuilder out=new StringBuilder("<speak>");int last=0,pause=Math.max(0,Math.min(800,pauseMs));
        while(matcher.find()){out.append(escape(normalized.substring(last,matcher.start())));out.append(pause>0?"<break time=\""+pause+"ms\"/>":" ");last=matcher.end();}
        return out.append(escape(normalized.substring(last))).append("</speak>").toString();
    }
    private static final Pattern PROTECTED=Pattern.compile("(?iu)(?:https?://|www\\.)\\S+|[\\p{L}\\p{N}._%+-]+@[\\p{L}\\p{N}.-]+\\.[\\p{L}]{2,}|(?<![\\p{L}\\p{N}_])(?:[\\p{L}]\\.){2,}|(?<![\\p{L}\\p{N}_])(?:докт|проф|стр|рис|ул|т\\s*\\.\\s*е|т\\s*\\.\\s*д|ва\\s*ғ)\\.");
    public static String ssml(String text,int paragraphMs,int commaMs,int sentenceMs,int colonMs,int scale){
        if(commaMs==0&&sentenceMs==0&&colonMs==0)return ssml(text,scaled(paragraphMs,scale));
        String normalized=text.replace("\r\n","\n").replace('\r','\n');boolean[] protectedChar=new boolean[normalized.length()];
        Matcher protectedMatcher=PROTECTED.matcher(normalized);while(protectedMatcher.find())for(int i=protectedMatcher.start();i<protectedMatcher.end();i++)protectedChar[i]=true;
        Matcher paragraphs=PARAGRAPH.matcher(normalized);int nextParagraph=paragraphs.find()?paragraphs.start():-1;int whitespaceStart=paragraphWhitespace(normalized,nextParagraph);
        StringBuilder out=new StringBuilder("<speak>");
        for(int i=0;i<normalized.length();){
            if(i==nextParagraph){appendPause(out,scaled(paragraphMs,scale));i=paragraphs.end();nextParagraph=paragraphs.find()?paragraphs.start():-1;whitespaceStart=paragraphWhitespace(normalized,nextParagraph);continue;}
            int cp=normalized.codePointAt(i),end=i+Character.charCount(cp);out.append(escape(normalized.substring(i,end)));
            boolean number=i>0&&end<normalized.length()&&Character.isDigit(normalized.charAt(i-1))&&Character.isDigit(normalized.charAt(end));
            boolean boundary=end==normalized.length()||Character.isWhitespace(normalized.charAt(end))||"\"»”)]}".indexOf(normalized.charAt(end))>=0;
            boolean paragraphFollows=nextParagraph>=end&&end>=whitespaceStart;
            if(!protectedChar[i]&&!number&&boundary&&!paragraphFollows){
                int pause=cp==','?commaMs:cp==':'||cp==';'?colonMs:cp=='.'||cp=='!'||cp=='?'||cp=='…'?sentenceMs:0;
                if(pause>0)appendPause(out,scaled(pause,scale));
            }
            i=end;
        }return out.append("</speak>").toString();
    }
    private static int paragraphWhitespace(String text,int position){if(position<0)return -1;while(position>0&&Character.isWhitespace(text.charAt(position-1)))position--;return position;}
    private static int scaled(int pause,int scale){return (int)Math.min(800,Math.max(0,pause)*(long)Math.max(50,Math.min(200,scale))/100);}
    private static void appendPause(StringBuilder out,int pause){if(pause>0)out.append("<break time=\"").append(pause).append("ms\"/>");else out.append(' ');}
    private SpeechStyle(){}
}
