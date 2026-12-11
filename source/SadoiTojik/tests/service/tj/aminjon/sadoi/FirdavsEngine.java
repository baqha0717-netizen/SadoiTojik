package tj.aminjon.sadoi; import com.github.olga_yakovleva.rhvoice.TTSClient;
public final class FirdavsEngine {
 static int calls,failNext;static String lastModel,lastText;static Runnable duringNext;
 public static final class Options {public final ToneSettings tone;public final boolean leveling=false,joins=false;public final int volume;public Options(android.content.Context c){tone=new ToneSettings(c.getSharedPreferences("sadoi",0).getBoolean("tone_enabled",false),c.getSharedPreferences("sadoi",0).getInt("tone_bass",0),c.getSharedPreferences("sadoi",0).getInt("tone_brightness",0),c.getSharedPreferences("sadoi",0).getInt("tone_contrast",0));volume=SpeechVolume.percent(c.getSharedPreferences("sadoi",0).getInt("speech_volume",SpeechVolume.DEFAULT));}}
 public void prepare(android.content.Context c,String model)throws Exception {if(!LanguagePolicy.MODELS.contains(model))throw new AssertionError("unknown warm voice");}
 public void speak(android.content.Context c,String model,String text,int rate,int pitch,TTSClient client,Options options)throws Exception {
  calls++;lastModel=model;lastText=text;if(!LanguagePolicy.MODELS.contains(model))throw new AssertionError("removed model called");
  int failure=failNext;failNext=0;
  Runnable action=duringNext;duringNext=null;
  if(failure==1)throw new IllegalStateException("test native failure before PCM");
  if(client.setSampleRate(24000)){
   if(failure==2)throw new IllegalStateException("test native failure after start");
   if(action!=null)action.run();
   client.playSpeech(new short[]{200,100,20,0,-20,-100,-200,0});
   if(failure==3)throw new IllegalStateException("test native failure after PCM");
  }
 }
 public void close(){}
}
