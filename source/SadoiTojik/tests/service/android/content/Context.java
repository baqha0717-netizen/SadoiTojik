package android.content;
import java.util.*;
public class Context {
 public static final int MODE_PRIVATE=0;
 private final Map<String,Memory> prefs=new HashMap<>();
 public SharedPreferences getSharedPreferences(String name,int mode){return prefs.computeIfAbsent(name,k->new Memory());}
 private static class Memory implements SharedPreferences {
  private final Map<String,Object> values=new java.util.concurrent.ConcurrentHashMap<>();
  public String getString(String k,String d){Object v=values.get(k);return v instanceof String?(String)v:d;}
  public boolean getBoolean(String k,boolean d){Object v=values.get(k);return v instanceof Boolean?(Boolean)v:d;}
  public int getInt(String k,int d){Object v=values.get(k);return v instanceof Integer?(Integer)v:d;}
  public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener x){}public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener x){}
  public Editor edit(){return new Editor(){Map<String,Object> pending=new HashMap<>();public Editor putString(String k,String v){pending.put(k,v);return this;}public Editor putBoolean(String k,boolean v){pending.put(k,v);return this;}public Editor putInt(String k,int v){pending.put(k,v);return this;}public void apply(){values.putAll(pending);}public boolean commit(){apply();return true;}};}
 }
}
