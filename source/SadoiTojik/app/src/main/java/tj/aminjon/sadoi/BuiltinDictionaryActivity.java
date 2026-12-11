package tj.aminjon.sadoi;

import android.app.AlertDialog;
import android.os.*;
import android.speech.tts.*;
import android.text.InputFilter;
import android.view.View;
import android.widget.*;
import java.util.*;

/** Readable built-in names with local, reversible pronunciation edits. */
public final class BuiltinDictionaryActivity extends SimpleActivity {
 private String category="",query="";private int index;private boolean changedOnly,ready,destroyed;
 private AlertDialog editorDialog;private EditText editorInput;private String editorId,focusId;
 private TextToSpeech tts;private final Handler handler=new Handler(Looper.getMainLooper());
 @Override public void onCreate(Bundle state){super.onCreate(state);if(state!=null){category=state.getString("category","");query=state.getString("query","");index=state.getInt("index",0);changedOnly=state.getBoolean("changed",false);}render();tts=new TextToSpeech(this,status->handler.post(()->{if(!destroyed&&tts!=null&&status==TextToSpeech.SUCCESS){tts.setLanguage(new Locale("tg","TJ"));ready=true;}}),getPackageName());if(state!=null){String id=state.getString("editor_id","");for(BuiltinDictionary.Entry e:BuiltinDictionary.entries())if(e.id.equals(id)){edit(e,state.getString("draft",""));break;}}}
 private String name(String c){switch(c){case "symbols":return tr("Символы и пробелы","Аломатҳо ва фосилаҳо");case "letters":return tr("Названия букв","Номи ҳарфҳо");case "emoji":return tr("Эмодзи и смайлики","Эмоҷи ва шаклакҳо");case "units":return tr("Единицы измерения","Воҳидҳои ченак");case "abbreviations":return tr("Сокращения","Ихтисораҳо");case "months":return tr("Месяцы в датах","Моҳҳо дар санаҳо");case "days":return tr("Дни в датах","Рӯзҳо дар санаҳо");default:return tr("Все разделы","Ҳамаи бахшҳо");}}
 private void render(){
  page(tr("Встроенные словари","Луғатҳои дохилӣ"));
  label(tr("Здесь можно проверить и исправить названия, добавленные в приложение. Исправления действуют для всех трёх голосов только на вашем телефоне. Это ваши варианты чтения, а не оценка правильности языка.","Дар ин ҷо номҳои ба барнома иловашударо санҷида, ислоҳ карда метавонед. Ислоҳҳо барои ҳар се овоз танҳо дар телефони шумо амал мекунанд. Инҳо тарзи хондани шумо ҳастанд, на баҳодиҳӣ ба дурустии забон."),false);
  label(tr("Для обычных слов используйте «Наборы словарей произношения». Названия букв меняются при чтении по буквам, месяцы и дни — в датах. Настройки чтения символов и игнорирования эмодзи сохраняют действие. Схожие варианты с одним названием показаны одной записью.","Барои калимаҳои одӣ «Маҷмуаҳои луғати талаффуз»-ро истифода баред. Номи ҳарфҳо ҳангоми ҳарф ба ҳарф хондан, моҳу рӯзҳо дар санаҳо иваз мешаванд. Танзимоти хондани аломатҳо ва нодида гирифтани эмоҷи амал мекунанд. Вариантҳои ҳамном дар як сабт нишон дода шудаанд."),false);
  final BuiltinEdits edits;try{edits=BuiltinDictionaryStore.load(this);}catch(IllegalStateException e){label(tr("Не удалось прочитать исправления. Они сохранены без изменений. Восстановите резервную копию.","Ислоҳҳо хонда нашуданд. Онҳо бетағйир нигоҳ дошта шуданд. Нусхаи эҳтиётиро барқарор кунед."),false);return;}
  button(tr("Раздел: ","Бахш: ")+name(category),()->{String[] keys=new String[BuiltinDictionary.CATEGORIES.length+1];keys[0]="";System.arraycopy(BuiltinDictionary.CATEGORIES,0,keys,1,keys.length-1);String[] labels=new String[keys.length];for(int i=0;i<keys.length;i++)labels[i]=name(keys[i]);new AlertDialog.Builder(this).setTitle(tr("Раздел словаря","Бахши луғат")).setItems(labels,(d,n)->{category=keys[n];index=0;render();}).show();});
  button(tr("Поиск: ","Ҷустуҷӯ: ")+(query.isEmpty()?tr("слово, символ или произношение","калима, аломат ё талаффуз"):query),this::search);
  body.addView(ScreenUi.toggle(this,tr("Только мои исправления","Танҳо ислоҳҳои ман"),changedOnly,(b,on)->{changedOnly=on;index=0;render();}));
  button(tr("Остановить прослушивание","Қатъи гӯшкунӣ"),()->{if(tts!=null)tts.stop();});
  List<BuiltinDictionary.Entry> found=new ArrayList<>();for(BuiltinDictionary.Entry e:BuiltinDictionary.entries())if((category.isEmpty()||category.equals(e.category))&&(!changedOnly||edits.contains(e.id))&&e.matches(query,edits.get(e.id,e.original)))found.add(e);
  int pages=Math.max(1,(found.size()+19)/20);index=Math.max(0,Math.min(index,pages-1));label(tr("Найдено: ","Ёфт шуд: ")+found.size()+tr(". Страница ",". Саҳифаи ")+(index+1)+" / "+pages,false);
  if(index>0)button(tr("Предыдущая страница","Саҳифаи пешина"),()->{index--;render();});
  for(int i=index*20;i<Math.min(found.size(),index*20+20);i++){BuiltinDictionary.Entry e=found.get(i);String current=edits.get(e.id,e.original);Button row=ScreenUi.row(this,e.source(),name(e.category)+". "+tr("Читается: ","Хонда мешавад: ")+current+". "+(edits.contains(e.id)?tr("Ваше исправление","Ислоҳи шумо"):tr("Исходный вариант","Варианти аслӣ")),R.drawable.ic_book,()->edit(e));body.addView(row);if(e.id.equals(focusId)){row.post(()->row.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS,null));focusId=null;}}
  if(found.isEmpty())label(tr("Ничего не найдено. Измените запрос или раздел.","Чизе ёфт нашуд. Дархост ё бахшро тағйир диҳед."),false);
  if(index+1<pages)button(tr("Следующая страница","Саҳифаи оянда"),()->{index++;render();});
  label(tr("Мои исправления: ","Ислоҳҳои ман: ")+edits.size()+tr(". Они входят в полную резервную копию настроек.",". Онҳо ба нусхаи пурраи эҳтиётии танзимот дохил мешаванд."),false);
 }
 private EditText field(String value){EditText e=new EditText(this);e.setText(value);e.setTextSize(20);e.setTextColor(INK);e.setMinHeight(dp(56));e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(300)});e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);e.setId(View.generateViewId());return e;}
 private void search(){EditText input=field(query);new AlertDialog.Builder(this).setTitle(tr("Поиск во встроенных словарях","Ҷустуҷӯ дар луғатҳои дохилӣ")).setView(input).setNegativeButton(tr("Отмена","Бекор кардан"),null).setNeutralButton(tr("Очистить поиск","Тоза кардани ҷустуҷӯ"),(d,w)->{query="";index=0;render();}).setPositiveButton(tr("Найти","Ҷустуҷӯ"),(d,w)->{query=input.getText().toString();index=0;render();}).show();}
 private void edit(BuiltinDictionary.Entry entry){edit(entry,null);}
 private void edit(BuiltinDictionary.Entry entry,String draft){
  final BuiltinEdits edits;try{edits=BuiltinDictionaryStore.load(this);}catch(IllegalStateException e){notice(tr("Не удалось прочитать исправления","Ислоҳҳо хонда нашуданд"));return;}
  LinearLayout form=new LinearLayout(this);form.setOrientation(1);form.setPadding(dp(18),dp(8),dp(18),dp(16));form.setBackgroundColor(BG);
  form.addView(ScreenUi.text(this,name(entry.category),20,true));form.addView(ScreenUi.text(this,tr("В тексте: ","Дар матн: ")+entry.source(),18,false));
  if(entry.variants()>1)form.addView(ScreenUi.text(this,tr("Вариантов с этим чтением: ","Вариантҳо бо ин тарзи хониш: ")+entry.variants()+tr(". Исправление относится ко всем этим вариантам.",". Ислоҳ ба ҳамаи ин вариантҳо дахл дорад."),17,false));
  form.addView(ScreenUi.text(this,tr("Исходное чтение: ","Хониши аслӣ: ")+entry.original,18,false));
  TextView caption=ScreenUi.text(this,tr("Как читать — обычными таджикскими буквами","Чӣ гуна хонда шавад — бо ҳарфҳои тоҷикӣ"),18,false);EditText input=field(draft==null?edits.get(entry.id,entry.original):draft);caption.setLabelFor(input.getId());form.addView(caption);form.addView(input);
  form.addView(ScreenUi.button(this,tr("Прослушать исходное чтение","Гӯш кардани хониши аслӣ"),false,()->preview(entry.original)));
  form.addView(ScreenUi.button(this,tr("Прослушать мой вариант","Гӯш кардани варианти ман"),false,()->preview(input.getText().toString())));
  form.addView(ScreenUi.button(this,tr("Вернуть исходное чтение","Баргардонидани хониши аслӣ"),false,()->{input.setText(entry.original);input.announceForAccessibility(tr("Исходное чтение восстановлено в поле. Нажмите «Сохранить».","Хониши аслӣ дар майдон барқарор шуд. «Нигоҳ доштан»-ро пахш кунед."));}));
  form.addView(ScreenUi.button(this,tr("Остановить прослушивание","Қатъи гӯшкунӣ"),false,()->{if(tts!=null)tts.stop();}));
  ScrollView container=new ScrollView(this);container.addView(form);
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle(tr("Исправить чтение","Ислоҳи хониш")).setView(container).setNegativeButton(tr("Отмена","Бекор кардан"),null).setPositiveButton(tr("Сохранить","Нигоҳ доштан"),null).create();
  editorDialog=dialog;editorInput=input;editorId=entry.id;dialog.setOnDismissListener(d->{editorDialog=null;editorInput=null;editorId=null;if(tts!=null)tts.stop();});
  dialog.setOnShowListener(d->dialog.getButton(-1).setOnClickListener(v->{try{BuiltinDictionaryStore.save(this,BuiltinDictionaryStore.load(this).change(entry.id,input.getText().toString()));if(tts!=null)tts.stop();focusId=entry.id;dialog.dismiss();render();notice(tr("Чтение сохранено","Хониш нигоҳ дошта шуд"));}catch(IllegalArgumentException e){input.setError(tr("Введите чтение от 1 до 300 символов","Хонишро аз 1 то 300 аломат нависед"));input.requestFocus();}catch(IllegalStateException e){notice(tr("Не удалось сохранить. Исправление не подтверждено; попробуйте ещё раз.","Нигоҳ доштан нашуд. Ислоҳ тасдиқ нашуд; бори дигар кӯшиш кунед."));}}));dialog.show();
 }
 private void preview(String value){if(!ready||tts==null){notice(tr("Голос ещё готовится","Овоз ҳоло омода мешавад"));return;}String text=BuiltinEdits.clean(value);if(text.isEmpty())return;android.content.SharedPreferences prefs=getSharedPreferences("sadoi",0);String selected=LanguagePolicy.selectedVoice(prefs.getString("voice",LanguagePolicy.FIRDAVS));Set<Voice> voices=tts.getVoices();if(voices!=null)for(Voice voice:voices)if(selected.equals(voice.getName()))tts.setVoice(voice);tts.setSpeechRate(prefs.getInt("rate",100)/100f);tts.setPitch(prefs.getInt("pitch",100)/100f);Bundle params=new Bundle();params.putBoolean(DiagnosticLog.PACKAGE+":skip_dictionary",true);params.putBoolean(DiagnosticLog.PACKAGE+":skip_builtin_dictionary",true);tts.speak(text,TextToSpeech.QUEUE_FLUSH,params,"builtin-dictionary-preview");}
 @Override protected void onSaveInstanceState(Bundle out){if(editorDialog!=null&&editorDialog.isShowing()&&editorInput!=null){out.putString("editor_id",editorId);out.putString("draft",editorInput.getText().toString());}out.putString("category",category);out.putString("query",query);out.putInt("index",index);out.putBoolean("changed",changedOnly);super.onSaveInstanceState(out);}
 @Override protected void onDestroy(){destroyed=true;if(editorDialog!=null)editorDialog.dismiss();handler.removeCallbacksAndMessages(null);if(tts!=null){tts.stop();tts.shutdown();}super.onDestroy();}
}
