package android.content;
public interface SharedPreferences {
 String getString(String k,String d);boolean getBoolean(String k,boolean d);int getInt(String k,int d);Editor edit();
 void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener x);void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener x);
 interface OnSharedPreferenceChangeListener {void onSharedPreferenceChanged(SharedPreferences p,String k);}
 interface Editor {Editor putString(String k,String v);Editor putBoolean(String k,boolean v);Editor putInt(String k,int v);void apply();boolean commit();}
}
