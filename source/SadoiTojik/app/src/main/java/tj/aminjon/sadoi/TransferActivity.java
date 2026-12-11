package tj.aminjon.sadoi;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** User-initiated SAF transfers. A preview never writes preferences. */
public final class TransferActivity extends SimpleActivity {
    private static final int EXPORT=71,DICTIONARY=72,RESTORE=73;
    private String pending="";private android.widget.TextView status;
    private final java.util.concurrent.ExecutorService worker=java.util.concurrent.Executors.newSingleThreadExecutor();
    private volatile boolean destroyed;private boolean busy;
    interface Work {String run()throws Exception;}
    interface Completion {void done(String result)throws Exception;}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);if(state!=null)pending=state.getString("pending","");
        page(tr("Словарь и резервная копия","Луғат ва нусхаи эҳтиётӣ"));
        label(tr("Файлы могут содержать ваши слова и имена. Передавайте их только выбранным вами людям. Прочитанный текст, журнал и голосовые модели в копию не входят.","Файлҳо метавонанд калимаҳо ва номҳои шахсии шуморо дошта бошанд. Онҳоро танҳо ба шахсони интихобкардаатон диҳед. Матни хондашуда, журнал ва моделҳои овоз ба нусха дохил намешаванд."),false);
        button(tr("Экспорт всех наборов JSON","Содир кардани ҳамаи маҷмуаҳо JSON"),()->export(0));
        button(tr("Экспорт текущего набора TXT","Содир кардани маҷмуаи ҷорӣ TXT"),()->export(1));
        button(tr("Импорт словаря JSON или TXT","Ворид кардани луғат JSON ё TXT"),()->open(DICTIONARY));
        button(tr("Сохранить все настройки и словарь","Нигоҳ доштани ҳамаи танзимот ва луғат"),()->export(2));
        button(tr("Восстановить из резервной копии","Барқарор кардан аз нусхаи эҳтиётӣ"),()->open(RESTORE));
        button(tr("Отменить последний импорт или восстановление","Бекор кардани воридкунӣ ё барқароркунии охирин"),()->{
            if(!BackupManager.hasUndo(this)){notice(tr("Нет сохранённого состояния для отмены","Ҳолати пешина барои баргардонидан нест"));return;}
            new AlertDialog.Builder(this).setTitle(tr("Вернуть предыдущие настройки и словарь?","Танзимот ва луғати пешинаро баргардонем? ")).setNegativeButton(tr("Отмена","Бекор кардан"),null).setPositiveButton(tr("Вернуть","Баргардондан"),(d,w)->run(()->{BackupManager.undo(this);return "";},s->success())).show();
        });
        status=label(tr("Готово. До 32 наборов и 10 000 правил; файл — до 16 МБ.","Омода. То 32 маҷмуа ва 10 000 қоида; файл — то 16 МБ."),false);status.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
    }
    private void run(Work work,Completion completion){
        if(busy){notice(tr("Дождитесь завершения операции","Анҷоми амалро интизор шавед"));return;}busy=true;status.setText(tr("Обрабатываю файл…","Коркарди файл…"));
        worker.execute(()->{try{String result=work.run();runOnUiThread(()->{if(destroyed){if(result.matches("dictionary-export-[A-Za-z0-9_-]+\\.tmp"))new File(getCacheDir(),result).delete();return;}busy=false;try{completion.done(result);}catch(Exception e){failed(e);}});}catch(Exception e){runOnUiThread(()->{if(!destroyed){busy=false;failed(e);}});}});
    }
    private void failed(Exception error){DiagnosticLog.fault(this,"FILE_OPERATION_FAILED",error);status.setText(tr("Операция не выполнена. Проверьте формат, версию файла, типы настроек, лимит 10 000 правил и доступ к файлу. Содержимое ошибки не включается в журнал.","Амал иҷро нашуд. Формат, нусхаи файл, навъи танзимот, ҳадди 10 000 қоида ва дастрасӣ ба файлро санҷед. Матни хато ба журнал навишта намешавад."));}
    private void success(){status.setText(tr("Готово. Изменения действуют со следующей фразы.","Омода. Тағйирот аз ибораи навбатӣ амал мекунанд."));}
    private void export(int type){
        run(()->{
            String text=type==2?BackupManager.export(this):type==1?DictionaryCodec.txt(PronunciationStore.entries(this,activeGroup())):CatalogCodec.json(PronunciationStore.catalog(this)).toString(2);
            File file=File.createTempFile("dictionary-export-",".tmp",getCacheDir());try(OutputStream out=new FileOutputStream(file)){out.write(text.getBytes(StandardCharsets.UTF_8));}return file.getName();
        },filename->{
            cleanPending();pending=filename;String suffix=type==1?"txt":"json";
            Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(type==1?"text/plain":"application/json");
            i.putExtra(Intent.EXTRA_TITLE,(type==2?"SadoiTojik-Backup-":"SadoiTojik-Dictionary-")+new java.text.SimpleDateFormat("yyyyMMdd-HHmmss",Locale.ROOT).format(new Date())+"."+suffix);startActivityForResult(i,EXPORT);status.setText(tr("Выберите место сохранения","Ҷойи нигоҳдориро интихоб кунед"));
        });
    }
    private void open(int request){
        if(busy)return;
        try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/json","text/plain","application/octet-stream"}),request);}
        catch(RuntimeException e){failed(e);}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);if(result!=RESULT_OK||data==null||data.getData()==null){if(request==EXPORT)cleanPending();return;}
        final android.net.Uri uri=data.getData();
        if(request==EXPORT){final String filename=pending;if(filename.isEmpty()||!filename.matches("dictionary-export-[A-Za-z0-9_-]+\\.tmp")){notice(tr("Повторите экспорт","Содиротро такрор кунед"));return;}
            run(()->{try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){if(out==null)throw new IOException("stream");try(InputStream in=new FileInputStream(new File(getCacheDir(),filename))){byte[] bytes=new byte[8192];int n;while((n=in.read(bytes))!=-1)out.write(bytes,0,n);}}return "";},s->{cleanPending();success();});
        }else if(request==DICTIONARY||request==RESTORE)run(()->BackupManager.read(getContentResolver().openInputStream(uri)),text->{if(request==RESTORE)previewBackup(text);else previewDictionary(text);});
    }
    private void previewBackup(String text)throws Exception{
        final BackupManager.Snapshot snapshot=BackupManager.decode(text);
        String message=tr("Настроек: ","Танзимот: ")+snapshot.settings.size()+tr(". Правил: ",". Қоидаҳо: ")+snapshot.catalog.size()+tr(". Текущая конфигурация будет заменена; её можно вернуть кнопкой отмены последнего восстановления. Системный движок и настройки экранного диктора не меняются.",". Танзимоти ҷорӣ иваз мешаванд; онҳоро бо тугмаи баргардонидани ҳолати пешина барқарор кардан мумкин. Синтезатори система ва танзимоти хонандаи экран тағйир намеёбанд.");
        new AlertDialog.Builder(this).setTitle(tr("Восстановить настройки?","Танзимотро барқарор кунем? ")).setMessage(message).setNegativeButton(tr("Отмена","Бекор кардан"),(d,w)->success()).setPositiveButton(tr("Восстановить","Барқарор кардан"),(d,w)->run(()->{BackupManager.restore(this,snapshot,true);return "";},s->success())).show();
    }
    private void previewDictionary(String text)throws Exception{
        if(CatalogCodec.isCatalog(text)){previewCatalog(CatalogCodec.decode(text));return;}
        final String groupId=activeGroup();final List<PronunciationRules.Rule> incoming=DictionaryCodec.decode(text);
        int conflicts=DictionaryCodec.conflicts(PronunciationStore.entries(this,groupId),incoming);
        String summary=tr("В файле правил: ","Қоидаҳо дар файл: ")+incoming.size()+tr("; совпадений: ","; мувофиқатҳо: ")+conflicts+".\n\n";
        StringBuilder preview=new StringBuilder(summary);for(PronunciationRules.Rule r:incoming.subList(0,Math.min(100,incoming.size())))preview.append(r.enabled?"✓ ":"— ").append(r.source).append(" → ").append(r.replacement).append('\n');
        if(incoming.size()>100)preview.append(tr("Показаны первые 100 правил.\n","100 қоидаи аввал нишон дода шудааст.\n"));
        final String[] choices={tr("Объединить, сохранить мои совпадающие правила","Якҷоя кардан, қоидаҳои мувофиқи маро нигоҳ доштан"),tr("Объединить, заменить совпадающие правила","Якҷоя кардан, қоидаҳои мувофиқро иваз кардан"),tr("Полностью заменить текущий набор","Маҷмуаи ҷориро пурра иваз кардан")};
        new AlertDialog.Builder(this).setTitle(tr("Предпросмотр словаря","Пешнамоиши луғат")).setMessage(preview.toString()).setNegativeButton(tr("Отмена","Бекор кардан"),(d,w)->success()).setPositiveButton(tr("Выбрать способ импорта","Интихоби тарзи воридкунӣ"),(d,w)->new AlertDialog.Builder(this).setTitle(tr("Импорт словаря","Ворид кардани луғат")).setItems(choices,(dialog,which)->{
            try{
                final List<PronunciationRules.Rule> result=which==2?incoming:DictionaryCodec.merge(PronunciationStore.entries(this,groupId),incoming,which==1);
                new AlertDialog.Builder(this).setTitle(tr("Применить правила?","Қоидаҳоро истифода барем? ")).setMessage(choices[which]+"\n"+tr("Итоговое число правил: ","Шумораи ниҳоии қоидаҳо: ")+result.size()).setNegativeButton(tr("Отмена","Бекор кардан"),null).setPositiveButton(tr("Применить","Истифода бурдан"),(x,y)->run(()->{BackupManager.importDictionary(this,groupId,result);return "";},s->success())).show();
            }catch(Exception e){failed(e);}
        }).setNegativeButton(tr("Отмена","Бекор кардан"),null).show()).show();
    }
    private void cleanPending(){if(pending.matches("dictionary-export-[A-Za-z0-9_-]+\\.tmp"))new File(getCacheDir(),pending).delete();pending="";}
    private String activeGroup(){PronunciationCatalog c=PronunciationStore.catalog(this);String id=getIntent().getStringExtra("group_id");if(id==null)id=getSharedPreferences("sadoi",0).getString("dictionary_active_group",PronunciationCatalog.DEFAULT_ID);return c.find(id)!=null?id:c.groups.isEmpty()?PronunciationCatalog.DEFAULT_ID:c.groups.get(0).id;}
    private void previewCatalog(PronunciationCatalog incoming){
        StringBuilder text=new StringBuilder(tr("Наборов: ","Маҷмуаҳо: ")+incoming.groups.size()+tr(". Правил: ",". Қоидаҳо: ")+incoming.size()+"\n");for(PronunciationCatalog.Group g:incoming.groups)text.append(g.name).append(" — ").append(g.entries.size()).append("\n");
        String[] choices={tr("Добавить как новые наборы","Ҳамчун маҷмуаҳои нав илова кардан"),tr("Обновить совпадающие наборы","Нав кардани маҷмуаҳои ҳамсон"),tr("Заменить все наборы","Иваз кардани ҳамаи маҷмуаҳо")};
        new AlertDialog.Builder(this).setTitle(tr("Предпросмотр наборов","Пешнамоиши маҷмуаҳо")).setMessage(text.toString()).setNegativeButton(tr("Отмена","Бекор кардан"),null).setPositiveButton(tr("Способ импорта","Тарзи воридкунӣ"),(d,w)->new AlertDialog.Builder(this).setItems(choices,(dialog,which)->{try{
            PronunciationCatalog result=which==2?incoming:PronunciationStore.catalog(this);if(which!=2)for(PronunciationCatalog.Group g:incoming.groups)result=result.put(which==0?new PronunciationCatalog.Group(UUID.randomUUID().toString(),g.name,g.voice,g.enabled,g.entries):g);final PronunciationCatalog checked=result;
            new AlertDialog.Builder(this).setTitle(tr("Применить наборы?","Маҷмуаҳоро истифода барем? ")).setMessage(choices[which]+"\n"+checked.groups.size()+tr(" наборов, правил: "," маҷмуа, қоидаҳо: ")+checked.size()).setNegativeButton(tr("Отмена","Бекор кардан"),null).setPositiveButton(tr("Применить","Истифода бурдан"),(x,y)->run(()->{BackupManager.importCatalog(this,checked);return "";},value->success())).show();
        }catch(Exception e){failed(e);}}).show()).show();
    }
    @Override protected void onSaveInstanceState(Bundle out){out.putString("pending",pending);super.onSaveInstanceState(out);}
    @Override protected void onDestroy(){destroyed=true;worker.shutdown();if(isFinishing())cleanPending();super.onDestroy();}
}
