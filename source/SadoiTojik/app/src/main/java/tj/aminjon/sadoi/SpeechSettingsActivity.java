package tj.aminjon.sadoi;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.*;

public final class SpeechSettingsActivity extends SimpleActivity {
    private SharedPreferences preferences;private SeekBar pitch;private TextView pitchLabel;
    @Override public void onCreate(Bundle state){super.onCreate(state);preferences=getSharedPreferences("sadoi",MODE_PRIVATE);page(tr("Речь и произношение","Нутқ ва талаффуз"));
        label(tr("Звучание голоса","Садои овоз"),true);
        body.addView(ScreenUi.toggle(this,tr("Родная высота — мягче звучание","Оҳанги аслӣ — садои нармтар"),preferences.getBoolean("natural_pitch",true),(b,on)->{preferences.edit().putBoolean("natural_pitch",on).apply();updatePitch();}));
        label(tr("Вопросы и восклицания читаются с усиленной интонацией во всех трёх голосах. Для чтения текста без названий знаков выберите «Только отдельные символы».","Саволҳо ва ҷумлаҳои хитобӣ дар ҳар се овоз бо оҳанги равшантар хонда мешаванд. Барои хондани матн бе номи аломатҳо «Танҳо аломатҳои ҷудогона»-ро интихоб кунед."),false);
        slider("rate",tr("Скорость в приложении","Суръат дар барнома"),50,250,100);
        slider("pitch",tr("Высота голоса","Баландии оҳанг"),50,200,100);updatePitch();
        slider("speech_volume",tr("Громкость синтезатора","Баландии садои синтезатор"),50,200,SpeechVolume.DEFAULT);
        label(tr("По умолчанию 125%. 100% — исходная громкость; до 200% — усиление с ограничением пиков. Применяется к новым фразам во всех трёх голосах, в том числе в экранном дикторе. Громкость Android регулируется отдельно.","Пешфарз 125%. 100% — баландии аслӣ; то 200% — пурзӯркунӣ бо маҳдуд кардани қуллаҳои садо. Ба ибораҳои нав дар ҳар се овоз, аз ҷумла хонандаи экран, амал мекунад. Баландии садои Android алоҳида танзим мешавад."),false);
        label(tr("Скорость экранного диктора настраивается в самом дикторе. Родная высота применяется и к новым запросам Jieshuo/TalkBack.","Суръати хонандаи экран дар худи он танзим мешавад. Оҳанги аслӣ ба дархостҳои нави Jieshuo/TalkBack низ амал мекунад."),false);
        label(tr("Язык чтения: таджикский","Забони хондан: тоҷикӣ"),false);
        label(tr("Чтение пунктуации","Хондани аломатҳои китобат"),true);
        choices("punctuation_mode",new String[]{tr("Все знаки по-таджикски","Ҳамаи аломатҳо ба тоҷикӣ"),tr("Только отдельные символы","Танҳо аломатҳои ҷудогона")},TajikSymbols.ALL);
        button(tr("Какие символы читать","Кадом аломатҳо хонда шаванд"),()->startActivity(new android.content.Intent(this,SymbolSettingsActivity.class)));
        label(tr("Для книг выбирайте «Только отдельные символы»: внутри предложений сохраняются паузы. Одиночный знак продолжает называться по-таджикски.","Барои китоб «Танҳо аломатҳои ҷудогона»-ро интихоб кунед: дар ҷумлаҳо таваққуф мемонад. Аломати танҳо ба тоҷикӣ хонда мешавад."),false);
        label(tr("Смайлики","Шаклакҳо"),true);
        body.addView(ScreenUi.toggle(this,tr("Игнорировать смайлики","Шаклакҳоро нодида гирифтан"),preferences.getBoolean("ignore_emojis",false),(b,on)->preferences.edit().putBoolean("ignore_emojis",on).apply()));
        label(tr("Пропускать эмодзи и текстовые смайлики при чтении. По умолчанию выключено.","Ҳангоми хондан эмоҷи ва шаклакҳои матниро гузарондан. Пешфарз хомӯш аст."),false);
        label(tr("Номера телефонов","Рақамҳои телефон"),true);
        choices("phone_number_mode",new String[]{tr("По цифрам","Рақам ба рақам"),tr("Сохранять группировку из текста","Нигоҳ доштани гурӯҳбандии матн"),tr("Читать по две цифры","Ду рақамӣ хондан")},PhoneNumbers.GROUPED);
        label(tr("В режимах группировки и чтения по две цифры последние четыре цифры телефонного номера читаются двумя парами: 9090 — навад навад, 8059 — ҳаштод панҷоҳу нуҳ. Остальная часть номера сохраняет выбранный способ чтения. Начальные нули не пропускаются. Режим «По цифрам» читает весь номер отдельными цифрами. Настройки действуют и в экранном дикторе, начиная со следующей фразы.","Дар режимҳои гурӯҳбандӣ ва ду рақамӣ хондан чор рақами охири телефон ду ҷуфт хонда мешаванд: 9090 — навад навад, 8059 — ҳаштод панҷоҳу нуҳ. Қисми боқимонда мувофиқи режими интихобшуда хонда мешавад. Сифрҳои аввал нигоҳ дошта мешаванд. Режими «Рақам ба рақам» тамоми рақами телефонро алоҳида мехонад. Танзимот аз ибораи навбатӣ дар хонандаи экран низ амал мекунанд."),false);
    }
    private void choices(String key,String[] names,int fallback){RadioGroup group=new RadioGroup(this);int checked=preferences.getInt(key,fallback);if(checked<0||checked>=names.length)checked=fallback;for(int i=0;i<names.length;i++){RadioButton b=new RadioButton(this);b.setId(View.generateViewId());b.setTag(i);b.setText(names[i]);ScreenUi.radio(this,b);group.addView(b);if(i==checked)group.check(b.getId());}group.setOnCheckedChangeListener((g,id)->{View b=g.findViewById(id);if(b!=null)preferences.edit().putInt(key,(Integer)b.getTag()).apply();});body.addView(group);}
    private void slider(String key,String title,int min,int max,int fallback){int value=Math.max(min,Math.min(max,preferences.getInt(key,fallback)));TextView label=label(title+": "+value+"%",false);SeekBar bar=new SeekBar(this);bar.setMinHeight(dp(56));bar.setMax(max-min);bar.setProgress(value-min);bar.setContentDescription(label.getText());bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}public void onProgressChanged(SeekBar b,int n,boolean user){int v=min+n;label.setText(title+": "+v+"%");b.setContentDescription(label.getText());if(user)preferences.edit().putInt(key,v).putString("reading_preset","custom").apply();}});body.addView(bar);if("pitch".equals(key)){pitch=bar;pitchLabel=label;}}
    private void updatePitch(){if(pitch==null)return;boolean natural=preferences.getBoolean("natural_pitch",true);pitch.setEnabled(!natural);pitchLabel.setText(natural?tr("Высота голоса: родная","Баландии оҳанг: аслӣ"):tr("Высота голоса: ","Баландии оҳанг: ")+preferences.getInt("pitch",100)+"%");pitch.setContentDescription(pitchLabel.getText());}
}
