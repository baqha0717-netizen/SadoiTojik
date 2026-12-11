package tj.aminjon.sadoi;
import com.github.olga_yakovleva.rhvoice.TTSEngine;
/** Shared, testable settings: the original voice pitch and the highest native quality. */
public final class FirdavsProfile {
    public static void configure(TTSEngine engine){
        if(!engine.configure("quality","max"))throw new IllegalStateException("Native maximum quality not available");
        if(!engine.configure("punctuation_mode","none"))throw new IllegalStateException("Native punctuation configuration failed");
        if(!engine.configure("indicate_capitals","off"))throw new IllegalStateException("Native capitals configuration failed");
        if(!engine.configure("cap_pitch_factor","1.0"))throw new IllegalStateException("Native capital pitch configuration failed");
    }
    public static double pitch(int requested,boolean natural){return natural?1.0:Math.max(.5,Math.min(2,requested/100.0));}
    private FirdavsProfile(){}
}
