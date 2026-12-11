package tj.aminjon.sadoi;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.*;

public final class DiagnosticStoreTest {
    private static int checks;
    private static void check(boolean ok,String detail){checks++;if(!ok)throw new AssertionError(detail);}
    public static void main(String[] args)throws Exception{
        File dir=Files.createTempDirectory("sadoi-diagnostics-").toFile();DiagnosticStore s=new DiagnosticStore(dir);
        s.event(false,"SYNTH_REQUEST","chars=42");check(s.events().isEmpty(),"disabled events do not persist");
        s.event(true,"SYNTH_REQUEST","chars=42");check(s.events().contains("chars=42"),"enabled events persist");
        s.event(false,"SECOND","hidden");check(!s.events().contains("hidden"),"toggle off stops new events without deleting earlier records");
        IllegalArgumentException cause=new IllegalArgumentException("PASSWORD_AND_DOCUMENT");IOException error=new IOException("PRIVATE_SPOKEN_TEXT",cause);
        String safe=DiagnosticStore.safeThrowable(error);check(!safe.contains("PASSWORD_AND_DOCUMENT")&&!safe.contains("PRIVATE_SPOKEN_TEXT"),"exception and cause messages omitted");
        check(safe.contains("java.io.IOException")&&safe.contains("java.lang.IllegalArgumentException"),"types retained");
        s.issue("VOICE_LOAD_FAILED",safe,true,false);check(s.lastError().contains("VOICE_LOAD_FAILED"),"engine error stored with journal off");
        String last=s.lastError();s.issue("REPORT_SAVE_FAILED","type=IOException",false,false);check(last.equals(s.lastError()),"non-engine problem does not overwrite engine error");
        s.issue("SYNTH_ERROR","code=-3",true,true);check(last.equals(s.lastError()),"generic callback preserves recent detailed fault");
        check(s.issues().contains("SYNTH_ERROR")&&s.issues().contains("REPORT_SAVE_FAILED"),"all problems have independent history");
        DiagnosticStore reopened=new DiagnosticStore(dir);check(last.equals(reopened.lastError()),"last error survives new store/process-like reload");
        s.clearJournal();check(s.events().isEmpty()&&s.issues().isEmpty(),"journal clears normal and independent history");check(last.equals(s.lastError()),"journal clear retains independent last engine error");
        s.clearLastError();check(s.lastError().isEmpty(),"last error can be cleared separately");s.issue("SYNTH_ERROR","code=-3",true,true);check(s.lastError().contains("SYNTH_ERROR"),"fresh callback recorded immediately after clear");
        last=s.lastError();for(int i=0;i<1000;i++){s.event(true,"NORMAL","row="+i+" "+String.join("",java.util.Collections.nCopies(120,"ш")));s.issue("UI_STALL_SUSPECTED","threshold_ms=5000 row="+i,false,false);}
        check(new File(dir,"tts-diagnostics.log").length()<=DiagnosticStore.EVENTS_LIMIT,"event byte bound includes UTF-8");
        check(new File(dir,"tts-issues.log").length()<=DiagnosticStore.ISSUES_LIMIT,"problem history byte bound");check(s.events().contains("row=999"),"rotation retains newest ordinary event");check(s.issues().contains("row=999"),"rotation retains newest problem");check(last.equals(s.lastError()),"rotation never evicts last engine error");
        String frames=DiagnosticStore.safeFrames(new StackTraceElement[]{new StackTraceElement("user secret","text secret","filename secret",3)});check(!frames.contains("secret"),"unsafe frame fields and filenames excluded");
        s.clearJournal();ExecutorService pool=Executors.newFixedThreadPool(4);java.util.List<Future<?>> jobs=new java.util.ArrayList<>();for(int t=0;t<4;t++){final int id=t;jobs.add(pool.submit(()->{DiagnosticStore worker=new DiagnosticStore(dir);for(int n=0;n<60;n++)worker.event(true,"PARALLEL","worker="+id+" n="+n);}));}for(Future<?> job:jobs)job.get();pool.shutdown();check(s.events().split("\\n").length==240,"concurrent writers preserve complete lines");
        check(!s.issues().contains("PRIVATE_SPOKEN_TEXT"),"no message leakage to history");System.out.println("PASS "+checks+" persistent diagnostic store/privacy/rotation/concurrency checks");
    }
}
