package tj.aminjon.sadoi;

import android.os.Bundle;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public final class InformationActivity extends SimpleActivity {
    @Override public void onCreate(Bundle state){
        super.onCreate(state);String topic=getIntent().getStringExtra("topic");String asset;
        if("privacy".equals(topic)){page(tr("Конфиденциальность","Махфият"));asset=tajik?"privacy_tg.txt":"privacy_ru.txt";}
        else{page(tr("Справка","Роҳнамо"));asset=tajik?"help_tg.txt":"help_ru.txt";}
        try(InputStream in=getAssets().open(asset)){label(BackupManager.read(in),false);}catch(Exception e){label(tr("Не удалось открыть справку","Роҳнамо кушода нашуд"),false);}
    }
}
