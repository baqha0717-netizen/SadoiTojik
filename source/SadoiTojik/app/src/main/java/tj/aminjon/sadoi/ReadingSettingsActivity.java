package tj.aminjon.sadoi;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.*;
import java.util.Map;

public final class ReadingSettingsActivity extends SimpleActivity {
    private SharedPreferences preferences;private android.speech.tts.TextToSpeech tts;private boolean ready,destroyed;
    @Override public void onCreate(Bundle state){super.onCreate(state);preferences=getSharedPreferences("sadoi",MODE_PRIVATE);render();tts=new android.speech.tts.TextToSpeech(this,status->runOnUiThread(()->{if(!destroyed&&tts!=null&&status==0){tts.setLanguage(new java.util.Locale("tg","TJ"));ready=true;}}),getPackageName());}
    private void render(){
        page(tr("Чтение и звучание","Хондан ва садо"));
        label(tr("Пресеты меняют скорость предпрослушивания в нашем приложении. Скорость внешних клиентов остаётся под их управлением. Паузы применяются к новым фразам.","Пештанзимҳо суръати гӯшкуниро дар барномаи мо иваз мекунанд. Суръати мизоҷони беруна дар ихтиёри онҳо мемонад. Таваққуфҳо аз ибораи навбатӣ амал мекунанд."),false);
        String current=preferences.getString("reading_preset","custom");
        label(tr("Режим: ","Режим: ")+name(current),false);
        for(String key:new String[]{"fast","study","slow","book"})button(name(key),()->{
            SharedPreferences.Editor e=preferences.edit();for(Map.Entry<String,Object> entry:ReadingProfile.preset(key).entrySet()){
                Object v=entry.getValue();if(v instanceof Boolean)e.putBoolean(entry.getKey(),(Boolean)v);else if(v instanceof Integer)e.putInt(entry.getKey(),(Integer)v);else e.putString(entry.getKey(),(String)v);
            }e.apply();render();notice(tr("Пресет применён","Пештанзим истифода шуд"));
        });
        label(tr("Длительность пауз","Давомнокии таваққуфҳо"),true);
        label(tr("0 — естественная пауза; больше нуля — её заданная длительность. Для слышимого эффекта используйте режим пунктуации «Только отдельные символы». Максимум после коэффициента — 800 мс.","0 — таваққуфи табиӣ; қимати калонтар — давомнокии таъиншудаи он. Барои шунидани таъсир режими «Танҳо аломатҳои ҷудогона»-ро истифода баред. Ҳадди баъди коэффисиент — 800 мс."),false);
        toggle("natural_phrasing",tr("Использовать заданные паузы","Истифодаи таваққуфҳои таъиншуда"),true);
        slider("comma_pause",tr("После запятой, мс","Баъди вергул, мс"),0,400,10,0);
        slider("sentence_pause",tr("После предложения, мс","Баъди ҷумла, мс"),0,800,10,0);
        slider("colon_pause",tr("После двоеточия и точки с запятой, мс","Баъди дунуқта ва нуқтавергул, мс"),0,600,10,0);
        slider("paragraph_pause",tr("Между абзацами, мс","Байни сархатҳо, мс"),0,800,20,180);
        slider("pause_scale",tr("Коэффициент пауз, %","Коэффисиенти таваққуф, %"),50,200,10,100);
        label(tr("Тембр голоса","Ранги овоз"),true);
        toggle("tone_enabled",tr("Включить настройку тембра","Фаъол кардани танзими ранги овоз"),false);
        slider("tone_bass",tr("Низкие частоты, дБ","Басомадҳои паст, дБ"),-12,12,1,0);
        slider("tone_brightness",tr("Яркость голоса, дБ","Равшании овоз, дБ"),-6,6,1,0);
        slider("tone_contrast",tr("Контраст звучания, %","Контрасти садо, %"),0,100,5,0);
        label(tr("Настройки действуют для всех голосов со следующей фразы. При усилении частот сохраняется запас громкости против перегрузки. Для исходного звучания выключите настройку тембра. Эти регуляторы не исправляют произношение слов.","Танзимот аз ибораи навбатӣ барои ҳамаи овозҳо амал мекунад. Ҳангоми зиёд кардани басомадҳо захираи баландӣ нигоҳ дошта мешавад. Барои садои аслӣ танзими рангро хомӯш кунед. Ин танзимҳо талаффузро ислоҳ намекунанд."),false);
        button(tr("Прослушать с текущими настройками","Бо танзимоти ҷорӣ гӯш кардан"),this::preview);
        button(tr("Остановить пример","Қатъи намуна"),()->{if(tts!=null)tts.stop();});
        button(tr("Сбросить только тембр","Барқарор кардани танҳо ранги овоз"),()->{preferences.edit().putBoolean("tone_enabled",false).putInt("tone_bass",0).putInt("tone_brightness",0).putInt("tone_contrast",0).apply();render();});
        label(tr("Обработка звука — необязательно","Коркарди садо — ихтиёрӣ"),true);
        toggle("audio_leveling",tr("Ровная громкость и ограничение пиков","Баландии якхела ва маҳдуд кардани қуллаҳои садо"),false);
        toggle("smooth_joins",tr("Сглаживать переходы между фрагментами","Ҳамвор кардани гузариш байни порчаҳо"),false);
        label(tr("Обработка не обучает новую модель и может менять тембр. Сравните на слух; исходное звучание доступно при выключенных переключателях. Системная громкость не меняется.","Коркард модели нав намеомӯзонад ва метавонад ранги овозро тағйир диҳад. Бо гӯш муқоиса кунед; ҳангоми хомӯш будани гузаришҳо садои аслӣ дастрас аст. Баландии садои система тағйир намеёбад."),false);
        button(tr("Сбросить дополнительные настройки","Барқарор кардани танзимоти иловагӣ"),()->{preferences.edit().putString("reading_preset","custom").putInt("comma_pause",0).putInt("sentence_pause",0).putInt("colon_pause",0).putInt("paragraph_pause",180).putInt("pause_scale",100).putBoolean("audio_leveling",false).putBoolean("smooth_joins",false).putBoolean("tone_enabled",false).putInt("tone_bass",0).putInt("tone_brightness",0).putInt("tone_contrast",0).apply();render();});
    }
    private void preview(){if(!ready||tts==null){notice(tr("Голос ещё готовится","Овоз ҳоло омода мешавад"));return;}String selected=LanguagePolicy.selectedVoice(preferences.getString("voice",LanguagePolicy.FIRDAVS));java.util.Set<android.speech.tts.Voice> voices=tts.getVoices();if(voices!=null)for(android.speech.tts.Voice voice:voices)if(selected.equals(voice.getName()))tts.setVoice(voice);tts.setSpeechRate(preferences.getInt("rate",100)/100f);tts.setPitch(preferences.getInt("pitch",100)/100f);tts.speak(CheckVoiceActivity.SAMPLE,0,new android.os.Bundle(),"tone-preview");}
    @Override protected void onDestroy(){destroyed=true;if(tts!=null){tts.stop();tts.shutdown();}super.onDestroy();}
    private String name(String key){switch(key){case "fast":return tr("Быстрое","Тез");case "study":return tr("Учебное","Омӯзишӣ");case "slow":return tr("Медленное","Оҳиста");case "book":return tr("Книжное","Китобӣ");default:return tr("Свои настройки","Танзимоти шахсӣ");}}
    private void toggle(String key,String title,boolean fallback){Switch v=new Switch(this);v.setText(title);v.setTextColor(INK);v.setTextSize(18);v.setMinHeight(dp(56));v.setChecked(preferences.getBoolean(key,fallback));v.setOnCheckedChangeListener((b,on)->preferences.edit().putBoolean(key,on).putString("reading_preset","custom").apply());body.addView(v);}
    private void slider(String key,String title,int min,int max,int step,int fallback){
        int value=Math.max(min,Math.min(max,preferences.getInt(key,fallback)));TextView label=label(title+": "+value,false);SeekBar bar=new SeekBar(this);bar.setMinHeight(dp(56));bar.setMax((max-min)/step);bar.setProgress((value-min)/step);bar.setContentDescription(label.getText());
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}public void onProgressChanged(SeekBar s,int n,boolean user){int v=min+n*step;label.setText(title+": "+v);s.setContentDescription(label.getText());if(user)preferences.edit().putInt(key,v).putString("reading_preset","custom").apply();}});body.addView(bar);
    }
}
