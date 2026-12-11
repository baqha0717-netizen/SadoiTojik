package tj.aminjon.sadoi;

import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import java.util.*;

/** Individual symbol choices. Search and toggles keep their own accessibility focus. */
public final class SymbolSettingsActivity extends SimpleActivity {
    private SharedPreferences prefs;private EditText search;private LinearLayout rows;private TextView count;
    private final Map<Integer,CheckBox> shown=new LinkedHashMap<>();private boolean changing;
    private String value(){return prefs.getString(SymbolPreferences.KEY,"");}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);prefs=getSharedPreferences("sadoi",MODE_PRIVATE);page(tr("Какие символы читать","Кадом аломатҳо хонда шаванд"));
        label(tr("Отметьте символы, которые нужно называть. Выключенные знаки не называются; точки и запятые сохраняют паузы. Включённые знаки читаются по выбранному режиму пунктуации.","Аломатҳоеро қайд кунед, ки номбар шаванд. Аломатҳои хомӯш номбар намешаванд; нуқта ва вергул таваққуфро нигоҳ медоранд. Аломатҳои фаъол мувофиқи режими китобат хонда мешаванд."),false);
        label(tr("Выбор действует со следующей фразы, в том числе в экранном дикторе. Специальный режим «По символам» называет все знаки. Настройка «Игнорировать смайлики» может дополнительно пропускать эмодзи.","Интихоб аз ибораи навбатӣ, аз ҷумла дар хонандаи экран, амал мекунад. Режими махсуси «Аломат ба аломат» ҳамаи аломатҳоро номбар мекунад. Танзими «Шаклакҳоро нодида гирифтан» метавонад эмоҷиро низ гузаронад."),false);
        TextView title=label(tr("Поиск символа","Ҷустуҷӯи аломат"),true);
        search=new EditText(this);search.setId(View.generateViewId());title.setLabelFor(search.getId());search.setSingleLine(true);search.setTextSize(20);search.setTextColor(INK);search.setHintTextColor(ScreenUi.MUTED);search.setMinHeight(dp(60));search.setPadding(dp(14),dp(12),dp(14),dp(12));search.setBackground(ScreenUi.shape(this,ScreenUi.CARD,ScreenUi.LINE));search.setHint(tr("Знак или его название","Аломат ё номи он"));search.setContentDescription(tr("Поиск по символу или названию","Ҷустуҷӯ бо аломат ё ном"));body.addView(search,new LinearLayout.LayoutParams(-1,-2));
        button(tr("Включить все символы в списке","Ҳамаи аломатҳои рӯйхатро фаъол кардан"),()->bulk(true));
        button(tr("Выключить все символы в списке","Ҳамаи аломатҳои рӯйхатро хомӯш кардан"),()->bulk(false));
        count=label("",false);count.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        rows=new LinearLayout(this);rows.setOrientation(1);body.addView(rows);
        search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int n,int after){}public void onTextChanged(CharSequence s,int start,int before,int n){render();}public void afterTextChanged(android.text.Editable s){}});
        if(state!=null)search.setText(state.getString("query",""));else render();
    }
    private void render(){
        shown.clear();rows.removeAllViews();Set<Integer> muted=SymbolPreferences.decode(value());
        String query=search.getText().toString().toLowerCase(Locale.ROOT).replace('ё','е').trim();
        Map<Integer,String> catalog=TajikSymbols.catalog(tajik);
        for(Map.Entry<Integer,String> e:catalog.entrySet()){
            final int cp=e.getKey();String glyph=new String(Character.toChars(cp));
            String candidates=glyph+" "+e.getValue()+" "+TajikSymbols.catalog(!tajik).get(cp)+" "+String.format(Locale.ROOT,"U+%04X",cp);
            if(!candidates.toLowerCase(Locale.ROOT).replace('ё','е').contains(query))continue;
            CheckBox choice=new CheckBox(this);choice.setText(glyph+" — "+e.getValue());choice.setTextColor(INK);choice.setTextSize(20);choice.setMinHeight(dp(64));choice.setPadding(dp(10),dp(12),dp(10),dp(12));choice.setButtonTintList(ColorStateList.valueOf(MINT));choice.setBackground(ScreenUi.shape(this,ScreenUi.CARD,ScreenUi.LINE));choice.setChecked(!muted.contains(cp));choice.setContentDescription(e.getValue()+", "+glyph);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);rows.addView(choice,lp);shown.put(cp,choice);
            choice.setOnCheckedChangeListener((button,on)->{if(!changing){prefs.edit().putString(SymbolPreferences.KEY,SymbolPreferences.change(value(),cp,on)).apply();updateCount();}});
        }
        if(shown.isEmpty()){TextView empty=ScreenUi.text(this,tr("Символы не найдены","Аломатҳо ёфт нашуданд"),18,false);rows.addView(empty);}
        updateCount();
    }
    private void updateCount(){
        Set<Integer> muted=SymbolPreferences.decode(value());int total=TajikSymbols.catalog(tajik).size(),enabled=0;for(int cp:TajikSymbols.catalog(tajik).keySet())if(!muted.contains(cp))enabled++;
        count.setText(tr("Включено: ","Фаъол: ")+enabled+tr(" из "," аз ")+total+tr(". Найдено: ",". Ёфт шуд: ")+shown.size());
    }
    private void bulk(boolean read){
        String current=value();for(int cp:TajikSymbols.catalog(tajik).keySet())current=SymbolPreferences.change(current,cp,read);
        prefs.edit().putString(SymbolPreferences.KEY,current).apply();changing=true;
        for(CheckBox b:shown.values())b.setChecked(read);changing=false;updateCount();
    }
    @Override protected void onSaveInstanceState(Bundle out){out.putString("query",search.getText().toString());super.onSaveInstanceState(out);}
}
