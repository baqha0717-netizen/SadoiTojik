package tj.aminjon.sadoi;

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.os.Build;
import java.util.*;

/** Export-time summary of this package only; deliberately excludes descriptions and traces. */
public final class ProcessExitSummary {
    public static String describe(Context context){
        if(Build.VERSION.SDK_INT<30)return "ANDROID_PROCESS_EXITS: unavailable_before_API_30\n";
        StringBuilder b=new StringBuilder("ANDROID_PROCESS_EXITS (fresh system query; this package only)\n");
        long after=context.getSharedPreferences("diagnostics",Context.MODE_PRIVATE).getLong("exit_after",0);
        try{
            ActivityManager manager=(ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE);
            List<ApplicationExitInfo> exits=manager.getHistoricalProcessExitReasons(context.getPackageName(),0,8);int count=0;
            for(ApplicationExitInfo e:exits){if(e.getTimestamp()<=after)continue;count++;b.append("time=").append(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z",Locale.ROOT).format(new Date(e.getTimestamp()))).append(" reason=").append(reason(e.getReason())).append(" reason_code=").append(e.getReason()).append(" status=").append(e.getStatus()).append(" importance=").append(e.getImportance()).append(" pss_kb=").append(e.getPss()).append(" rss_kb=").append(e.getRss()).append('\n');}
            if(count==0)b.append("no_available_records_after_clear\n");
        }catch(RuntimeException|LinkageError e){b.append("unavailable_type=").append(e.getClass().getSimpleName()).append('\n');}
        return b.toString();
    }
    private static String reason(int reason){switch(reason){
        case ApplicationExitInfo.REASON_ANR:return "ANR";
        case ApplicationExitInfo.REASON_CRASH:return "JAVA_CRASH";
        case ApplicationExitInfo.REASON_CRASH_NATIVE:return "NATIVE_CRASH";
        case ApplicationExitInfo.REASON_LOW_MEMORY:return "LOW_MEMORY";
        case ApplicationExitInfo.REASON_USER_REQUESTED:return "USER_REQUESTED";
        case ApplicationExitInfo.REASON_SIGNALED:return "SIGNALED";
        case ApplicationExitInfo.REASON_EXIT_SELF:return "EXIT_SELF";
        default:return "OTHER";
    }}
    private ProcessExitSummary(){}
}
