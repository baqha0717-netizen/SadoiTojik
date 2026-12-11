package tj.aminjon.sadoi;
import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.speech.tts.TextToSpeech;
import java.util.ArrayList;
import java.util.Arrays;

public final class CheckVoiceActivity extends Activity {
    public static final String SAMPLE="Салом! Ин синтезатори нутқи тоҷикӣ аст. Соат чордаҳу сӣ дақиқа.";
    @Override public void onCreate(Bundle state){
        super.onCreate(state); Intent result=new Intent();
        DiagnosticLog.event(this,"CHECK_VOICE_DATA","action="+getIntent().getAction());
        if(TextToSpeech.Engine.ACTION_GET_SAMPLE_TEXT.equals(getIntent().getAction())){
            result.putExtra(TextToSpeech.Engine.EXTRA_SAMPLE_TEXT,SAMPLE);
            setResult(TextToSpeech.LANG_AVAILABLE,result);
        }else{
            ArrayList<String> voices=new ArrayList<>(Arrays.asList("tgk-TJK"));
            result.putStringArrayListExtra(TextToSpeech.Engine.EXTRA_AVAILABLE_VOICES,voices);
            result.putStringArrayListExtra(TextToSpeech.Engine.EXTRA_UNAVAILABLE_VOICES,new ArrayList<>());
            setResult(TextToSpeech.Engine.CHECK_VOICE_DATA_PASS,result);
        }
        finish();
    }
}
