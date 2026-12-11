package tj.aminjon.sadoi;

import android.app.*;
import android.content.Context;
import android.os.Bundle;
import android.widget.*;

/** Accessible scrollable dialog; snapshots/file writes run off the UI thread. */
public final class JournalDialog extends DialogFragment {
    private boolean tajik,busy,destroyed;private TextView status;
    private final java.util.concurrent.ExecutorService worker=java.util.concurrent.Executors.newSingleThreadExecutor();
    private String tr(String ru,String tg){return tajik?tg:ru;}
    public static void show(Activity activity){if(activity.getFragmentManager().findFragmentByTag("sadoi_journal")==null)new JournalDialog().show(activity.getFragmentManager(),"sadoi_journal");}
    @Override public Dialog onCreateDialog(Bundle state){
        Activity a=getActivity();tajik=a.getSharedPreferences("sadoi",Context.MODE_PRIVATE).getBoolean("tajik",false);
        ScrollView scroll=new ScrollView(a);LinearLayout body=new LinearLayout(a);body.setOrientation(1);int p=ScreenUi.dp(a,16);body.setPadding(p,0,p,p);scroll.addView(body);
        CheckBox enabled=new CheckBox(a);enabled.setText(tr("Вести диагностический журнал","Сабти журнали ташхисӣ"));enabled.setTextSize(18);enabled.setTextColor(ScreenUi.INK);enabled.setMinHeight(ScreenUi.dp(a,56));enabled.setChecked(DiagnosticLog.enabled(a));enabled.setOnCheckedChangeListener((b,on)->{DiagnosticLog.setEnabled(a,on);status.setText(on?tr("Запись обычных событий включена","Сабти рӯйдодҳои одӣ фаъол аст"):tr("Запись обычных событий выключена","Сабти рӯйдодҳои одӣ хомӯш аст"));});body.addView(enabled);
        body.addView(ScreenUi.button(a,tr("Поделиться журналом","Фиристодани журнал"),false,()->run(false)));
        body.addView(ScreenUi.text(a,tr(
            "При включённом журнале обычные технические события записываются во время работы приложения и движка. Ошибки и возможные задержки интерфейса сохраняются отдельно, даже если журнал выключен. При экспорте на Android 11+ добавляются доступные сведения системы о завершении процессов.\n\nТекст чтения, словарь, пароли и ключи не записываются. После сбоя снова откройте приложение и сохраните журнал. TXT сохраняется в «Загрузки / SadoiTojik». Возможная задержка интерфейса не означает подтверждённый ANR. Система может не предоставить историю сбоев.",
            "Ҳангоми фаъол будани журнал рӯйдодҳои техникии одӣ дар вақти кори барнома ва синтезатор сабт мешаванд. Хатоҳо ва таъхири эҳтимолии интерфейс алоҳида нигоҳ дошта мешаванд, ҳатто агар журнал хомӯш бошад. Ҳангоми содирот дар Android 11+ маълумоти дастраси система дар бораи қатъи равандҳо илова мешавад.\n\nМатни хондашуда, луғат, парол ва калидҳо сабт намешаванд. Баъди хато барномаро аз нав кушода, журналро нигоҳ доред. TXT дар «Боргириҳо / SadoiTojik» нигоҳ дошта мешавад. Таъхири эҳтимолӣ маънои ANR-и тасдиқшударо надорад. Система метавонад таърихи хатоҳоро пешниҳод накунад."),17,false));
        body.addView(ScreenUi.button(a,tr("Сохранить журнал в папку Загрузки","Нигоҳ доштани журнал дар Боргириҳо"),false,()->run(true)));
        body.addView(ScreenUi.button(a,tr("Очистить журнал","Тоза кардани журнал"),false,()->{
            if(busy)return;new AlertDialog.Builder(a).setTitle(tr("Очистить диагностический журнал?","Журнали ташхисиро тоза кунем? ")).setMessage(tr("Обычные записи и отдельные записи ошибок будут удалены. Последняя ошибка движка очищается отдельно. Уже сохранённые или отправленные TXT останутся.","Сабтҳои одӣ ва сабтҳои алоҳидаи хатоҳо тоза мешаванд. Хатои охирини синтезатор алоҳида тоза мешавад. TXT-и қаблан нигоҳдошта ё фиристода боқӣ мемонад.")).setNegativeButton(tr("Отмена","Бекор кардан"),null).setPositiveButton(tr("Очистить","Тоза кардан"),(d,w)->{DiagnosticLog.clear(a);status.setText(tr("Журнал очищен","Журнал тоза шуд"));}).show();
        }));
        status=ScreenUi.text(a,tr("Обычные записи выключены по умолчанию. Ошибки сохраняются отдельно.","Сабтҳои одӣ пешфарз хомӯшанд. Хатоҳо алоҳида нигоҳ дошта мешаванд."),16,false);status.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);body.addView(status);
        return new AlertDialog.Builder(a).setTitle(tr("Диагностический журнал","Журнали ташхисӣ")).setView(scroll).setPositiveButton(tr("Закрыть","Пӯшидан"),null).create();
    }
    private void run(boolean save){
        if(busy||destroyed)return;busy=true;status.setText(tr("Подготовка журнала…","Омодасозии журнал…"));Context app=getActivity().getApplicationContext();
        worker.execute(()->{try{String report=DiagnosticLog.export(app);String result=save?JournalDownload.save(app,report):report;
            new android.os.Handler(android.os.Looper.getMainLooper()).post(()->{if(destroyed||!isAdded())return;busy=false;if(save)status.setText(tr("Сохранено: ","Нигоҳ дошта шуд: ")+result);else{status.setText(tr("Журнал подготовлен","Журнал омода аст"));ReportShare.preview(getActivity(),result,tajik);}});
        }catch(Exception e){DiagnosticLog.fault(app,"JOURNAL_EXPORT_FAILED",e);new android.os.Handler(android.os.Looper.getMainLooper()).post(()->{if(destroyed||!isAdded())return;busy=false;status.setText(tr("Не удалось сохранить или подготовить журнал. Можно использовать сохранение отчёта через выбор файла в диагностике.","Нигоҳ доштан ё омодасозии журнал нашуд. Дар ташхис ҳисоботро тавассути интихоби файл нигоҳ доштан мумкин."));});}});
    }
    @Override public void onDestroy(){destroyed=true;worker.shutdown();super.onDestroy();}
}
