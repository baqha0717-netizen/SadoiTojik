package tj.aminjon.sadoi;

/** Output-only PCM gain, applied once after optional leveling. */
public final class SpeechVolume {
    public static final int DEFAULT=125,MIN=50,MAX=200;
    private static final double CEILING=29204.0,KNEE=0.85;
    public static int percent(int value){return Math.max(MIN,Math.min(MAX,value));}
    public static short sample(short input,int value){
        int percent=percent(value);
        // A real bypass preserves original audio, including its original peaks.
        if(percent==100)return input;
        double y=input*(percent/100.0);
        if(percent>100){
            double absolute=Math.abs(y);
            if(absolute>CEILING*KNEE)y=Math.copySign(CEILING*(KNEE+(1-KNEE)*Math.tanh((absolute/CEILING-KNEE)/(1-KNEE))),y);
        }
        return (short)Math.round(y);
    }
    private SpeechVolume(){}
}
