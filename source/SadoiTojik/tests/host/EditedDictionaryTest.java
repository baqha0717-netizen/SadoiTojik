package tj.aminjon.sadoi;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Compare the actual running Java tables with every edited export row. */
public final class EditedDictionaryTest {
    private static int checks;
    private static Object field(Class<?> type,String name,Object instance)throws Exception {
        Field f=type.getDeclaredField(name);f.setAccessible(true);return f.get(instance);
    }
    private static String unescape(String s){
        StringBuilder out=new StringBuilder();
        for(int i=0;i<s.length();i++){
            char c=s.charAt(i);
            if(c=='\\'&&i+1<s.length()){
                c=s.charAt(++i);
                if(c=='n')c='\n';else if(c=='r')c='\r';else if(c=='t')c='\t';
            }
            out.append(c);
        }
        return out.toString();
    }
    private static Map<String,String> rows(Path dir,String name)throws Exception {
        Map<String,String> rows=new LinkedHashMap<>();
        for(String line:Files.readAllLines(dir.resolve(name),StandardCharsets.UTF_8)){
            if(line.isEmpty()||line.startsWith("# "))continue;
            String[] parts=line.split("\t",-1);
            if(parts.length!=2)throw new AssertionError(name+": invalid columns");
            if(rows.put(unescape(parts[0]),unescape(parts[1]))!=null)throw new AssertionError(name+": duplicate key");
        }
        return rows;
    }
    private static void same(String label,Object expected,Object actual){
        checks++;if(!Objects.equals(expected,actual))throw new AssertionError(label+": expected="+expected+" actual="+actual);
    }
    @SuppressWarnings("unchecked")
    private static Map<Object,String> map(Class<?> type,String name)throws Exception {
        return (Map<Object,String>)field(type,name,null);
    }
    @SuppressWarnings("unchecked")
    private static void walk(Object node,String key,Map<String,String> out)throws Exception{
        String name=(String)field(node.getClass(),"name",node);if(name!=null)out.put(key,name);
        Map<Integer,Object> children=(Map<Integer,Object>)field(node.getClass(),"children",node);
        for(Map.Entry<Integer,Object> e:children.entrySet())walk(e.getValue(),key+new String(Character.toChars(e.getKey())),out);
    }
    private static void exactMap(Path dir,String file,Map<?,String> actual)throws Exception{
        Map<String,String> expected=rows(dir,file);same(file+" size",expected.size(),actual.size());
        for(Map.Entry<String,String> e:expected.entrySet())same(file+" "+e.getKey(),e.getValue(),actual.get(e.getKey()));
    }
    @SuppressWarnings("unchecked")
    public static void main(String[] args)throws Exception{
        Path dir=Paths.get(args[0]);
        Map<Object,String> base=map(TajikSymbols.class,"NAMES");
        Map<String,String> expected=rows(dir,"01_Symbols_Base.txt");same("base count",expected.size(),base.size());
        for(Map.Entry<String,String> e:expected.entrySet())same("base "+e.getKey(),e.getValue(),base.get(e.getKey().codePointAt(0)));
        for(String file:Arrays.asList("02_Symbols_Effective.txt","04_Letters.txt","15_Spaces_And_Line_Breaks.txt"))
            for(Map.Entry<String,String> e:rows(dir,file).entrySet())same(file+" "+e.getKey(),e.getValue(),TajikSymbols.character(e.getKey().codePointAt(0)));
        exactMap(dir,"03_Symbol_Label_Aliases.txt",map(TajikSymbols.class,"LABELS"));
        exactMap(dir,"05_Emoji_Label_Aliases.txt",map(TajikEmotions.class,"EXACT"));
        exactMap(dir,"06_Smileys.txt",map(TajikEmotions.class,"SMILES"));
        for(String[] pair:new String[][]{{"07_Emoji_Effective_Sequences.txt","EMOJI"},{"08_Emoji_Inline_Aliases.txt","LABELS"}}){
            Map<String,String> active=new HashMap<>();Object node=field(TajikEmotions.class,pair[1],null);walk(node,"",active);exactMap(dir,pair[0],active);
        }
        exactMap(dir,"09_Units.txt",map(TajikReading.class,"UNITS"));
        for(String[] pair:new String[][]{{"10_Months.txt","MONTHS"},{"11_Days_Of_Month.txt","DAYS"}}){
            String[] active=(String[])field(TajikReading.class,pair[1],null);
            for(Map.Entry<String,String> e:rows(dir,pair[0]).entrySet())same(pair[0]+e.getKey(),e.getValue(),active[Integer.parseInt(e.getKey())-(pair[1].equals("MONTHS")?1:0)]);
        }
        for(Map.Entry<String,String> e:rows(dir,"12_Number_Words.txt").entrySet())same("number "+e.getKey(),e.getValue(),TajikText.number(Long.parseLong(e.getKey())));
        for(Map.Entry<String,String> e:rows(dir,"13_All_Clock_Times.txt").entrySet())same("clock "+e.getKey(),e.getValue(),TajikReading.expand(e.getKey()));
        for(Map.Entry<String,String> e:rows(dir,"16_Emoji_Original_Names.txt").entrySet()){
            TajikEmotions.Match match=TajikEmotions.match(e.getKey(),0);
            same("emoji "+e.getKey(),e.getValue(),match==null?null:match.name);
            same("emoji complete "+e.getKey(),e.getKey().length(),match==null?0:match.end);
        }
        for(Map.Entry<String,String> e:rows(dir,"18_Abbreviations.txt").entrySet())same("abbreviation "+e.getKey(),e.getValue(),TajikReading.expand(e.getKey()));
        same("clock legacy prefix","Соат шонздаҳу панҷоҳу шаш дақиқа",TajikReading.expand("Соати 16:56"));
        same("ordinary word preserved","соати корӣ",TajikReading.expand("соати корӣ"));
        System.out.println("PASS "+checks+" checks against edited dictionary tables, including 1440 clock times");
    }
}
