package tj.aminjon.sadoi;

import java.util.*;

/** Offline CLDR Tajik names. Match complete emoji sequences, not UTF-16 halves. */
public final class TajikEmotions {
    private static final class Node {
        final Map<Integer,Node> children=new HashMap<>();
        String name;
    }
    public static final class Match {
        public final int end; public final String name;
        Match(int end,String name){this.end=end;this.name=name;}
    }
    private static final Node EMOJI=new Node(),LABELS=new Node();
    private static final Map<String,String> EXACT=new HashMap<>();
    private static final Map<String,String> SMILES=new LinkedHashMap<>();
    private static final Map<String,String> GLYPHS=new LinkedHashMap<>();
    private static int count;
    static {
        TajikEmojiData.load();
        smile(":-)","табассум");smile(":)","табассум");
        smile(":-(","ғамгинӣ");smile(":(","ғамгинӣ");
        smile(";-)","чашмакзанӣ");smile(";)","чашмакзанӣ");
        smile(":-D","ханда");smile(":D","ханда");
        smile(":-P","забонбарорӣ");smile(":P","забонбарорӣ");
        smile(":-p","забонбарорӣ");smile(":p","забонбарорӣ");
        smile(":-O","ҳайрат");smile(":O","ҳайрат");
        smile(":-o","ҳайрат");smile(":o","ҳайрат");
        smile(":'(","гиря");smile(">:(","хашмгинӣ");
        smile(":-*","бӯса");smile(":*","бӯса");smile("<3","дил");
        alias("табассум","улыбка","смайлик","улыбающееся лицо");
        alias("ғамгинӣ","грусть","грустный смайлик");
        alias("гиря","плач","плачущее лицо");
        alias("ханда бо ашк","смех до слёз","смех до слез");
        alias("хашмгинӣ","злой смайлик","сердитое лицо");
        alias("чашмакзанӣ","подмигивающий смайлик");
        alias("рӯи хандон бо чашмони хандон","улыбающееся лицо с улыбающимися глазами","улыбающееся лицо с улыбающимися глазками");
        alias("рӯи хандон бо чашмони дилмонанд","улыбающееся лицо с глазами сердечками","улыбающееся лицо с глазами-сердечками","лицо с сердечками вместо глаз");
        alias("рӯи гирён","плачущее лицо","лицо со слезой");
        alias("рӯи бадқавоқ","сердитое лицо","злое лицо","лицо в ярости");
        alias("рӯи аз тарс додзананда","лицо кричащее от страха","лицо, кричащее от страха");
    }
    private static void smile(String glyph,String name){SMILES.put(glyph,name);}
    private static void put(Node root,String text,String name){
        Node node=root;
        for(int i=0;i<text.length();){int cp=text.codePointAt(i);i+=Character.charCount(cp);if(cp==0xFE0F||cp==0xFE0E)continue;node=node.children.computeIfAbsent(cp,k->new Node());}
        node.name=name;
    }
    private static String key(String text){return text.toLowerCase(Locale.ROOT).replace('ё','е').trim().replaceAll("\\s+"," ");}
    static void add(String glyph,String name,String... labels){
        put(EMOJI,glyph,name);GLYPHS.put(glyph,name);count++;
        for(String label:labels)alias(name,label);
    }
    private static void alias(String name,String... labels){
        for(String label:labels){
            String k=key(label);EXACT.put(k,name);
            // A reader can send an emoji name inline. Avoid replacing ordinary
            // ambiguous words such as "семья", "любовь" or "солнце" in prose.
            if(k.contains(" ")&&(k.contains("лицо")||k.contains("face")||k.contains("смайл")||k.contains("эмодзи")||k.contains("emoji")))put(LABELS,k,name);
            put(LABELS,"эмодзи "+k,name);put(LABELS,"эмоджи "+k,name);put(LABELS,"смайлик "+k,name);put(LABELS,"emoji "+k,name);
        }
    }
    private static Match find(Node root,String text,int start){
        Node node=root;Match best=null;int i=start;
        while(i<text.length()){
            int cp=text.codePointAt(i);i+=Character.charCount(cp);
            if(cp==0xFE0F||cp==0xFE0E){if(best!=null)best=new Match(i,best.name);continue;}
            node=node.children.get(cp);if(node==null)break;
            if(node.name!=null)best=new Match(i,node.name);
        }
        return best;
    }
    private static boolean word(int cp){return Character.isLetterOrDigit(cp)||cp=='_';}
    public static Map<String,String> dictionaryEntries(){Map<String,String> out=new LinkedHashMap<>(GLYPHS);out.putAll(SMILES);out.putAll(new TreeMap<>(EXACT));return out;}
    private static String spoken(String name){return name==null?null:BuiltinEdits.value("emoji",name);}
    public static Match match(String text,int start){
        Match emoji=find(EMOJI,text,start);if(emoji!=null)return new Match(emoji.end,spoken(emoji.name));
        for(Map.Entry<String,String> row:SMILES.entrySet()){
            if(!text.startsWith(row.getKey(),start))continue;
            int end=start+row.getKey().length();
            // Keep URL fragments and letter/digit sequences intact.
            if(start>0&&":/\\0123456789".indexOf(text.charAt(start-1))>=0)continue;
            if(end<text.length()&&word(text.codePointAt(end)))continue;
            return new Match(end,spoken(row.getValue()));
        }
        return null;
    }
    public static String labels(String text){
        String exact=EXACT.get(key(text));if(exact!=null)return spoken(exact);
        String lower=text.toLowerCase(Locale.ROOT).replace('ё','е');
        // Locale.ROOT lowercasing can change length in some alphabets. Preserve
        // source offsets rather than editing an unrelated character in that case.
        if(lower.length()!=text.length())return text;
        StringBuilder out=new StringBuilder();
        for(int i=0;i<text.length();){
            Match label=i==0||!word(text.codePointBefore(i))?find(LABELS,lower,i):null;
            if(label!=null&&(label.end==text.length()||!word(text.codePointAt(label.end)))){out.append(spoken(label.name));i=label.end;}
            else {int cp=text.codePointAt(i);out.appendCodePoint(cp);i+=Character.charCount(cp);}
        }
        return out.toString();
    }
    public static String exactLabel(String text){return spoken(EXACT.get(key(text)));}
    private static int emojiEnd(String text,int start){
        Match match=match(text,start);if(match!=null)return match.end;
        int cp=text.codePointAt(start),end=start+Character.charCount(cp);
        if(cp>=0x1F000&&cp<=0x1FAFF)return end;
        if(cp=='#'||cp=='*'||cp>='0'&&cp<='9'){
            if(end<text.length()&&text.codePointAt(end)==0xFE0F)end++;
            if(end<text.length()&&text.codePointAt(end)==0x20E3)return end+1;
        }
        return start;
    }
    /** Remove whole sequences and textual emoticons; do not leave modifier fragments. */
    public static String strip(String text){
        // LABELS contains explicit emoji descriptions; ordinary CLDR aliases
        // such as country names, «семья» or «любовь» remain ordinary text.
        String lower=text.toLowerCase(Locale.ROOT).replace('ё','е');
        boolean sameOffsets=lower.length()==text.length();StringBuilder out=new StringBuilder();
        for(int i=0;i<text.length();){
            Match label=sameOffsets&&(i==0||!word(text.codePointBefore(i)))?find(LABELS,lower,i):null;
            if(label!=null&&label.end<text.length()&&word(text.codePointAt(label.end)))label=null;
            int end=emojiEnd(text,i);
            if(label!=null)end=Math.max(end,label.end);
            if(end>i){
                // Unknown future combinations can share a known base glyph.
                while(end<text.length()){
                    int cp=text.codePointAt(end);
                    if(cp==0xFE0F||cp==0xFE0E||cp==0x20E3||(cp>=0x1F3FB&&cp<=0x1F3FF)||(cp>=0xE0020&&cp<=0xE007F)){end+=Character.charCount(cp);continue;}
                    if(cp==0x200D&&end+1<text.length()){
                        int next=emojiEnd(text,end+1);if(next>end+1){end=next;continue;}
                    }
                    break;
                }
                out.append(' ');i=end;
            }else{int cp=text.codePointAt(i);out.appendCodePoint(cp);i+=Character.charCount(cp);}
        }
        return out.toString();
    }
    public static String expandGlyphs(String text){
        StringBuilder out=new StringBuilder();
        for(int i=0;i<text.length();){
            Match emotion=match(text,i);
            if(emotion!=null){out.append(' ').append(emotion.name).append(' ');i=emotion.end;}
            else {int cp=text.codePointAt(i);out.appendCodePoint(cp);i+=Character.charCount(cp);}
        }
        return out.toString().replaceAll("[ \\t]+"," ").trim();
    }
    public static int mappedCount(){return count;}
    private TajikEmotions(){}
}
