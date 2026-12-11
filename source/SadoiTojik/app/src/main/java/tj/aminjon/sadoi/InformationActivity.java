package tj.aminjon.sadoi;

import android.os.Bundle;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public final class InformationActivity extends SimpleActivity {
    @Override public void onCreate(Bundle state){
        super.onCreate(state);String topic=getIntent().getStringExtra("topic");String asset;
        if("privacy".equals(topic)){page(tr("Конфиденциальность","Махфият"));asset=UiLanguage.asset(this,"privacy");}
        else{page(tr("Справка","Роҳнамо"));asset=UiLanguage.asset(this,"help");}
        try(InputStream in=getAssets().open(asset)){label(BackupManager.read(in),false);}catch(Exception e){label(tr("Не удалось открыть справку","Роҳнамо кушода нашуд"),false);}
    }
}
