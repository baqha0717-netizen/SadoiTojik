package tj.aminjon.sadoi;
import java.util.*;
public final class ToneSettings {
 public static final ToneSettings NEUTRAL=new ToneSettings(false,0,0,0);public final boolean enabled;public final int bass,brightness,contrast;
 public ToneSettings(boolean on,int b,int h,int c){enabled=on;bass=Math.max(-12,Math.min(12,b));brightness=Math.max(-6,Math.min(6,h));contrast=Math.max(0,Math.min(100,c));}
 public boolean active(){return enabled&&(bass!=0||brightness!=0||contrast!=0);}
 public static ToneSettings from(Map<String,?> a){return new ToneSettings(Boolean.TRUE.equals(a.get("tone_enabled")),number(a,"tone_bass"),number(a,"tone_brightness"),number(a,"tone_contrast"));}private static int number(Map<String,?> a,String k){Object v=a.get(k);return v instanceof Integer?(Integer)v:0;}
}
