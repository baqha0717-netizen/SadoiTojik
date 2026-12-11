package tj.aminjon.sadoi;
import android.content.Context;import java.util.*;import org.json.*;
public final class PronunciationStore {
 public static final String KEY="pronunciation_dictionary";private static String cached;private static boolean invalid;
 private static PronunciationCatalog catalog=PronunciationCatalog.legacy(Collections.emptyList());private static final Map<String,PronunciationRules> compiled=new LinkedHashMap<>(4,.75f,true);
 private static synchronized void load(Context c){String raw=c.getSharedPreferences("sadoi",0).getString(KEY,"");if(raw.equals(cached))return;invalid=false;try{catalog=raw.isEmpty()?PronunciationCatalog.legacy(Collections.emptyList()):CatalogCodec.decode(raw);}catch(JSONException|IllegalArgumentException e){invalid=true;catalog=PronunciationCatalog.legacy(Collections.emptyList());DiagnosticLog.event(c,"DICTIONARY_READ_FAILED","invalid_catalog=true");}compiled.clear();cached=raw;}
 public static synchronized PronunciationCatalog catalog(Context c){load(c);if(invalid)throw new IllegalStateException("dictionary_read_failed");return catalog;}
 public static synchronized List<PronunciationRules.Rule> entries(Context c){return entries(c,PronunciationCatalog.DEFAULT_ID);}
 public static synchronized List<PronunciationRules.Rule> entries(Context c,String id){PronunciationCatalog.Group g=catalog(c).find(id);return g==null?new ArrayList<>():new ArrayList<>(g.entries);}
 public static synchronized PronunciationRules rules(Context c){return rules(c,LanguagePolicy.selectedVoice(c.getSharedPreferences("sadoi",0).getString("voice",LanguagePolicy.FIRDAVS)));}
 public static synchronized PronunciationRules rules(Context c,String voice){if(!c.getSharedPreferences("sadoi",0).getBoolean("dictionary_enabled",true))return PronunciationRules.EMPTY;load(c);if(invalid)return PronunciationRules.EMPTY;String v=LanguagePolicy.selectedVoice(voice);PronunciationRules r=compiled.get(v);if(r==null){r=catalog.rules(v);compiled.put(v,r);if(compiled.size()>2)compiled.remove(compiled.keySet().iterator().next());}return r;}
 public static synchronized void saveCatalog(Context c,PronunciationCatalog value){try{String raw=CatalogCodec.json(value).toString();c.getSharedPreferences("sadoi",0).edit().putString(KEY,raw).apply();cached=null;load(c);DiagnosticLog.event(c,"DICTIONARY_SAVE","groups="+value.groups.size()+" rules="+value.size());}catch(JSONException e){throw new IllegalStateException("dictionary_encode_failed",e);}}
 public static synchronized void save(Context c,List<PronunciationRules.Rule> e){save(c,PronunciationCatalog.DEFAULT_ID,e);}
 public static synchronized void save(Context c,String id,List<PronunciationRules.Rule> e){PronunciationCatalog old=catalog(c);PronunciationCatalog.Group g=old.find(id);if(g==null){if(!PronunciationCatalog.DEFAULT_ID.equals(id))throw new IllegalArgumentException("group_missing");g=new PronunciationCatalog.Group(id,"Мой словарь",PronunciationCatalog.ALL,true,Collections.emptyList());}saveCatalog(c,old.put(g.withEntries(e)));}
 private PronunciationStore(){}
}
