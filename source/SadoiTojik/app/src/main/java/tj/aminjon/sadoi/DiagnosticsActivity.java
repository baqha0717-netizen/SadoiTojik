package tj.aminjon.sadoi;

import android.app.Activity;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.*;
import android.speech.tts.*;
import android.view.View;
import android.widget.*;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** An independent default-engine client and an explicitly bound bundled-voice client. */
public final class DiagnosticsActivity extends Activity {
    private final Handler handler=new Handler(Looper.getMainLooper());
    private boolean tajik,destroyed=false,firstResume=true;
    private boolean refreshOnResume=false;private String lastSystemChoice="";
    private int epoch=0;
    private Probe direct,system;
    private TextView summary,details;
    private String pendingSave="";
    private static final int SAVE=51,BG=0xff0b1422,INK=0xfff5f8fc,MINT=0xff7ee4cf;
    @Override protected void attachBaseContext(android.content.Context base){super.attachBaseContext(UiLanguage.wrap(base));}
    private String tr(String ru,String tg){return UiLanguage.text(this,ru,tg);}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);tajik=UiLanguage.tajik(this);
        if(state!=null)pendingSave=state.getString("pendingSave","");
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(BG);scroll.setFillViewport(true);
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(20),dp(12),dp(20),dp(24));scroll.addView(body);setContentView(scroll);
        scroll.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});scroll.requestApplyInsets();
        TextView title=label(tr("Диагностика синтезатора","Ташхиси синтезатор"),26);title.setAccessibilityHeading(true);body.addView(title);
        body.addView(button(tr("Назад","Бозгашт"),this::finish));
        summary=label(tr("Проверяю подключения…","Санҷиши пайвастшавӣ…"),19);body.addView(summary);
        body.addView(label(tr("Системный выбор и прямое подключение проверяются отдельно. Текст ваших документов в журнал не записывается.","Интихоби система ва пайвастшавии мустақим алоҳида санҷида мешаванд. Матни ҳуҷҷатҳои шумо ба журнал навишта намешавад."),17));
        body.addView(button(tr("1. Проверить выбранный голос напрямую","1. Санҷиши мустақими овози интихобшуда"),()->test(direct)));
        body.addView(button(tr("2. Проверить системный движок","2. Санҷиши синтезатори система"),()->test(system)));
        body.addView(label(tr("Второй тест использует текущий выбор Android и его язык. Если Android подключит Google, этот тест прозвучит его голосом.","Санҷиши дуюм интихоби ҷории Android ва забони онро истифода мебарад. Агар Android ба Google пайваст шавад, овози он шунида мешавад."),17));
        body.addView(button(tr("Остановить тест","Қатъи санҷиш"),this::stopTests));
        body.addView(button(tr("Обновить подключения","Нав кардани пайвастшавӣ"),this::refresh));
        body.addView(button(tr("Открыть настройки синтеза речи","Кушодани танзимоти нутқ"),this::settings));
        body.addView(button(tr("Скопировать отчёт","Нусхабардории ҳисобот"),()->{
            ((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Sadoi Tojik diagnostics",report()));
            Toast.makeText(this,tr("Отчёт скопирован","Ҳисобот нусхабардорӣ шуд"),Toast.LENGTH_SHORT).show();
        }));
        body.addView(button(tr("Сохранить отчёт .txt","Нигоҳ доштани ҳисобот .txt"),this::save));
        body.addView(button(tr("Сообщить о проблеме — просмотреть и отправить отчёт","Хабар додан аз мушкил — дидан ва фиристодани ҳисобот"),()->ReportShare.preview(this,report(),tajik)));
        body.addView(button(tr("Последняя ошибка движка","Хатои охирини синтезатор"),()->startActivity(new Intent(this,EngineErrorActivity.class))));
        body.addView(button(tr("Диагностический журнал","Журнали ташхисӣ"),()->JournalDialog.show(this)));
        details=label("",16);details.setTextIsSelectable(true);body.addView(details);
        DiagnosticLog.event(this,"DIAGNOSTICS_OPEN","");refresh();
    }
    private TextView label(String text,int size){TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(INK);v.setPadding(0,dp(8),0,dp(8));return v;}
    private Button button(String text,Runnable action){return ScreenUi.button(this,text,false,action);}

    private final class Probe {
        final boolean forced;final int token;
        TextToSpeech client;boolean ready=false,finished=false;String state="CONNECTING",id="";
        String apiDefault="",voice="",language="";int voiceCount=0;boolean ownVoice=false;
        DiagnosticLog.Receipt receipt;
        Probe(boolean forced,int token){this.forced=forced;this.token=token;}
        String tag(){return forced?"DIRECT":"SYSTEM";}
        void open(){
            TextToSpeech.OnInitListener listener=result->handler.post(()->connected(result));
            client=forced?new TextToSpeech(DiagnosticsActivity.this,listener,getPackageName()):new TextToSpeech(DiagnosticsActivity.this,listener);
            handler.postDelayed(()->{if(valid()&&!ready&&"CONNECTING".equals(state)){state="CONNECT_TIMEOUT";DiagnosticLog.event(DiagnosticsActivity.this,tag()+"_TIMEOUT","");update();}},12000);
        }
        boolean valid(){return !destroyed&&token==epoch;}
        void connected(int result){
            if(!valid())return;
            DiagnosticLog.event(DiagnosticsActivity.this,tag()+"_INIT","result="+result);
            if(result!=TextToSpeech.SUCCESS){state="INIT_ERROR_"+result;update();return;}
            client.setOnUtteranceProgressListener(new UtteranceProgressListener(){
                @Override public void onStart(String utterance){progress(utterance,"PLAYING");}
                @Override public void onDone(String utterance){complete(utterance,"DONE");}
                @Override public void onError(String utterance){complete(utterance,"ERROR");}
                @Override public void onError(String utterance,int code){complete(utterance,"ERROR_"+code);}
                @Override public void onStop(String utterance,boolean interrupted){complete(utterance,"STOPPED");}
                @Override public void onBeginSynthesis(String utterance,int sr,int format,int channels){
                    if(utterance.equals(id))DiagnosticLog.event(DiagnosticsActivity.this,tag()+"_CLIENT_PCM","sr="+sr+" format="+format+" channels="+channels);
                }
            });
            ready=true;
            if(forced){
                Voice wanted=null;Set<Voice> voices=client.getVoices();
                String preferred=LanguagePolicy.selectedVoice(getSharedPreferences("sadoi",MODE_PRIVATE).getString("voice",LanguagePolicy.FIRDAVS));
                if(voices!=null)for(Voice v:voices)if(preferred.equals(v.getName()))wanted=v;
                if(wanted==null){ready=false;state="OWN_VOICE_MISSING";capture();update();return;}
                int lang=client.setLanguage(new Locale("tg","TJ")),selected=client.setVoice(wanted);
                DiagnosticLog.event(DiagnosticsActivity.this,"DIRECT_SELECT","language_result="+lang+" voice_result="+selected);
                if(lang<0||selected!=TextToSpeech.SUCCESS){ready=false;state="VOICE_SELECT_ERROR";capture();update();return;}
            }
            state="READY";capture();update();
        }
        void capture(){
            try{
                apiDefault=client.getDefaultEngine();Voice v=client.getVoice();voice=v==null?"(null)":v.getName();language=v==null?"(null)":v.getLocale().toLanguageTag();
                ownVoice=v!=null&&LanguagePolicy.own(v.getName());
                Set<Voice> voices=client.getVoices();voiceCount=voices==null?0:voices.size();
                DiagnosticLog.event(DiagnosticsActivity.this,tag()+"_CLIENT","api_system_default="+apiDefault+" client_voice="+voice+" locale="+language+" voices="+voiceCount+" own_voice="+ownVoice);
            }catch(RuntimeException e){DiagnosticLog.fault(DiagnosticsActivity.this,tag()+"_CLIENT_QUERY_FAILED",e);}
        }
        void progress(String utterance,String value){handler.post(()->{if(valid()&&utterance.equals(id)){state=value;update();}});}
        void complete(String utterance,String value){
            handler.postDelayed(()->{if(valid()&&utterance.equals(id)){
                state=value;finished=true;receipt=DiagnosticLog.receipt(id);
                DiagnosticLog.event(DiagnosticsActivity.this,tag()+"_TEST_END","id="+id+" client="+value+" our_service="+(receipt==null?"NO_RECEIPT":receipt.status)+" bytes="+(receipt==null?0:receipt.bytes));update();
            }},150);
        }
        void close(){if(client!=null){client.stop();client.shutdown();}}
        String info(){
            String r=receipt==null?"нет / нест":receipt.status+", voice="+receipt.voice+", PCM="+receipt.bytes+", Hz="+receipt.sampleRate;
            StringBuilder engines=new StringBuilder();
            if(client!=null)try{for(TextToSpeech.EngineInfo e:client.getEngines())engines.append(e.label).append(" [").append(e.name).append("] ");}catch(RuntimeException ignored){}
            return (forced?"Прямое подключение / Пайвастшавии мустақим":"Системный клиент / Мизоҷи система")+"\n  status="+state+"\n  API system default="+apiDefault+"\n  Client voice="+voice+"\n  Client locale="+language+"\n  Available voices="+voiceCount+"\n  Installed engines="+engines+"\n  Подтверждение нашего сервиса / Тасдиқи хизмати мо: "+r+"\n";
        }
    }
    private void refresh(){
        epoch++;if(direct!=null)direct.close();if(system!=null)system.close();
        lastSystemChoice=DiagnosticLog.systemEngine(this);
        DiagnosticLog.event(this,"REFRESH_CONNECTIONS","configured_default="+lastSystemChoice);
        direct=new Probe(true,epoch);system=new Probe(false,epoch);direct.open();system.open();update();
    }
    private void test(Probe p){
        if(p==null||!p.ready){Toast.makeText(this,tr("Подключение ещё не готово. Обновите подключения.","Пайвастшавӣ ҳоло омода нест. Онро нав кунед."),Toast.LENGTH_LONG).show();return;}
        stopTests();p.finished=false;p.receipt=null;p.id=UUID.randomUUID().toString();p.capture();p.state="QUEUED";
        Bundle params=new Bundle();params.putString(DiagnosticLog.NONCE,p.id);
        if(p.forced)params.putInt(DiagnosticLog.PACKAGE+":reading_language",BilingualText.TAJIK);
        int result=p.client.speak(CheckVoiceActivity.SAMPLE,TextToSpeech.QUEUE_FLUSH,params,p.id);
        DiagnosticLog.event(this,p.tag()+"_TEST_QUEUED","id="+p.id+" result="+result);
        if(result!=TextToSpeech.SUCCESS){p.state="QUEUE_ERROR_"+result;p.finished=true;}
        final String id=p.id;
        handler.postDelayed(()->{if(p.valid()&&id.equals(p.id)&&!p.finished){p.receipt=DiagnosticLog.receipt(id);p.state="PLAYBACK_TIMEOUT";p.finished=true;p.client.stop();DiagnosticLog.event(this,p.tag()+"_PLAYBACK_TIMEOUT","id="+id);update();}},25000);
        update();
    }
    private void stopTests(){
        for(Probe p:new Probe[]{direct,system})if(p!=null&&p.client!=null&&!p.id.isEmpty()){
            p.client.stop();if(!p.finished){p.state="STOPPED";p.finished=true;}
            // Retain completed evidence and invalidate callbacks for stopped tests.
            p.id="";
        }
        update();
    }
    private String conclusion(){
        if(direct==null||system==null)return tr("Проверяю подключения…","Санҷиши пайвастшавӣ…");
        if("CONNECTING".equals(direct.state)||"CONNECTING".equals(system.state))return tr("Проверяю подключения…","Санҷиши пайвастшавӣ…");
        boolean directWorks=direct.ready&&(!direct.finished||"STOPPED".equals(direct.state)||(direct.receipt!=null&&"DONE".equals(direct.receipt.status)&&direct.receipt.bytes>0&&"DONE".equals(direct.state)));
        DiagnosticLog.Receipt r=system.receipt;
        String status=r==null?null:(system.finished&&!"DONE".equals(system.state)?"CLIENT_"+system.state:r.status);
        DiagnosticRules.Result result=DiagnosticRules.assess(getPackageName().equals(DiagnosticLog.systemEngine(this)),directWorks,system.ready,system.ownVoice,system.finished,status,r==null?0:r.bytes);
        switch(result){
            case NOT_SELECTED:return tr("Android не указывает наш движок как системный. Откройте настройки синтеза речи и выберите «Садои тоҷик — TTS», язык — таджикский.","Android синтезатори моро ҳамчун системавӣ нишон намедиҳад. Дар танзимоти нутқ «Садои тоҷик — TTS» ва забони тоҷикиро интихоб кунед.");
            case DIRECT_FAILED:return tr("Прямое подключение или тест выбранного голоса завершились ошибкой. Сохраните отчёт: он содержит этап сбоя загрузки и синтеза.","Пайвастшавии мустақим ё санҷиши овози интихобшуда хато дод. Ҳисоботро нигоҳ доред: марҳилаи хатои боркунӣ ва нутқ дар он сабт шудааст.");
            case CLIENT_MISMATCH:return tr("В системе выбран наш пакет, но системный клиент не подтвердил наш голос. Выберите таджикский язык TTS. После изменения настроек обновите подключения. Настройки движка внутри Jieshuo/TalkBack могут отличаться от системных.","Дар система бастаи мо интихоб шудааст, вале мизоҷи система овози моро тасдиқ накард. Забони тоҷикии TTS-ро интихоб кунед. Баъд пайвастшавиро нав кунед. Танзимоти Jieshuo/TalkBack метавонад аз система фарқ кунад.");
            case CONFIRMED:return tr("Системный тест дошёл до нашего сервиса: он создал и передал звук. Если экранный диктор (Jieshuo/TalkBack) продолжает говорить Google, проверьте выбор движка и языка в его настройках и перезапустите экранный диктор. Приложение не может прочитать его внутренние настройки.","Санҷиши система ба хизмати мо расид: садо сохта ва фиристода шуд. Агар хонандаи экран (Jieshuo/TalkBack) ҳанӯз бо Google сухан гӯяд, синтезатор ва забонро дар танзимоти он санҷида, хонандаи экранро аз нав оғоз кунед. Барнома танзимоти дохилии онро хонда наметавонад.");
            case EMPTY_AUDIO:return tr("Наш сервис получил системный запрос, но не передал звуковые данные. Сохраните отчёт.","Хизмати мо дархости системаро гирифт, вале садо нафиристод. Ҳисоботро нигоҳ доред.");
            case NO_RECEIPT:return tr("Системный тест завершился без подтверждения нашего сервиса. Это ещё не доказывает работу выбранного голоса. Сохраните отчёт.","Санҷиши система бе тасдиқи хизмати мо анҷом ёфт. Ин ҳанӯз кори овози интихобшударо исбот намекунад. Ҳисоботро нигоҳ доред.");
            case REQUEST_FAILED:return tr("Наш сервис получил системный запрос, но чтение не завершилось успешно. Проверьте язык запроса и ошибки в журнале; сохраните отчёт.","Хизмати мо дархости системаро гирифт, вале хондан бомуваффақият анҷом наёфт. Забони дархост ва хатоҳоро дар журнал санҷед; ҳисоботро нигоҳ доред.");
            default:return tr("Подключения проверены. Нажмите оба теста, чтобы проверить реальную передачу звука.","Пайвастшавиҳо санҷида шуданд. Ҳар ду санҷишро пахш кунед, то интиқоли воқеии садо санҷида шавад.");
        }
    }
    private String report(){return UiText.display(DiagnosticLog.snapshot(this)+"\n"+conclusion()+"\n\n"+(direct==null?"":direct.info())+"\n"+(system==null?"":system.info())+"\nAPI system default — настройка Android, не доказательство активного подключения.\nПодтверждение сервиса с PCM > 0 — свидетельство генерации нашего звука; физическую слышимость приложение не проверяет.\nВнутренние настройки Jieshuo/TalkBack недоступны. Журнал не содержит прочитанный текст.\n\nЖУРНАЛ / ЖУРНАЛ\n"+DiagnosticLog.journal(this));}
    private void update(){if(destroyed||summary==null)return;summary.setText(conclusion());if(details!=null)details.setText(report());}
    private void settings(){refreshOnResume=true;try{startActivity(new Intent("com.android.settings.TTS_SETTINGS"));}catch(RuntimeException e){try{startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS));}catch(RuntimeException ignored){Toast.makeText(this,tr("Откройте настройки вручную","Танзимотро дастӣ кушоед"),Toast.LENGTH_LONG).show();}}}
    private void save(){
        pendingSave=report();Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/plain").addCategory(Intent.CATEGORY_OPENABLE);
        intent.putExtra(Intent.EXTRA_TITLE,"SadoiTojik-Diagnostics-"+new java.text.SimpleDateFormat("yyyyMMdd-HHmmss",Locale.ROOT).format(new Date())+".txt");
        try{startActivityForResult(intent,SAVE);}catch(RuntimeException e){DiagnosticLog.fault(this,"REPORT_SAVE_OPEN_FAILED",e);Toast.makeText(this,tr("Используйте «Скопировать отчёт»","«Нусхабардории ҳисобот»-ро истифода баред"),Toast.LENGTH_LONG).show();}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==SAVE&&result==RESULT_OK&&data!=null&&data.getData()!=null){try(OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){if(out==null)throw new java.io.IOException("No output stream");out.write(pendingSave.getBytes(StandardCharsets.UTF_8));Toast.makeText(this,tr("Отчёт сохранён","Ҳисобот нигоҳ дошта шуд"),Toast.LENGTH_LONG).show();}catch(Exception e){DiagnosticLog.fault(this,"REPORT_SAVE_FAILED",e);Toast.makeText(this,tr("Сохранение не удалось. Скопируйте отчёт.","Нигоҳ доштан нашуд. Ҳисоботро нусхабардорӣ кунед."),Toast.LENGTH_LONG).show();}}}
    @Override protected void onSaveInstanceState(Bundle out){out.putString("pendingSave",pendingSave);super.onSaveInstanceState(out);}
    @Override protected void onResume(){super.onResume();if(firstResume)firstResume=false;else if(refreshOnResume||!lastSystemChoice.equals(DiagnosticLog.systemEngine(this))){refreshOnResume=false;refresh();}else update();}
    @Override protected void onDestroy(){destroyed=true;epoch++;handler.removeCallbacksAndMessages(null);if(direct!=null)direct.close();if(system!=null)system.close();super.onDestroy();}
}
