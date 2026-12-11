package tj.aminjon.sadoi;

import org.json.*;
import java.util.*;

/** Strict interchange format: reject the whole document rather than dropping rules. */
public final class DictionaryCodec {
    public static JSONObject json(List<PronunciationRules.Rule> rules)throws JSONException{
        new PronunciationRules(rules);
        JSONArray entries=new JSONArray();
        for(PronunciationRules.Rule r:rules)entries.put(new JSONObject().put("source",r.source).put("replacement",r.replacement).put("enabled",r.enabled));
        return new JSONObject().put("version",1).put("entries",entries);
    }
    public static List<PronunciationRules.Rule> parseJson(JSONObject root)throws JSONException{
        if(!(root.get("version") instanceof Number)||root.getDouble("version")!=1)throw new IllegalArgumentException("version");
        JSONArray entries=root.getJSONArray("entries");
        if(entries.length()>PronunciationRules.MAX_RULES)throw new IllegalArgumentException("limit");
        List<PronunciationRules.Rule> rules=new ArrayList<>();
        for(int i=0;i<entries.length();i++){
            JSONObject r=entries.getJSONObject(i);
            if(!(r.get("source") instanceof String)||!(r.get("replacement") instanceof String)||!(r.get("enabled") instanceof Boolean))throw new IllegalArgumentException("type");
            rules.add(new PronunciationRules.Rule(r.getString("source"),r.getString("replacement"),r.getBoolean("enabled")));
        }
        new PronunciationRules(rules);return rules;
    }
    public static List<PronunciationRules.Rule> decode(String raw)throws JSONException{
        String text=raw.startsWith("\ufeff")?raw.substring(1):raw;
        if(text.trim().startsWith("{"))return parseJson(new JSONObject(text));
        String[] lines=text.replace("\r\n","\n").split("\n",-1);
        if(lines.length==0||!lines[0].equals("#sadoi-dict-v1"))throw new IllegalArgumentException("format");
        List<PronunciationRules.Rule> rules=new ArrayList<>();
        for(int i=1;i<lines.length;i++){
            if(lines[i].isEmpty())continue;
            String[] fields=lines[i].split("\t",-1);
            if(fields.length!=3||!fields[2].equals("true")&&!fields[2].equals("false"))throw new IllegalArgumentException("line");
            rules.add(new PronunciationRules.Rule(unescape(fields[0]),unescape(fields[1]),Boolean.parseBoolean(fields[2])));
            if(rules.size()>PronunciationRules.MAX_RULES)throw new IllegalArgumentException("limit");
        }
        new PronunciationRules(rules);return rules;
    }
    public static String txt(List<PronunciationRules.Rule> rules){
        new PronunciationRules(rules);StringBuilder out=new StringBuilder("#sadoi-dict-v1\n");
        for(PronunciationRules.Rule r:rules)out.append(escape(r.source)).append('\t').append(escape(r.replacement)).append('\t').append(r.enabled).append('\n');
        return out.toString();
    }
    private static String escape(String value){return value.replace("\\","\\\\").replace("\t","\\t").replace("\n","\\n").replace("\r","\\r");}
    private static String unescape(String value){
        StringBuilder out=new StringBuilder();
        for(int i=0;i<value.length();i++){
            char c=value.charAt(i);if(c!='\\'){out.append(c);continue;}
            if(++i>=value.length())throw new IllegalArgumentException("escape");
            char e=value.charAt(i);if(e=='\\')out.append('\\');else if(e=='t')out.append('\t');else if(e=='n')out.append('\n');else if(e=='r')out.append('\r');else throw new IllegalArgumentException("escape");
        }return out.toString();
    }
    public static List<PronunciationRules.Rule> merge(List<PronunciationRules.Rule> old,List<PronunciationRules.Rule> incoming,boolean replace){
        Map<String,PronunciationRules.Rule> all=new LinkedHashMap<>();
        for(PronunciationRules.Rule r:old)all.put(PronunciationRules.key(r.source),r);
        for(PronunciationRules.Rule r:incoming){String key=PronunciationRules.key(r.source);if(replace||!all.containsKey(key))all.put(key,r);}
        List<PronunciationRules.Rule> result=new ArrayList<>(all.values());new PronunciationRules(result);return result;
    }
    public static int conflicts(List<PronunciationRules.Rule> old,List<PronunciationRules.Rule> incoming){
        Set<String> keys=new HashSet<>();for(PronunciationRules.Rule r:old)keys.add(PronunciationRules.key(r.source));
        int n=0;for(PronunciationRules.Rule r:incoming)if(keys.contains(PronunciationRules.key(r.source)))n++;return n;
    }
    private DictionaryCodec(){}
}
