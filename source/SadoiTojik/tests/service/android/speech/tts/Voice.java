package android.speech.tts; import java.util.*;
public final class Voice {public static final int QUALITY_NORMAL=300,LATENCY_NORMAL=300;private final String name;private final Locale locale;
 public Voice(String n,Locale l,int q,int d,boolean network,Set<String> features){name=n;locale=l;}
 public String getName(){return name;}public Locale getLocale(){return locale;}
}
