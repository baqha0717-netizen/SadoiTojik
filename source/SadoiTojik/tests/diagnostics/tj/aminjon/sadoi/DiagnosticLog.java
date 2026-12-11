package tj.aminjon.sadoi;
import android.content.Context;
/** In-memory host observer replaces only the Android file journal. */
public final class DiagnosticLog {
    static long bytes;static String status;static int count,engineErrors;
    static String nonce(String s){return s;}
    static void event(Context c,String a,String b){}
    static void receipt(Context c,String id,String voice,String state,long n,int rate){bytes=n;status=state;count++;}
    static void engineError(Context c,int code,String voice){engineErrors++;}
    static void reset(){bytes=0;status=null;count=0;engineErrors=0;}
}
