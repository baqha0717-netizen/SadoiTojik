package android.speech.tts;
public final class SynthesisRequest {
 private final String voice,language,country,text;private android.os.Bundle params;private int uid=1;
 public SynthesisRequest params(android.os.Bundle p,int caller){params=p;uid=caller;return this;}
 public SynthesisRequest(String v,String l,String c,String t){voice=v;language=l;country=c;text=t;}
 public String getVoiceName(){return voice;}public String getLanguage(){return language;}public String getCountry(){return country;}public String getVariant(){return "";}
 public CharSequence getCharSequenceText(){return text;}public android.os.Bundle getParams(){return params;}public int getSpeechRate(){return 100;}public int getPitch(){return 100;}public int getCallerUid(){return uid;}
}
