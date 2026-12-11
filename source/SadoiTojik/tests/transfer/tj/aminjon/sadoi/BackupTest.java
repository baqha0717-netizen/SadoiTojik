package tj.aminjon.sadoi;
import android.content.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class BackupTest {
    static int checks;static void check(boolean v,String why){checks++;if(!v)throw new AssertionError(why);}
    static final class Memory implements SharedPreferences {
        final Map<String,Object> values=new HashMap<>();boolean failNext;
        public Map<String,?> getAll(){return new HashMap<>(values);}public String getString(String k,String d){return values.containsKey(k)?(String)values.get(k):d;}public boolean getBoolean(String k,boolean d){return values.containsKey(k)?(Boolean)values.get(k):d;}
        public Editor edit(){return new Editor(){Map<String,Object> changed=new HashMap<>();Set<String> removed=new HashSet<>();
            public Editor remove(String k){removed.add(k);return this;}public Editor putString(String k,String v){changed.put(k,v);return this;}public Editor putBoolean(String k,boolean v){changed.put(k,v);return this;}public Editor putInt(String k,int v){changed.put(k,v);return this;}
            public void apply(){commit();}public boolean commit(){for(String k:removed)values.remove(k);values.putAll(changed);boolean okay=!failNext;failNext=false;return okay;}
        };}
    }
    static final class App extends Context {
        final Memory prefs=new Memory();final File directory;App(File d){directory=d;d.mkdirs();}public SharedPreferences getSharedPreferences(String name,int mode){return prefs;}public File getFilesDir(){return directory;}
    }
    public static void main(String[] args)throws Exception{
        App app=new App(new File(args[0]));app.prefs.values.put("text","PRIVATE_DOCUMENT");app.prefs.values.put("diagnostic_id","PRIVATE_ID");app.prefs.values.put("voice",LanguagePolicy.FIRDAVS);app.prefs.values.put("rate",110);app.prefs.values.put("natural_pitch",true);
        PronunciationStore.save(app,Arrays.asList(new PronunciationRules.Rule("ном","номи тоҷикӣ",true)));
        String initial=BackupManager.export(app);check(!initial.contains("PRIVATE_DOCUMENT")&&!initial.contains("PRIVATE_ID"),"backup excludes document and identities");
        BackupManager.Snapshot snapshot=BackupManager.decode(initial);check(snapshot.dictionary.size()==1&&snapshot.settings.get("rate").equals(110),"backup roundtrip");
        app.prefs.values.put("speech_volume",160);BackupManager.Snapshot louder=BackupManager.decode(BackupManager.export(app));
        check(louder.settings.get("speech_volume").equals(160),"backup exports selected gain");
        app.prefs.values.put("speech_volume",50);BackupManager.restore(app,louder,false);check(app.prefs.values.get("speech_volume").equals(160),"restore applies selected gain");
        BackupManager.restore(app,snapshot,false);check(!app.prefs.values.containsKey("speech_volume"),"older backup returns default gain");
        app.prefs.values.put(SymbolPreferences.KEY,"#👍!");
        BackupManager.Snapshot withSymbols=BackupManager.decode(BackupManager.export(app));
        check(SymbolPreferences.decode((String)withSymbols.settings.get(SymbolPreferences.KEY)).contains(0x1f44d),"backup retains supplementary Unicode symbol");
        app.prefs.values.put(SymbolPreferences.KEY,"@");BackupManager.restore(app,withSymbols,false);
        check(SymbolPreferences.decode(app.prefs.getString(SymbolPreferences.KEY,"")).equals(SymbolPreferences.decode("#👍!")),"restore applies symbol selection");
        BackupManager.restore(app,snapshot,false);check(!app.prefs.values.containsKey(SymbolPreferences.KEY),"older backup restores default all-readable selection");
        app.prefs.values.put("rate",130);BackupManager.restore(app,snapshot,true);check(app.prefs.values.get("rate").equals(110)&&BackupManager.hasUndo(app),"restore and previous snapshot");
        check("PRIVATE_DOCUMENT".equals(app.prefs.values.get("text")),"restore does not touch local document");
        BackupManager.undo(app);check(app.prefs.values.get("rate").equals(130)&&!BackupManager.hasUndo(app),"undo restore");
        BackupManager.importDictionary(app,Arrays.asList(new PronunciationRules.Rule("нав","овоз",false)));check(PronunciationStore.entries(app).size()==1&&PronunciationStore.entries(app).get(0).source.equals("нав"),"cache observes imported dictionary");
        BackupManager.undo(app);check(PronunciationStore.entries(app).get(0).source.equals("ном"),"undo dictionary");
        Map<String,Object> before=new HashMap<>(app.prefs.values);app.prefs.failNext=true;boolean failed=false;try{BackupManager.restore(app,snapshot,true);}catch(IOException expected){failed=true;}
        check(failed&&before.equals(app.prefs.values),"commit failure restores prior in-memory settings");
        failed=false;try{BackupManager.decode(initial.replace("\"schema_version\": 2","\"schema_version\": 9"));}catch(IllegalArgumentException expected){failed=true;}check(failed,"future backup rejected");
        failed=false;try{BackupManager.decode(initial.replace("\"rate\": 110","\"text\": \"injected\""));}catch(IllegalArgumentException expected){failed=true;}check(failed,"unknown preference rejected");
        byte[] tooLarge=new byte[BackupManager.MAX_BYTES+1];failed=false;try{BackupManager.read(new ByteArrayInputStream(tooLarge));}catch(IOException expected){failed=true;}check(failed,"file size bounded");
        failed=false;try{BackupManager.read(new ByteArrayInputStream(new byte[]{(byte)0xc3,0x28}));}catch(IOException expected){failed=true;}check(failed,"broken UTF8 rejected");
        check("Тоҷикӣ".equals(BackupManager.read(new ByteArrayInputStream("Тоҷикӣ".getBytes(StandardCharsets.UTF_8)))),"UTF8 preserved");
        System.out.println("PASS "+checks+" backup/restore/undo/privacy checks (host preference stand-in)");
    }
}
