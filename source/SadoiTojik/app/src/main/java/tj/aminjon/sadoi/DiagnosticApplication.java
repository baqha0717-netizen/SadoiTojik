package tj.aminjon.sadoi;

import android.app.*;
import android.os.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** Crash handler delegates to Android; foreground watchdog records suspected UI stalls. */
public final class DiagnosticApplication extends Application implements Application.ActivityLifecycleCallbacks {
    private volatile boolean foreground;private volatile long epoch;private Thread watcher;
    private final Handler main=new Handler(Looper.getMainLooper());
    @Override public void onCreate(){
        super.onCreate();
        android.content.SharedPreferences prefs=getSharedPreferences("sadoi",MODE_PRIVATE);android.content.SharedPreferences.Editor migration=prefs.edit().remove("ru_compat").remove("reading_language");if(LanguagePolicy.NEURAL.equals(prefs.getString("voice","")))migration.putString("voice",LanguagePolicy.FIRDAVS);migration.apply();
        Thread cleanup=new Thread(()->{
            try{LegacyVoiceCleanup.remove(getFilesDir());}
            catch(java.io.IOException|RuntimeException e){DiagnosticLog.fault(this,"LEGACY_DATA_CLEANUP_FAILED",e);}
        },"Sadoi-legacy-cleanup");cleanup.start();
        Thread.UncaughtExceptionHandler previous=Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread,error)->{
            try{DiagnosticLog.problem(this,"UNCAUGHT_JAVA",DiagnosticStore.safeThrowable(error),false,false);}catch(Throwable ignored){}
            finally{if(previous!=null)previous.uncaughtException(thread,error);else{android.os.Process.killProcess(android.os.Process.myPid());System.exit(10);}}
        });registerActivityLifecycleCallbacks(this);
    }
    @Override public void onActivityResumed(Activity activity){
        foreground=true;long ticket=++epoch;if(watcher!=null)watcher.interrupt();
        try{watcher=new Thread(()->{try{watch(ticket);}catch(RuntimeException|LinkageError ignored){}},"Sadoi-UI-watch");watcher.setDaemon(true);watcher.start();}catch(RuntimeException|LinkageError ignored){}
    }
    @Override public void onActivityPaused(Activity activity){foreground=false;epoch++;if(watcher!=null)watcher.interrupt();}
    private void watch(long ticket){
        AtomicBoolean pending=new AtomicBoolean(false);long sent=0;boolean reported=false;
        while(foreground&&epoch==ticket){
            try{Thread.sleep(1000);}catch(InterruptedException e){return;}
            if(!foreground||epoch!=ticket)return;
            if(!pending.get()){
                reported=false;pending.set(true);sent=SystemClock.uptimeMillis();main.post(()->pending.set(false));
            }else if(!reported&&SystemClock.uptimeMillis()-sent>=5000&&!Debug.isDebuggerConnected()){
                reported=true;DiagnosticLog.problem(this,"UI_STALL_SUSPECTED","threshold_ms=5000; not_confirmed_ANR; main_frames="+DiagnosticStore.safeFrames(Looper.getMainLooper().getThread().getStackTrace()),false,false);
            }
        }
    }
    @Override public void onActivityCreated(Activity a,Bundle b){}
    @Override public void onActivityStarted(Activity a){}
    @Override public void onActivityStopped(Activity a){}
    @Override public void onActivitySaveInstanceState(Activity a,Bundle b){}
    @Override public void onActivityDestroyed(Activity a){}
}
