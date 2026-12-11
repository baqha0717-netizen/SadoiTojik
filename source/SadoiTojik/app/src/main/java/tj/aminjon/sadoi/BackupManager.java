package tj.aminjon.sadoi;

import android.content.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class BackupManager {
    public static final int MAX_BYTES=16777216;
    public static final class Snapshot {
        public final Map<String,Object> settings;public final List<PronunciationRules.Rule> dictionary;public final PronunciationCatalog catalog;
        Snapshot(Map<String,Object> s,List<PronunciationRules.Rule> d){this(s,PronunciationCatalog.legacy(d));}
        Snapshot(Map<String,Object> s,PronunciationCatalog c){settings=s;catalog=c;PronunciationCatalog.Group g=c.find(PronunciationCatalog.DEFAULT_ID);dictionary=g==null?Collections.emptyList():g.entries;}
    }
    public static String export(Context context)throws JSONException{
        SharedPreferences prefs=context.getSharedPreferences("sadoi",Context.MODE_PRIVATE);
        Map<String,?> current=prefs.getAll();Map<String,Object> allowed=new LinkedHashMap<>();
        for(String key:SettingsSchema.keys())if(current.containsKey(key))allowed.put(key,current.get(key));
        JSONObject settings=new JSONObject();for(Map.Entry<String,Object> e:SettingsSchema.validate(allowed).entrySet())settings.put(e.getKey(),e.getValue());
        return new JSONObject().put("format","sadoi-backup").put("schema_version",2).put("app_version",AppVersion.NAME).put("settings",settings).put("dictionaries",CatalogCodec.json(PronunciationStore.catalog(context))).toString(2);
    }
    public static Snapshot decode(String text)throws JSONException{
        JSONObject root=new JSONObject(text.startsWith("\ufeff")?text.substring(1):text);
        if(!"sadoi-backup".equals(root.get("format"))||!(root.get("schema_version") instanceof Number)||(root.getDouble("schema_version")!=1&&root.getDouble("schema_version")!=2))throw new IllegalArgumentException("version");
        JSONObject s=root.getJSONObject("settings");Map<String,Object> values=new LinkedHashMap<>();Iterator<String> keys=s.keys();while(keys.hasNext()){String k=keys.next();values.put(k,s.get(k));}
        return new Snapshot(SettingsSchema.validate(values),root.getDouble("schema_version")==1?PronunciationCatalog.legacy(DictionaryCodec.parseJson(root.getJSONObject("dictionary"))):CatalogCodec.decode(root.getJSONObject("dictionaries").toString()));
    }
    public static String read(InputStream input)throws IOException{
        if(input==null)throw new IOException("stream");
        try(InputStream in=input;ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>MAX_BYTES)throw new IOException("size_limit");out.write(b,0,n);}
            try{return StandardCharsets.UTF_8.newDecoder().onMalformedInput(java.nio.charset.CodingErrorAction.REPORT).decode(java.nio.ByteBuffer.wrap(out.toByteArray())).toString();}
            catch(java.nio.charset.CharacterCodingException e){throw new IOException("encoding");}
        }
    }
    private static File undoFile(Context context){return new File(context.getFilesDir(),"settings-undo.json");}
    private static void saveUndo(Context context)throws Exception{
        android.util.AtomicFile file=new android.util.AtomicFile(undoFile(context));FileOutputStream out=null;
        try{out=file.startWrite();out.write(export(context).getBytes(StandardCharsets.UTF_8));file.finishWrite(out);}
        catch(Exception e){if(out!=null)file.failWrite(out);throw e;}
    }
    public static synchronized void restore(Context context,Snapshot snapshot,boolean remember)throws Exception{
        // Revalidate before touching preferences, even when called with an existing preview.
        Map<String,Object> checked=SettingsSchema.validate(snapshot.settings);String dictionary=CatalogCodec.json(snapshot.catalog).toString();
        SharedPreferences prefs=context.getSharedPreferences("sadoi",0);String oldDictionary=prefs.getString(PronunciationStore.KEY,"");Map<String,Object> oldSettings=new LinkedHashMap<>();for(Map.Entry<String,?> e:prefs.getAll().entrySet())if(SettingsSchema.keys().contains(e.getKey()))oldSettings.put(e.getKey(),e.getValue());oldSettings=SettingsSchema.validate(oldSettings);
        String previous=null;try{previous=export(context);}catch(IllegalStateException e){if(!"dictionary_read_failed".equals(e.getMessage()))throw e;}
        if(previous!=null){if(remember)saveUndo(context);}else{
            if(!prefs.edit().putString("dictionary_corrupt_recovery",oldDictionary).commit())throw new IOException("commit");undoFile(context).delete();
        }
        if(!write(context,checked,dictionary)){write(context,oldSettings,oldDictionary);throw new IOException("commit");}
        DiagnosticLog.event(context,"BACKUP_RESTORE","settings="+checked.size()+" rules="+snapshot.catalog.size());
    }
    private static boolean write(Context context,Map<String,Object> settings,String dictionary){
        SharedPreferences.Editor editor=context.getSharedPreferences("sadoi",Context.MODE_PRIVATE).edit();
        for(String key:SettingsSchema.keys())editor.remove(key);
        editor.remove("ru_compat").remove("reading_language");
        for(Map.Entry<String,Object> e:settings.entrySet()){
            Object v=e.getValue();if(v instanceof Boolean)editor.putBoolean(e.getKey(),(Boolean)v);else if(v instanceof Integer)editor.putInt(e.getKey(),(Integer)v);else editor.putString(e.getKey(),(String)v);
        }
        return editor.putString(PronunciationStore.KEY,dictionary).commit();
    }
    public static synchronized void importDictionary(Context c,List<PronunciationRules.Rule> rules)throws Exception{importDictionary(c,PronunciationCatalog.DEFAULT_ID,rules);}
    public static synchronized void importDictionary(Context c,String id,List<PronunciationRules.Rule> rules)throws Exception{
        PronunciationCatalog old=PronunciationStore.catalog(c);PronunciationCatalog.Group g=old.find(id);if(g==null)g=new PronunciationCatalog.Group(id,"Мой словарь",PronunciationCatalog.ALL,true,Collections.emptyList());importCatalog(c,old.put(g.withEntries(rules)));
    }
    public static synchronized void importCatalog(Context c,PronunciationCatalog catalog)throws Exception{
        String raw=CatalogCodec.json(catalog).toString();SharedPreferences prefs=c.getSharedPreferences("sadoi",0);String previous=prefs.getString(PronunciationStore.KEY,"");saveUndo(c);if(!prefs.edit().putString(PronunciationStore.KEY,raw).commit()){prefs.edit().putString(PronunciationStore.KEY,previous).commit();throw new IOException("commit");}DiagnosticLog.event(c,"DICTIONARY_IMPORT","groups="+catalog.groups.size()+" rules="+catalog.size());
    }
    public static void undo(Context context)throws Exception{Snapshot snapshot=decode(read(new FileInputStream(undoFile(context))));restore(context,snapshot,false);undoFile(context).delete();}
    public static boolean hasUndo(Context context){return undoFile(context).isFile();}
    private BackupManager(){}
}
