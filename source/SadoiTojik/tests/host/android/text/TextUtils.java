package android.text;
/** Host-only test shim; excluded from the APK. */
public final class TextUtils {
    public static boolean isEmpty(CharSequence value){return value==null||value.length()==0;}
}
