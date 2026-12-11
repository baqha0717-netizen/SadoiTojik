package android.content;
import java.util.Map;
public interface SharedPreferences {
    Map<String,?> getAll();String getString(String key,String fallback);boolean getBoolean(String key,boolean fallback);
    Editor edit();interface Editor {Editor remove(String key);Editor putString(String key,String value);Editor putBoolean(String key,boolean value);Editor putInt(String key,int value);void apply();boolean commit();}
}
