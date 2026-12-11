package tj.aminjon.sadoi;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.speech.tts.*;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
import android.text.InputFilter;
import java.util.*;

/** Accessible editor for private, optional Tajik pronunciation substitutions. */
public final class PronunciationActivity extends Activity {
    private static final int BG=0xff0b1422,INK=0xfff5f8fc,MINT=0xff7ee4cf;
    private boolean tajik,ready,destroyed;private TextToSpeech tts;private ScrollView scroll;
    private SharedPreferences preferences;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private String groupId=PronunciationCatalog.DEFAULT_ID,query="";private int listPage;
    @Override protected void attachBaseContext(android.content.Context base){super.attachBaseContext(UiLanguage.wrap(base));}
    private String tr(String ru,String tg){return UiLanguage.text(this,ru,tg);}
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);preferences=getSharedPreferences("sadoi",MODE_PRIVATE);tajik=UiLanguage.tajik(this);groupId=state==null?preferences.getString("dictionary_active_group",PronunciationCatalog.DEFAULT_ID):state.getString("group",PronunciationCatalog.DEFAULT_ID);if(state!=null){query=state.getString("query","");listPage=state.getInt("listPage",0);}render(-2);
        tts=new TextToSpeech(this,status->handler.post(()->{
            if(destroyed||tts==null)return;
            if(status==TextToSpeech.SUCCESS){tts.setLanguage(new Locale("tg","TJ"));ready=true;}
        }),getPackageName());
    }
    private TextView label(String value,int size,boolean heading){TextView v=new TextView(this);v.setText(value);v.setTextSize(size);v.setTextColor(INK);v.setPadding(0,dp(10),0,dp(10));v.setAccessibilityHeading(heading);return v;}
    private Button button(String value,Runnable action){Button b=new Button(this);b.setText(value);b.setTextSize(18);b.setAllCaps(false);b.setMinHeight(dp(56));b.setTextColor(BG);b.setBackgroundTintList(ColorStateList.valueOf(MINT));b.setOnClickListener(v->action.run());return b;}
    private void render(int focusIndex){
        int oldY=scroll==null?0:scroll.getScrollY();
        scroll=new ScrollView(this);scroll.setBackgroundColor(BG);LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(20),dp(12),dp(20),dp(24));scroll.addView(body);setContentView(scroll);
        scroll.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});scroll.requestApplyInsets();
        body.addView(label(tr("Словарь произношения","Луғати талаффуз"),26,true));body.addView(button(tr("Назад","Бозгашт"),this::finish));
        body.addView(label(tr("Укажите слово или фразу и то, как их произнести по-таджикски. Заменяются целые слова и фразы без учёта регистра. Текст документа останется прежним. Правила не применяются при чтении по символам.","Калима ё ибора ва тарзи талаффузи тоҷикии онро нависед. Калима ё ибора пурра иваз мешавад; ҳарфи хурду калон фарқ надорад. Матни ҳуҷҷат тағйир намеёбад. Ҳангоми хондани аломат ба аломат қоидаҳо истифода намешаванд."),17,false));
        body.addView(button(tr("Встроенные словари — проверить и исправить","Луғатҳои дохилӣ — санҷиш ва ислоҳ"),()->startActivity(new Intent(this,BuiltinDictionaryActivity.class))));
        try{collectionControls(body);if(PronunciationStore.catalog(this).find(groupId)==null)return;}catch(RuntimeException e){body.addView(label(tr("Не удалось прочитать словарь. Данные сохранены; восстановите резервную копию.","Луғат хонда нашуд. Маълумот нигоҳ дошта шуд; нусхаи эҳтиётиро барқарор кунед."),18,false));return;}
        Switch enabled=new Switch(this);enabled.setText(tr("Использовать словарь","Истифодаи луғат"));enabled.setTextSize(18);enabled.setTextColor(INK);enabled.setMinHeight(dp(56));enabled.setChecked(preferences.getBoolean("dictionary_enabled",true));enabled.setOnCheckedChangeListener((b,on)->preferences.edit().putBoolean("dictionary_enabled",on).apply());body.addView(enabled);
        body.addView(button(tr("Остановить прослушивание","Қатъи гӯшкунӣ"),()->{if(tts!=null)tts.stop();}));
        body.addView(button(tr("Импорт, экспорт и резервная копия","Воридкунӣ, содирот ва нусхаи эҳтиётӣ"),()->{if(tts!=null)tts.stop();startActivity(new Intent(this,TransferActivity.class).putExtra("group_id",groupId));}));
        Button add=button(tr("Добавить слово или фразу","Илова кардани калима ё ибора"),()->edit(null));body.addView(add);
        List<PronunciationRules.Rule> entries=PronunciationStore.entries(this,groupId);body.addView(label(tr("Правил: ","Қоидаҳо: ")+entries.size()+" / "+PronunciationRules.MAX_RULES,17,false));
        View focus=add;
        List<PronunciationRules.Rule> filtered=new ArrayList<>();String find=PronunciationRules.key(query);for(PronunciationRules.Rule r:entries)if(find.isEmpty()||r.source.toLowerCase(Locale.ROOT).contains(find)||r.replacement.toLowerCase(Locale.ROOT).contains(find))filtered.add(r);
        int pages=Math.max(1,(filtered.size()+24)/25);listPage=Math.max(0,Math.min(pages-1,listPage));body.addView(label(tr("Найдено: ","Ёфт шуд: ")+filtered.size()+tr(". Страница ",". Саҳифаи ")+(listPage+1)+" / "+pages,17,false));
        body.addView(button(tr("Найти слово или фразу","Ҷустуҷӯи калима ё ибора"),()->{EditText input=field(query,120);new AlertDialog.Builder(this).setTitle(tr("Поиск в наборе","Ҷустуҷӯ дар маҷмуа")).setView(input).setNegativeButton(tr("Отмена","Бекор кардан"),null).setNeutralButton(tr("Показать все","Ҳамаро нишон додан"),(d,w)->{query="";listPage=0;render(-1);}).setPositiveButton(tr("Найти","Ҷустуҷӯ"),(d,w)->{query=input.getText().toString();listPage=0;render(-1);}).show();}));
        if(listPage>0)body.addView(button(tr("Предыдущая страница","Саҳифаи пешина"),()->{listPage--;render(-1);}));if(listPage+1<pages)body.addView(button(tr("Следующая страница","Саҳифаи оянда"),()->{listPage++;render(-1);}));
        for(int i=listPage*25;i<Math.min(filtered.size(),(listPage+1)*25);i++){
            final PronunciationRules.Rule rule=filtered.get(i);final int position=i;
            TextView title=label(rule.source+" → "+rule.replacement,20,true);title.setId(View.generateViewId());body.addView(title);if(i==focusIndex)focus=title;
            CheckBox on=new CheckBox(this);on.setText(tr("Правило включено","Қоида фаъол аст"));on.setTextColor(INK);on.setTextSize(18);on.setMinHeight(dp(56));on.setChecked(rule.enabled);on.setOnCheckedChangeListener((view,checked)->{
                List<PronunciationRules.Rule> list=PronunciationStore.entries(this,groupId);for(int j=0;j<list.size();j++)if(PronunciationRules.key(list.get(j).source).equals(PronunciationRules.key(rule.source)))list.set(j,new PronunciationRules.Rule(rule.source,rule.replacement,checked));PronunciationStore.save(this,groupId,list);
            });body.addView(on);
            body.addView(button(tr("Прослушать: ","Гӯш кардан: ")+rule.source,()->preview(rule.replacement)));
            body.addView(button(tr("Изменить: ","Тағйир додан: ")+rule.source,()->edit(rule)));
            body.addView(button(tr("Удалить: ","Нест кардан: ")+rule.source,()->new AlertDialog.Builder(this).setTitle(tr("Удалить правило?","Қоидаро нест кардан? ")).setMessage(rule.source).setNegativeButton(tr("Отмена","Бекор кардан"),null).setPositiveButton(tr("Удалить","Нест кардан"),(d,w)->{
                List<PronunciationRules.Rule> list=PronunciationStore.entries(this,groupId);list.removeIf(item->PronunciationRules.key(item.source).equals(PronunciationRules.key(rule.source)));PronunciationStore.save(this,groupId,list);render(Math.min(position,list.size()-1));
            }).show()));
        }
        if(entries.isEmpty())body.addView(label(tr("Словарь пока пуст. Добавьте первое исправление произношения.","Луғат ҳоло холӣ аст. Аввалин ислоҳи талаффузро илова кунед."),18,false));
        if(focusIndex!=-2){final View target=focus;scroll.post(()->{scroll.scrollTo(0,oldY);target.performAccessibilityAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS,null);});}
    }
    private String scope(String voice){if(LanguagePolicy.NEURAL.equals(voice))return tr("Удалённый пробный голос — набор выключен","Овози озмоишӣ нест шуд — маҷмуа хомӯш аст");return PronunciationCatalog.ALL.equals(voice)?tr("Все голоса","Ҳамаи овозҳо"):UiLanguage.voice(this,voice);}
    private String groupName(PronunciationCatalog.Group g){return PronunciationCatalog.DEFAULT_ID.equals(g.id)&&"Мой словарь".equals(g.name)?tr("Мой словарь","Луғати ман"):g.name;}
    private void collectionControls(LinearLayout body){
        PronunciationCatalog catalog=PronunciationStore.catalog(this);if(catalog.find(groupId)==null)groupId=catalog.groups.isEmpty()?"":catalog.groups.get(0).id;preferences.edit().putString("dictionary_active_group",groupId).apply();
        body.addView(label(tr("До 32 наборов, всего до 10 000 правил. Правила для конкретного голоса важнее общих; затем действует порядок наборов.","То 32 маҷмуа ва ҳамагӣ то 10 000 қоида. Қоидаи овози муайян аз умумӣ бартарӣ дорад; баъд тартиби маҷмуаҳо амал мекунад."),17,false));
        body.addView(button(tr("Выбрать набор","Интихоби маҷмуа"),()->{List<PronunciationCatalog.Group> list=PronunciationStore.catalog(this).groups;String[] names=new String[list.size()];for(int i=0;i<names.length;i++){PronunciationCatalog.Group g=list.get(i);names[i]=groupName(g)+". "+scope(g.voice)+". "+(g.enabled?tr("Включён","Фаъол"):tr("Выключен","Хомӯш"));}new AlertDialog.Builder(this).setTitle(tr("Наборы словарей","Маҷмуаҳои луғат")).setItems(names,(d,n)->{groupId=list.get(n).id;query="";listPage=0;render(-1);}).show();}));
        body.addView(button(tr("Создать набор","Сохтани маҷмуа"),()->editGroup(null)));
        PronunciationCatalog.Group g=catalog.find(groupId);if(g==null){body.addView(button(tr("Импорт наборов","Ворид кардани маҷмуаҳо"),()->startActivity(new Intent(this,TransferActivity.class))));return;}
        body.addView(label(groupName(g)+" — "+scope(g.voice),20,true));
        Switch on=new Switch(this);on.setText(tr("Набор включён","Маҷмуа фаъол аст"));on.setTextColor(INK);on.setTextSize(18);on.setMinHeight(dp(56));on.setChecked(g.enabled);if(LanguagePolicy.NEURAL.equals(g.voice))on.setEnabled(false);on.setOnCheckedChangeListener((b,value)->{PronunciationCatalog c=PronunciationStore.catalog(this);PronunciationCatalog.Group now=c.find(groupId);if(now!=null)PronunciationStore.saveCatalog(this,c.put(new PronunciationCatalog.Group(now.id,now.name,now.voice,value,now.entries)));});body.addView(on);
        body.addView(button(tr("Название и назначение набора","Ном ва таъиноти маҷмуа"),()->editGroup(PronunciationStore.catalog(this).find(groupId))));
        body.addView(button(tr("Повысить приоритет набора","Баланд кардани бартарии маҷмуа"),()->{List<PronunciationCatalog.Group> groups=new ArrayList<>(PronunciationStore.catalog(this).groups);for(int i=1;i<groups.size();i++)if(groups.get(i).id.equals(groupId)){Collections.swap(groups,i,i-1);PronunciationStore.saveCatalog(this,new PronunciationCatalog(groups));Toast.makeText(this,tr("Набор перемещён выше","Маҷмуа болотар гузошта шуд"),Toast.LENGTH_SHORT).show();return;}}));
        body.addView(button(tr("Удалить набор","Нест кардани маҷмуа"),()->new AlertDialog.Builder(this).setTitle(tr("Удалить набор со всеми правилами?","Маҷмуа бо ҳамаи қоидаҳо нест шавад? ")).setMessage(groupName(g)).setNegativeButton(tr("Отмена","Бекор кардан"),null).setPositiveButton(tr("Удалить","Нест кардан"),(d,w)->{PronunciationStore.saveCatalog(this,PronunciationStore.catalog(this).remove(groupId));query="";listPage=0;render(-1);}).show()));
    }
    private void editGroup(PronunciationCatalog.Group original){
        if(original==null&&PronunciationStore.catalog(this).groups.size()>=32){Toast.makeText(this,tr("Достигнут предел 32 набора","Ҳадди 32 маҷмуа расид"),Toast.LENGTH_LONG).show();return;}
        LinearLayout form=new LinearLayout(this);form.setOrientation(1);form.setPadding(dp(20),dp(10),dp(20),dp(10));TextView caption=label(tr("Название набора","Номи маҷмуа"),18,false);EditText name=field(original==null?"":original.name,80);name.setId(View.generateViewId());caption.setLabelFor(name.getId());form.addView(caption);form.addView(name);
        RadioGroup voices=new RadioGroup(this);List<String> values=new ArrayList<>();values.add(PronunciationCatalog.ALL);if(original!=null&&LanguagePolicy.NEURAL.equals(original.voice))values.add(LanguagePolicy.NEURAL);for(String model:LanguagePolicy.MODELS)values.add("tg-TJ-"+model);for(String value:values){RadioButton b=new RadioButton(this);b.setId(View.generateViewId());b.setTag(value);b.setText(scope(value));b.setTextColor(INK);b.setMinHeight(dp(56));voices.addView(b);if(value.equals(original==null?PronunciationCatalog.ALL:original.voice))voices.check(b.getId());}form.addView(voices);ScrollView wrapper=new ScrollView(this);wrapper.addView(form);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(tr("Набор словаря","Маҷмуаи луғат")).setView(wrapper).setNegativeButton(tr("Отмена","Бекор кардан"),null).setPositiveButton(tr("Сохранить","Нигоҳ доштан"),null).create();dialog.setOnShowListener(d->dialog.getButton(-1).setOnClickListener(v->{try{View selected=voices.findViewById(voices.getCheckedRadioButtonId());String id=original==null?UUID.randomUUID().toString():original.id;PronunciationCatalog c=PronunciationStore.catalog(this);PronunciationCatalog.Group fresh=original==null?null:c.find(id);PronunciationStore.saveCatalog(this,c.put(new PronunciationCatalog.Group(id,name.getText().toString(),(String)selected.getTag(),fresh==null||fresh.enabled,fresh==null?Collections.emptyList():fresh.entries)));groupId=id;query="";listPage=0;dialog.dismiss();render(-1);}catch(IllegalArgumentException e){name.setError(tr("Укажите название до 80 символов","Номро то 80 аломат нависед"));}}));dialog.show();
    }
    @Override protected void onSaveInstanceState(Bundle out){out.putString("group",groupId);out.putString("query",query);out.putInt("listPage",listPage);super.onSaveInstanceState(out);}
    private EditText field(String value,int limit){EditText e=new EditText(this);e.setText(value);e.setTextColor(INK);e.setTextSize(20);e.setMinHeight(dp(56));e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(limit)});e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);return e;}
    private void edit(PronunciationRules.Rule original){
        if(original==null&&PronunciationStore.catalog(this).size()>=PronunciationRules.MAX_RULES){Toast.makeText(this,tr("Достигнут предел в 10 000 правил","Ҳадди 10 000 қоида расид"),Toast.LENGTH_LONG).show();return;}
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);form.setPadding(dp(20),dp(8),dp(20),dp(8));form.setBackgroundColor(BG);
        TextView sourceLabel=label(tr("Как написано в тексте","Дар матн чӣ навишта шудааст"),18,false);EditText source=field(original==null?"":original.source,120);source.setId(View.generateViewId());sourceLabel.setLabelFor(source.getId());form.addView(sourceLabel);form.addView(source);
        TextView replacementLabel=label(tr("Как произнести — обычными таджикскими буквами","Чӣ гуна талаффуз шавад — бо ҳарфҳои тоҷикӣ"),18,false);EditText replacement=field(original==null?"":original.replacement,300);replacement.setId(View.generateViewId());replacementLabel.setLabelFor(replacement.getId());form.addView(replacementLabel);form.addView(replacement);
        ScrollView container=new ScrollView(this);container.addView(form);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(tr("Правило произношения","Қоидаи талаффуз")).setView(container).setNegativeButton(tr("Отмена","Бекор кардан"),null).setNeutralButton(tr("Прослушать","Гӯш кардан"),null).setPositiveButton(tr("Сохранить","Нигоҳ доштан"),null).create();
        dialog.setOnShowListener(d->{
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->preview(replacement.getText().toString()));
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
                try{
                    PronunciationRules.Rule rule=new PronunciationRules.Rule(source.getText().toString(),replacement.getText().toString(),original==null||original.enabled);
                    List<PronunciationRules.Rule> list=PronunciationStore.entries(this,groupId);int position=list.size();
                    if(original!=null)for(int i=0;i<list.size();i++)if(PronunciationRules.key(list.get(i).source).equals(PronunciationRules.key(original.source))){position=i;list.remove(i);break;}
                    list.add(Math.min(position,list.size()),rule);PronunciationStore.save(this,groupId,list);dialog.dismiss();render(position);
                }catch(IllegalArgumentException e){String message="duplicate".equals(e.getMessage())?tr("Такое слово или фраза уже есть","Ин калима ё ибора аллакай ҳаст"):tr("Заполните оба поля. В исходном слове должна быть хотя бы одна буква.","Ҳар ду майдонро пур кунед. Дар калимаи аслӣ ҳадди ақал як ҳарф лозим аст.");EditText invalid="replacement".equals(e.getMessage())?replacement:source;invalid.setError(message);invalid.requestFocus();}
            });
        });dialog.show();
    }
    private void preview(String text){
        if(!ready||tts==null){Toast.makeText(this,tr("Голос ещё готовится","Овоз ҳоло омода мешавад"),Toast.LENGTH_SHORT).show();return;}
        if(PronunciationRules.clean(text).isEmpty())return;
        String selected=LanguagePolicy.selectedVoice(preferences.getString("voice",LanguagePolicy.FIRDAVS));Set<Voice> voices=tts.getVoices();if(voices!=null)for(Voice voice:voices)if(selected.equals(voice.getName()))tts.setVoice(voice);
        tts.setSpeechRate(preferences.getInt("rate",100)/100f);tts.setPitch(preferences.getInt("pitch",100)/100f);
        Bundle params=new Bundle();params.putInt(DiagnosticLog.PACKAGE+":reading_language",BilingualText.TAJIK);params.putBoolean(DiagnosticLog.PACKAGE+":skip_dictionary",true);
        tts.speak(text,TextToSpeech.QUEUE_FLUSH,params,"dictionary-preview");
    }
    @Override protected void onResume(){super.onResume();if(preferences!=null)render(-2);}
    @Override protected void onDestroy(){destroyed=true;handler.removeCallbacksAndMessages(null);if(tts!=null){tts.stop();tts.shutdown();}super.onDestroy();}
}
