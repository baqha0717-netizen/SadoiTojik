package tj.aminjon.sadoi;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.speech.tts.*;
import android.text.InputFilter;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.Locale;

/** Three native tabs; draft, selected tab and scroll survive navigation/recreation. */
public final class MainActivity extends Activity {
    private TextToSpeech tts;private boolean ready,tajik,destroyed,firstResume=true;
    private SharedPreferences preferences;private EditText input;private TextView status;private Button read;
    private LinearLayout content;private ScrollView scroll;private final Button[] tabs=new Button[3];
    private final int interfaceLanguageId=View.generateViewId();
    private final int[] positions=new int[3];private int tab,rate=100,pitch=100;
    private String draft="",statusText="",selectedVoice=LanguagePolicy.FIRDAVS,activeId="";private long utterance;
    private final android.os.Handler handler=new android.os.Handler(android.os.Looper.getMainLooper());
    @Override protected void attachBaseContext(android.content.Context base){super.attachBaseContext(UiLanguage.wrap(base));}
    private String tr(String ru,String tg){return UiLanguage.text(this,ru,tg);}
    private int dp(int n){return ScreenUi.dp(this,n);}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);preferences=getSharedPreferences("sadoi",MODE_PRIVATE);
        if(!preferences.getBoolean("profile_030",false))preferences.edit().putBoolean("profile_030",true).putString("voice",LanguagePolicy.FIRDAVS).putInt("pitch",100).putBoolean("natural_pitch",true).apply();
        // Old paid-edition state is no longer used; an upgrade needs no license.
        getSharedPreferences("paid_license",MODE_PRIVATE).edit().clear().apply();
        UpdateNotice.maybeCheck(this);loadSettings();draft=state==null?preferences.getString("text",CheckVoiceActivity.SAMPLE):state.getString("draft",CheckVoiceActivity.SAMPLE);
        if(state!=null){tab=Math.max(0,Math.min(2,state.getInt("tab",0)));int[] saved=state.getIntArray("positions");if(saved!=null&&saved.length==3)System.arraycopy(saved,0,positions,0,3);}
        statusText=tr("Запуск синтезатора…","Оғози синтезатор…");buildShell();
        DiagnosticLog.event(this,"MAIN_OPEN","configured_default="+DiagnosticLog.systemEngine(this));
        tts=new TextToSpeech(this,result->handler.post(()->{
            if(destroyed||tts==null)return;DiagnosticLog.event(this,"MAIN_INIT","requested_engine="+getPackageName()+" result="+result);
            if(result!=TextToSpeech.SUCCESS){setStatus(tr("Движок не запустился. Откройте диагностику в настройках.","Синтезатор оғоз нашуд. Ташхисро дар танзимот кушоед."));return;}
            tts.setLanguage(new Locale("tg","TJ"));ready=applyVoice();if(read!=null)read.setEnabled(ready);
            setStatus(ready?tr("Готово к чтению","Барои хондан омода аст"):tr("Голос недоступен. Выберите другой во вкладке «Голоса».","Овоз дастнорас аст. Дар «Овозҳо» овози дигарро интихоб кунед."));
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
                public void onStart(String id){update(id,tr("Читаю…","Хонда истодааст…"));}
                public void onDone(String id){update(id,tr("Чтение завершено","Хондан ба охир расид"));}
                public void onError(String id){update(id,tr("Не удалось прочитать текст. Откройте диагностику.","Матн хонда нашуд. Ташхисро кушоед."));}
                public void onError(String id,int code){DiagnosticLog.event(MainActivity.this,"MAIN_PLAYBACK_ERROR","code="+code);onError(id);}
                private void update(String id,String message){handler.post(()->{if(!destroyed&&id.equals(activeId))setStatus(message);});}
            });
        }),getPackageName());
    }
    private void loadSettings(){tajik=UiLanguage.tajik(this);rate=preferences.getInt("rate",100);pitch=preferences.getInt("pitch",100);selectedVoice=LanguagePolicy.selectedVoice(preferences.getString("voice",LanguagePolicy.FIRDAVS));}
    private TextView label(LinearLayout p,String value,int size,boolean heading){TextView t=ScreenUi.text(this,value,size,heading);p.addView(t);return t;}
    private Button action(LinearLayout p,String title,boolean primary,Runnable run){Button b=ScreenUi.button(this,title,primary,run);p.addView(b);return b;}
    private void remember(){if(input!=null)draft=input.getText().toString();if(scroll!=null)positions[tab]=scroll.getScrollY();}
    private void buildShell(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(ScreenUi.BG);
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(dp(20),dp(12),dp(20),dp(8));
        ImageView mark=new ImageView(this);mark.setImageResource(R.drawable.ic_voices);mark.setImageTintList(ColorStateList.valueOf(ScreenUi.MINT));mark.setBackground(ScreenUi.shape(this,0xff203d47,0));mark.setPadding(dp(12),dp(12),dp(12),dp(12));mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams emblem=new LinearLayout.LayoutParams(dp(48),dp(48));emblem.setMarginEnd(dp(14));header.addView(mark,emblem);
        TextView title=ScreenUi.text(this,UiLanguage.choose(this,"Садои тоҷик","Садои тоҷик","SadoiTojik","صدای تاجیک"),25,true);header.addView(title,new LinearLayout.LayoutParams(0,-2,1));root.addView(header);
        scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);content=new LinearLayout(this);content.setOrientation(1);content.setPadding(dp(20),0,dp(20),dp(24));scroll.addView(content);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout nav=new LinearLayout(this);nav.setPadding(dp(6),dp(6),dp(6),dp(6));nav.setBackground(ScreenUi.shape(this,ScreenUi.CARD,ScreenUi.LINE));
        String[] names={tr("Читать","Хондан"),tr("Голоса","Овозҳо"),tr("Настройки","Танзимот")};int[] icons={R.drawable.ic_read,R.drawable.ic_voices,R.drawable.ic_settings};
        for(int i=0;i<3;i++){
            final int next=i;Button b=ScreenUi.button(this,names[i],false,()->selectTab(next));b.setTextSize(14);b.setMinHeight(dp(76));b.setPadding(dp(4),dp(10),dp(4),dp(10));b.setCompoundDrawablesWithIntrinsicBounds(0,icons[i],0,0);b.setCompoundDrawablePadding(dp(5));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(3),0,dp(3),0);nav.addView(b,lp);tabs[i]=b;
        }
        LinearLayout.LayoutParams navigation=new LinearLayout.LayoutParams(-1,-2);navigation.setMargins(dp(16),dp(4),dp(16),dp(12));root.addView(nav,navigation);setContentView(root);ScreenUi.insets(root);render();
    }
    private void selectTab(int next){if(next==tab)return;remember();tab=next;((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(scroll.getWindowToken(),0);render();}
    private void render(){
        input=null;read=null;status=null;content.removeAllViews();
        String[] names={tr("Читать","Хондан"),tr("Голоса","Овозҳо"),tr("Настройки","Танзимот")};
        for(int i=0;i<3;i++){boolean selected=i==tab;tabs[i].setSelected(selected);tabs[i].setTextColor(selected?ScreenUi.MINT:ScreenUi.MUTED);tabs[i].setContentDescription(tr("Вкладка ","Бахши ")+names[i]+(selected?tr(", выбрана",", интихоб шудааст"):""));ScreenUi.navigation(this,tabs[i],selected);}
        if(tab==0)reading();else if(tab==1)voices();else settings();
        final int page=tab;final int position=positions[page];scroll.post(()->{if(!destroyed&&tab==page)scroll.scrollTo(0,position);});
    }
    private void reading(){
        label(content,tr("Читать","Хондан"),26,true);
        LinearLayout box=ScreenUi.card(this,content);
        LinearLayout editorTitle=new LinearLayout(this);editorTitle.setGravity(Gravity.CENTER_VERTICAL);
        TextView title=ScreenUi.text(this,tr("Текст для чтения","Матн барои хондан"),20,true);editorTitle.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        TextView counter=ScreenUi.text(this,draft.length()+" / 3500",13,false);counter.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);editorTitle.addView(counter);box.addView(editorTitle);
        input=new EditText(this);input.setId(View.generateViewId());title.setLabelFor(input.getId());input.setText(draft);input.setHint(tr("Введите текст…","Матнро ворид кунед…"));input.setTextColor(ScreenUi.INK);input.setHintTextColor(ScreenUi.MUTED);input.setTextSize(21);input.setMinLines(5);input.setGravity(Gravity.TOP);input.setPadding(dp(16),dp(16),dp(16),dp(16));input.setBackground(ScreenUi.shape(this,ScreenUi.BG,ScreenUi.LINE));
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(3500)});input.setSaveEnabled(false);input.setContentDescription(tr("Текст для чтения, до 3500 знаков","Матн барои хондан, то 3500 аломат"));
        input.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){counter.setText(s.length()+" / 3500");}public void afterTextChanged(android.text.Editable s){}});box.addView(input,new LinearLayout.LayoutParams(-1,-2));
        read=action(box,tr("Читать текст","Матнро хондан"),true,()->speak(input.getText().toString(),false));decorate(read,R.drawable.ic_play,true);read.setEnabled(ready);
        decorate(action(box,tr("Остановить чтение","Қатъи хондан"),false,this::stop),R.drawable.ic_stop,false);
        status=label(box,statusText,16,false);status.setGravity(Gravity.CENTER);status.setTextColor(ScreenUi.MUTED);
        LinearLayout tools=ScreenUi.card(this,content);ScreenUi.section(this,tools,"+",tr("Другие способы чтения","Роҳҳои дигари хондан"));
        tools.addView(ScreenUi.row(this,tr("По символам","Аломат ба аломат"),tr("Буквы, цифры и знаки по порядку","Ҳарфҳо, рақамҳо ва аломатҳо бо тартиб"),R.drawable.ic_letters,()->speak(input.getText().toString(),true)));
        tools.addView(ScreenUi.row(this,tr("Примеры для проверки","Намунаҳо барои санҷиш"),tr("Время, числа, знаки и эмодзи","Вақт, рақамҳо, аломатҳо ва эмоҷи"),R.drawable.ic_book,this::samples));
    }
    private void voices(){
        label(content,tr("Голоса","Овозҳо"),26,true);
        LinearLayout card=ScreenUi.card(this,content);ScreenUi.section(this,card,"01",tr("Выбор голоса","Интихоби овоз"));
        RadioGroup group=new RadioGroup(this);group.setOrientation(1);
        for(String model:LanguagePolicy.MODELS){String name="tg-TJ-"+model;RadioButton b=new RadioButton(this);b.setId(View.generateViewId());b.setTag(name);b.setText(UiLanguage.voice(this,name));ScreenUi.radio(this,b);group.addView(b);if(name.equals(selectedVoice))group.check(b.getId());}
        group.setOnCheckedChangeListener((g,id)->{View b=g.findViewById(id);if(b==null)return;selectedVoice=LanguagePolicy.selectedVoice((String)b.getTag());preferences.edit().putString("voice",selectedVoice).apply();stop();if(tts!=null)ready=applyVoice();DiagnosticLog.event(this,"VOICE_SETTING","voice="+selectedVoice);});card.addView(group);
        decorate(action(card,tr("Прослушать голос","Гӯш кардани овоз"),true,()->speak(CheckVoiceActivity.SAMPLE,false,true)),R.drawable.ic_play,true);
        decorate(action(card,tr("Остановить пример","Қатъи намуна"),false,this::stop),R.drawable.ic_stop,false);
        LinearLayout behavior=ScreenUi.card(this,content);ScreenUi.section(this,behavior,"02",tr("В других приложениях","Дар барномаҳои дигар"));
        behavior.addView(ScreenUi.toggle(this,tr("Использовать выбранный голос","Истифодаи овози интихобшуда"),preferences.getBoolean("follow_app_voice",true),(b,on)->preferences.edit().putBoolean("follow_app_voice",on).apply()));
        label(behavior,tr("Включено — применяется ваш выбор на этом экране. Выключено — голос выбирает экранный диктор или другое приложение.","Фаъол — овози дар ин саҳифа интихобшуда истифода мешавад. Хомӯш — овозро хонандаи экран ё барномаи дигар интихоб мекунад."),17,false);
    }
    private void settings(){
        label(content,tr("Настройки","Танзимот"),26,true);
        LinearLayout speech=ScreenUi.card(this,content);ScreenUi.section(this,speech,"01",tr("Звук и чтение","Садо ва хондан"));
        speech.addView(ScreenUi.row(this,tr("Речь и произношение","Нутқ ва талаффуз"),tr("Громкость, скорость, символы и телефоны","Баландии садо, суръат, аломатҳо ва телефонҳо"),R.drawable.ic_tune,()->open(SpeechSettingsActivity.class)));
        speech.addView(ScreenUi.row(this,tr("Паузы и обработка","Таваққуфҳо ва коркард"),tr("Режимы чтения, тембр и обработка","Режимҳои хондан ва садо"),R.drawable.ic_voices,()->open(ReadingSettingsActivity.class)));
        LinearLayout appearance=ScreenUi.card(this,content);ScreenUi.section(this,appearance,"02",tr("Интерфейс","Намуди барнома"));
        Button language=ScreenUi.row(this,UiLanguage.choose(this,"Язык интерфейса: ","Забони барнома: ","Interface language: ","زبان رابط: ")+UiLanguage.selectedLabel(this),UiLanguage.choose(this,"Автоматически по языку телефона или вручную","Мувофиқи забони телефон ё дастӣ","Follow the phone language or choose manually","مطابق زبان تلفن یا انتخاب دستی"),R.drawable.ic_globe,this::switchInterfaceLanguage);language.setId(interfaceLanguageId);appearance.addView(language);
        LinearLayout data=ScreenUi.card(this,content);ScreenUi.section(this,data,"03",tr("Словарь и данные","Луғат ва маълумот"));
        data.addView(ScreenUi.row(this,tr("Встроенные словари","Луғатҳои дохилӣ"),tr("Проверить, прослушать и исправить добавленные названия","Санҷиш, гӯш кардан ва ислоҳи номҳои иловашуда"),R.drawable.ic_book,()->open(BuiltinDictionaryActivity.class)));
        data.addView(ScreenUi.row(this,tr("Наборы словарей произношения","Маҷмуаҳои луғати талаффуз"),tr("Общие наборы и правила для отдельных голосов","Маҷмуаҳои умумӣ ва қоидаҳои овозҳои алоҳида"),R.drawable.ic_book,()->open(PronunciationActivity.class)));
        data.addView(ScreenUi.row(this,tr("Импорт и резервная копия","Воридкунӣ ва нусхаи эҳтиётӣ"),tr("Импорт, экспорт и восстановление","Воридкунӣ, содирот ва барқароркунӣ"),R.drawable.ic_data,()->open(TransferActivity.class)));
        LinearLayout connection=ScreenUi.card(this,content);ScreenUi.section(this,connection,"04",tr("Подключение","Пайвастшавӣ"));
        connection.addView(ScreenUi.row(this,tr("Синтез речи Android","Синтези нутқи Android"),tr("Выбрать движок в системе","Интихоби синтезатор дар система"),R.drawable.ic_connect,this::systemSettings));
        LinearLayout diagnostics=ScreenUi.card(this,content);ScreenUi.section(this,diagnostics,"05",tr("Диагностика","Ташхис"));
        diagnostics.addView(ScreenUi.row(this,tr("Проверка подключения","Санҷиши пайвастшавӣ"),tr("Проверить звук и получить отчёт","Санҷиши садо ва гирифтани ҳисобот"),R.drawable.ic_check,()->open(DiagnosticsActivity.class)));
        diagnostics.addView(ScreenUi.row(this,tr("Последняя ошибка движка","Хатои охирини синтезатор"),tr("Просмотр и копирование ошибки","Дидан ва нусхабардории хато"),R.drawable.ic_error,()->open(EngineErrorActivity.class)));
        diagnostics.addView(ScreenUi.row(this,tr("Диагностический журнал","Журнали ташхисӣ"),tr("Запись, сохранение и отправка","Сабт, нигоҳдорӣ ва фиристодан"),R.drawable.ic_journal,()->{remember();stop();JournalDialog.show(this);}));
        LinearLayout info=ScreenUi.card(this,content);ScreenUi.section(this,info,"06",tr("Помощь и приложение","Кӯмак ва барнома"));
        info.addView(ScreenUi.row(this,tr("Справка","Роҳнамо"),tr("Android, Jieshuo и TalkBack","Android, Jieshuo ва TalkBack"),R.drawable.ic_book,()->information("help")));
        info.addView(ScreenUi.row(this,tr("Конфиденциальность","Махфият"),tr("Как хранятся ваши данные","Маълумоти шумо чӣ гуна нигоҳ дошта мешавад"),R.drawable.ic_privacy,()->information("privacy")));
        info.addView(ScreenUi.row(this,tr("О приложении и авторе","Дар бораи барнома ва муаллиф"),"Аминджон Раджабов",R.drawable.ic_info,this::about));
        info.addView(ScreenUi.row(this,UiLanguage.choose(this,"Обновления GitHub","Навсозиҳои GitHub","GitHub updates","به‌روزرسانی‌های GitHub"),UiLanguage.choose(this,"Проверить и скачать новую версию","Санҷиш ва боргирии нусхаи нав","Check and download a new version","بررسی و دانلود نسخهٔ جدید"),R.drawable.ic_data,()->open(UpdateActivity.class)));
        info.addView(ScreenUi.row(this,tr("Поддержать проект","Дастгирии лоиҳа"),tr("Добровольный донат через Alif","Донати ихтиёрӣ тавассути Alif"),R.drawable.ic_heart,()->open(DonationActivity.class)));
        label(content,tr("Версия ","Нусхаи ")+AppVersion.NAME,14,false).setGravity(Gravity.CENTER);
    }
    private void switchInterfaceLanguage(){
        String[] options=UiLanguage.options(this);int selected=0;
        for(int i=0;i<UiLanguage.MODES.length;i++)if(UiLanguage.MODES[i].equals(UiLanguage.mode(this)))selected=i;
        new AlertDialog.Builder(this).setTitle(UiLanguage.choose(this,"Язык интерфейса","Забони барнома","Interface language","زبان رابط"))
            .setSingleChoiceItems(options,selected,(dialog,which)->{
                remember();preferences.edit().putString(UiLanguage.KEY,UiLanguage.MODES[which]).apply();dialog.dismiss();recreate();
            }).setNegativeButton(tr("Отмена","Бекор кардан"),null).show();
    }
    private void samples(){
        String[] names={tr("Таджикский голос","Овози тоҷикӣ"),tr("Знаки пунктуации","Аломатҳои китобат"),tr("Смешанный текст","Матни омехта"),tr("Эмодзи и смайлики","Эмоҷи ва шаклакҳо"),tr("Время и числа","Вақт ва рақамҳо"),tr("Таджикские буквы","Ҳарфҳои тоҷикӣ")};
        String[] values={CheckVoiceActivity.SAMPLE,"!? . , : ; ( ) [ ] { } @ # % + =","Салом! Как дела? Ман хубам. Сегодня хорошая погода. Тоҷикистон хонаи мост.","😀 😊 😂 😢 😡 😍 😱 ❤️ 👍🏽 🇹🇯 :-) :-( ;-)","Соат 16:56. 12,5 фоиз. 25км. ҶТ.","Қалам. Ғазал. Ҳаво. Ҷаҳон. Рӯз. Тоҷикӣ."};
        new AlertDialog.Builder(this).setTitle(tr("Выберите пример","Намунаро интихоб кунед")).setItems(names,(d,n)->{remember();draft=values[n];tab=0;positions[0]=0;render();speak(draft,false);}).setNegativeButton(tr("Закрыть","Пӯшидан"),null).show();
    }
    private void open(Class<?> target){remember();stop();startActivity(new Intent(this,target));}
    private void information(String topic){remember();stop();startActivity(new Intent(this,InformationActivity.class).putExtra("topic",topic));}
    private void systemSettings(){remember();stop();try{startActivity(new Intent("com.android.settings.TTS_SETTINGS"));}catch(RuntimeException e){try{startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS));}catch(RuntimeException ignored){Toast.makeText(this,tr("Откройте настройки синтеза речи вручную","Танзимоти нутқро дастӣ кушоед"),Toast.LENGTH_LONG).show();}}}
    private void stop(){activeId="";if(tts!=null)tts.stop();setStatus(tr("Чтение остановлено","Хондан қатъ шуд"));}
    private boolean applyVoice(){if(tts==null||tts.getVoices()==null)return false;for(Voice v:tts.getVoices())if(selectedVoice.equals(v.getName())){int result=tts.setVoice(v);DiagnosticLog.event(this,"MAIN_VOICE","voice="+selectedVoice+" result="+result);return result==TextToSpeech.SUCCESS;}return false;}
    private void speak(String text,boolean spell){speak(text,spell,false);}
    private void speak(String text,boolean spell,boolean voicePreview){
        if(!ready||tts==null){Toast.makeText(this,tr("Синтезатор ещё не готов","Синтезатор ҳоло омода нест"),Toast.LENGTH_SHORT).show();return;}
        if(text.isEmpty()||(!spell&&text.trim().isEmpty())){setStatus(tr("Сначала введите текст","Аввал матнро ворид кунед"));return;}
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(scroll.getWindowToken(),0);
        rate=preferences.getInt("rate",100);pitch=preferences.getInt("pitch",100);tts.stop();if(!applyVoice()){setStatus(tr("Голос недоступен","Овоз дастнорас аст"));return;}
        tts.setSpeechRate(rate/100f);tts.setPitch(pitch/100f);activeId="sample-"+(++utterance);
        Bundle params=new Bundle();params.putString(DiagnosticLog.NONCE,java.util.UUID.randomUUID().toString());params.putBoolean(DiagnosticLog.PACKAGE+":spell",spell);if(voicePreview)params.putInt(DiagnosticLog.PACKAGE+":reading_language",BilingualText.TAJIK);
        int result=tts.speak(text,TextToSpeech.QUEUE_FLUSH,params,activeId);DiagnosticLog.event(this,"MAIN_SPEAK_QUEUED","result="+result+" voice="+selectedVoice+" chars="+text.length());
        if(result==TextToSpeech.ERROR)setStatus(tr("Не удалось начать чтение. Откройте диагностику.","Хондан оғоз нашуд. Ташхисро кушоед."));
    }
    private void setStatus(String value){statusText=value;if(status!=null)status.setText(value);}
    private void decorate(Button button,int icon,boolean primary){
        android.graphics.drawable.Drawable d=getDrawable(icon).mutate();d.setTint(primary?ScreenUi.BG:ScreenUi.MINT);d.setBounds(0,0,dp(24),dp(24));button.setCompoundDrawablesRelative(d,null,null,null);button.setCompoundDrawablePadding(dp(12));
    }
    private void about(){new AlertDialog.Builder(this).setTitle(tr("О приложении","Дар бораи барнома")).setMessage(
        UiLanguage.choose(this,"Садои тоҷик","Садои тоҷик","SadoiTojik","صدای تاجیک")+"\n"+tr("Версия ","Нусхаи ")+AppVersion.NAME+"\n\n"+
        UiLanguage.choose(this,"Автор приложения: Аминджон Раджабов.","Муаллифи барнома: Аминджон Раджабов.","App author: Aminjon Rajabov.","سازندهٔ برنامه: امین‌جان رجب‌اف."))
        .setPositiveButton(tr("Закрыть","Пӯшидан"),null).show();}
    @Override protected void onSaveInstanceState(Bundle out){remember();out.putString("draft",draft);out.putInt("tab",tab);out.putIntArray("positions",positions);super.onSaveInstanceState(out);}
    @Override protected void onPause(){remember();preferences.edit().putString("text",draft).apply();super.onPause();}
    @Override protected void onResume(){super.onResume();if(firstResume){firstResume=false;return;}remember();loadSettings();buildShell();}
    @Override public void onBackPressed(){if(tab!=0){selectTab(0);return;}super.onBackPressed();}
    @Override protected void onDestroy(){destroyed=true;handler.removeCallbacksAndMessages(null);if(tts!=null){tts.stop();tts.shutdown();}super.onDestroy();}
}
