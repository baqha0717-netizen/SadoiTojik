package tj.aminjon.sadoi;
import java.util.*;import org.json.*;
public final class CatalogCodec {
 public static JSONObject json(PronunciationCatalog c)throws JSONException {new PronunciationCatalog(c.groups);JSONArray a=new JSONArray();for(PronunciationCatalog.Group g:c.groups)a.put(new JSONObject().put("id",g.id).put("name",g.name).put("voice",g.voice).put("enabled",g.enabled).put("dictionary",DictionaryCodec.json(g.entries)));return new JSONObject().put("format","sadoi-dictionaries").put("version",2).put("groups",a);}
 public static boolean isCatalog(String text)throws JSONException {String t=text.startsWith("\ufeff")?text.substring(1):text;return t.trim().startsWith("{")&&"sadoi-dictionaries".equals(new JSONObject(t).optString("format",""));}
 public static PronunciationCatalog decode(String text)throws JSONException {
  String t=text.startsWith("\ufeff")?text.substring(1):text;if(!isCatalog(t))return PronunciationCatalog.legacy(DictionaryCodec.decode(t));JSONObject root=new JSONObject(t);
  if(!(root.get("version") instanceof Number)||root.getDouble("version")!=2)throw new IllegalArgumentException("version");JSONArray a=root.getJSONArray("groups");if(a.length()>PronunciationCatalog.MAX_GROUPS)throw new IllegalArgumentException("group_limit");List<PronunciationCatalog.Group> groups=new ArrayList<>();int n=0;
  for(int i=0;i<a.length();i++){JSONObject g=a.getJSONObject(i);for(String k:new String[]{"id","name","voice"})if(!(g.get(k) instanceof String))throw new IllegalArgumentException("type");if(!(g.get("enabled") instanceof Boolean))throw new IllegalArgumentException("type");List<PronunciationRules.Rule> rules=DictionaryCodec.parseJson(g.getJSONObject("dictionary"));n+=rules.size();if(n>PronunciationRules.MAX_RULES)throw new IllegalArgumentException("limit");groups.add(new PronunciationCatalog.Group(g.getString("id"),g.getString("name"),g.getString("voice"),g.getBoolean("enabled"),rules));}return new PronunciationCatalog(groups);
 }
 private CatalogCodec(){}
}
