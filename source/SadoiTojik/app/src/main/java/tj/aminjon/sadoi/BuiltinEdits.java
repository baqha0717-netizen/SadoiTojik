package tj.aminjon.sadoi;

import java.text.Normalizer;
import java.util.*;
import java.util.function.Supplier;

/** Immutable local overrides. Scope is confined to text preparation on the calling thread. */
public final class BuiltinEdits {
 public static final String KEY="builtin_dictionary_edits";
 public static final BuiltinEdits EMPTY=new BuiltinEdits(Collections.emptyMap());
 private static final ThreadLocal<BuiltinEdits> CURRENT=new ThreadLocal<>();
 private static final Set<String> CATEGORIES=new HashSet<>(Arrays.asList("symbols","letters","emoji","units","abbreviations","months","days"));
 private final Map<String,String> values;
 private BuiltinEdits(Map<String,String> data){values=Collections.unmodifiableMap(new LinkedHashMap<>(data));}
 public static String id(String category,String original){return category+"|"+original;}
 public String get(String id,String original){String v=values.get(id);return v==null?original:v;}
 public boolean contains(String id){return values.containsKey(id);}
 public int size(){return values.size();}
 public BuiltinEdits change(String id,String text){
  validId(id);String value=clean(text);if(value.isEmpty()||value.length()>300)throw new IllegalArgumentException("replacement");
  Map<String,String> copy=new LinkedHashMap<>(values);String original=id.substring(id.indexOf('|')+1);
  if(value.equals(original))copy.remove(id);else copy.put(id,value);
  if(copy.size()>10000)throw new IllegalArgumentException("limit");return new BuiltinEdits(copy);
 }
 public BuiltinEdits reset(String id){Map<String,String> copy=new LinkedHashMap<>(values);copy.remove(id);return new BuiltinEdits(copy);}
 public static String clean(String value){return Normalizer.normalize(value==null?"":value,Normalizer.Form.NFC).replaceAll("[\\s\\u00a0\\u202f]+"," ").trim();}
 private static void validId(String id){int p=id.indexOf('|');if(p<1||!CATEGORIES.contains(id.substring(0,p))||p==id.length()-1||id.length()>512||id.indexOf('\n')>=0||id.indexOf('\t')>=0)throw new IllegalArgumentException("entry");}
 public String encode(){StringBuilder b=new StringBuilder("sadoi-builtins-v1\n");for(Map.Entry<String,String> e:values.entrySet())b.append(escape(e.getKey())).append('\t').append(escape(e.getValue())).append('\n');return b.toString();}
 public static BuiltinEdits decode(String raw){
  if(raw==null||raw.isEmpty())return EMPTY;if(raw.length()>4_000_000)throw new IllegalArgumentException("limit");
  String[] lines=raw.split("\n",-1);if(!lines[0].equals("sadoi-builtins-v1"))throw new IllegalArgumentException("format");
  Map<String,String> out=new LinkedHashMap<>();
  for(int i=1;i<lines.length;i++){if(lines[i].isEmpty())continue;String[] pair=lines[i].split("\t",-1);if(pair.length!=2)throw new IllegalArgumentException("line");String id=unescape(pair[0]),v=unescape(pair[1]);validId(id);if(v.isEmpty()||v.length()>300||!v.equals(clean(v)))throw new IllegalArgumentException("replacement");if(out.put(id,v)!=null)throw new IllegalArgumentException("duplicate");if(out.size()>10000)throw new IllegalArgumentException("limit");}
  return new BuiltinEdits(out);
 }
 private static String escape(String s){return s.replace("\\","\\\\");}
 private static String unescape(String s){StringBuilder b=new StringBuilder();for(int i=0;i<s.length();i++){char c=s.charAt(i);if(c=='\\'){if(++i>=s.length()||s.charAt(i)!='\\')throw new IllegalArgumentException("escape");c='\\';}b.append(c);}return b.toString();}
 public static String value(String category,String original){BuiltinEdits e=CURRENT.get();return e==null?original:e.get(id(category,original),original);}
 public static <T>T use(BuiltinEdits edits,Supplier<T> action){BuiltinEdits previous=CURRENT.get();CURRENT.set(edits);try{return action.get();}finally{if(previous==null)CURRENT.remove();else CURRENT.set(previous);}}
}
