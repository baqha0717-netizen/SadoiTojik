package tj.aminjon.sadoi;

import java.util.*;

/** Browser entries derive directly from the tables used by synthesis, without a second translation list. */
public final class BuiltinDictionary {
 public static final String[] CATEGORIES={"symbols","letters","emoji","units","abbreviations","months","days"};
 public static final class Entry {
  public final String id,category,original;private final List<String> sources=new ArrayList<>();
  Entry(String c,String o){category=c;original=o;id=BuiltinEdits.id(c,o);}
  public String example(){return sources.get(0);}
  public String source(){return String.join(" / ",sources.subList(0,Math.min(4,sources.size())));}
  public int variants(){return sources.size();}
  public boolean matches(String query,String current){String q=BuiltinEdits.clean(query).toLowerCase(Locale.ROOT);if(q.isEmpty()||original.toLowerCase(Locale.ROOT).contains(q)||current.toLowerCase(Locale.ROOT).contains(q))return true;for(String s:sources)if(s.toLowerCase(Locale.ROOT).contains(q))return true;return false;}
 }
 private static volatile List<Entry> all;
 public static List<Entry> entries(){List<Entry> result=all;if(result!=null)return result;synchronized(BuiltinDictionary.class){if(all==null){Map<String,Entry> grouped=new LinkedHashMap<>();
  add(grouped,"symbols",TajikSymbols.dictionarySymbols());add(grouped,"letters",TajikSymbols.dictionaryLetters());add(grouped,"emoji",TajikEmotions.dictionaryEntries());
  for(String category:new String[]{"units","abbreviations","months","days"})add(grouped,category,TajikReading.dictionaryEntries(category));
  all=Collections.unmodifiableList(new ArrayList<>(grouped.values()));}return all;}}
 private static void add(Map<String,Entry> out,String category,Map<String,String> rows){for(Map.Entry<String,String> row:rows.entrySet()){String id=BuiltinEdits.id(category,row.getValue());Entry e=out.get(id);if(e==null){e=new Entry(category,row.getValue());out.put(id,e);}if(!e.sources.contains(row.getKey()))e.sources.add(row.getKey());}}
 private BuiltinDictionary(){}
}
