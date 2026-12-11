package tj.aminjon.sadoi;
import android.content.Context;

public final class BuiltinDictionaryStore {
 private static String cachedRaw;private static BuiltinEdits cached;private static boolean invalid;
 public static synchronized BuiltinEdits load(Context context){String raw=context.getSharedPreferences("sadoi",0).getString(BuiltinEdits.KEY,"");if(!raw.equals(cachedRaw)){cachedRaw=raw;invalid=false;try{cached=BuiltinEdits.decode(raw);}catch(IllegalArgumentException e){cached=BuiltinEdits.EMPTY;invalid=true;}}if(invalid)throw new IllegalStateException("builtin_dictionary_read_failed");return cached;}
 public static BuiltinEdits forSpeech(Context context){try{return load(context);}catch(IllegalStateException e){DiagnosticLog.event(context,"BUILTIN_DICTIONARY_READ_FAILED","invalid_data=true");return BuiltinEdits.EMPTY;}}
 public static void save(Context context,BuiltinEdits edits){if(!context.getSharedPreferences("sadoi",0).edit().putString(BuiltinEdits.KEY,edits.encode()).commit())throw new IllegalStateException("dictionary_save_failed");DiagnosticLog.event(context,"BUILTIN_DICTIONARY_SAVE","entries="+edits.size());}
 private BuiltinDictionaryStore(){}
}
