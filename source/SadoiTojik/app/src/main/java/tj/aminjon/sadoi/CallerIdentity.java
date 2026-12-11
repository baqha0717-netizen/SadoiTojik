package tj.aminjon.sadoi;

import android.content.Context;
import java.util.Arrays;

/** Identifies the immediate caller only; shared UID and proxy callers are ambiguous. */
public final class CallerIdentity {
    public static String describe(Context context,int uid){
        try{
            String[] packages=context.getPackageManager().getPackagesForUid(uid);
            if(packages==null||packages.length==0)return "uid="+uid+" packages=unknown";
            Arrays.sort(packages);
            return "uid="+uid+" packages="+String.join(",",packages)+" identity="+(packages.length==1?"single":"ambiguous");
        }catch(RuntimeException e){return "uid="+uid+" packages=unavailable";}
    }
    private CallerIdentity(){}
}
