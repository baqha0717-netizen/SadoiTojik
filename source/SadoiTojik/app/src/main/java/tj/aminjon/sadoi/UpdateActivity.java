package tj.aminjon.sadoi;

import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import java.io.File;
import java.io.InterruptedIOException;
import java.util.concurrent.*;

public final class UpdateActivity extends SimpleActivity {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private Future<?> operation;private volatile boolean destroyed;private volatile int generation;private boolean busy,pendingInstall;
    private TextView status,notes;private ProgressBar progress;private Button check,download,install;
    private GitHubUpdates.Release release;private File apk;
    private String t(String ru,String tg,String en,String fa){return UiLanguage.choose(this,ru,tg,en,fa);}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);page(t("Обновления GitHub","Навсозиҳои GitHub","GitHub updates","به‌روزرسانی‌های GitHub"));
        label(tr("Версия ","Нусхаи ")+AppVersion.NAME,false);
        label(t("Проверка и скачивание обращаются к GitHub только за сведениями о версии и APK. Для чтения интернет не нужен. Установку подтверждаете вы в Android.","Санҷиш ва боргирӣ аз GitHub танҳо маълумоти нусха ва APK-ро мегиранд. Барои хондан интернет лозим нест. Насбро худатон дар Android тасдиқ мекунед.","Checking and downloading contact GitHub for release information and APK files. Reading still works offline. You confirm installation in Android.","بررسی و دانلود فقط برای اطلاعات نسخه و فایل APK به GitHub وصل می‌شوند. خواندن همچنان آفلاین کار می‌کند. نصب را خودتان در Android تأیید می‌کنید."),false);
        body.addView(ScreenUi.toggle(this,t("Проверять при открытии приложения, не чаще раза в сутки","Ҳангоми кушодани барнома санҷидан, на бештар аз як бор дар рӯз","Check when the app opens, at most once a day","بررسی هنگام باز شدن برنامه، حداکثر روزی یک‌بار"),getSharedPreferences("sadoi",0).getBoolean("check_updates",true),(b,on)->getSharedPreferences("sadoi",0).edit().putBoolean("check_updates",on).apply()));
        status=label(t("Подготовка проверки…","Омодасозии санҷиш…","Preparing to check…","در حال آماده‌سازی بررسی…"),false);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);progress.setVisibility(View.GONE);progress.setMinHeight(dp(48));body.addView(progress);
        check=button(t("Проверить обновления","Санҷиши навсозӣ","Check for updates","بررسی به‌روزرسانی"),this::check);
        download=button(t("Скачать обновление","Боргирии навсозӣ","Download update","دانلود به‌روزرسانی"),this::download);download.setEnabled(false);
        install=button(t("Установить проверенный APK","Насби APK-и санҷидашуда","Install verified APK","نصب APK تأییدشده"),this::install);install.setEnabled(false);
        button(t("Отменить проверку или скачивание","Бекор кардани санҷиш ё боргирӣ","Cancel check or download","لغو بررسی یا دانلود"),()->{generation++;if(operation!=null)operation.cancel(true);busy=false;check.setEnabled(true);download.setEnabled(release!=null);progress.setVisibility(View.GONE);status.setText(t("Операция отменена","Амал бекор шуд","Operation cancelled","عملیات لغو شد"));});
        button(t("Открыть страницу GitHub","Кушодани саҳифаи GitHub","Open GitHub release page","باز کردن صفحهٔ نسخه در GitHub"),()->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(UpdatePolicy.PAGE)));}catch(RuntimeException e){notice(t("Нет приложения для открытия ссылки","Барнома барои кушодани пайванд нест","No app can open this link","برنامه‌ای برای باز کردن پیوند موجود نیست"));}});
        notes=label("",false);notes.setTextIsSelectable(true);check();
    }
    private void result(int ticket,Runnable action){runOnUiThread(()->{if(!destroyed&&ticket==generation)action.run();});}
    private void check(){
        if(busy)return;final int ticket=++generation;busy=true;check.setEnabled(false);download.setEnabled(false);install.setEnabled(false);release=null;apk=null;
        status.setText(t("Проверяю GitHub…","Санҷиши GitHub…","Checking GitHub…","در حال بررسی GitHub…"));notes.setText("");
        operation=worker.submit(()->{try{GitHubUpdates.Release found=GitHubUpdates.check();if(Thread.currentThread().isInterrupted())return;result(ticket,()->{busy=false;check.setEnabled(true);release=found;
            if(found==null)status.setText(t("Установлена последняя версия","Нусхаи охирин насб шудааст","You have the latest version","آخرین نسخه نصب است"));
            else{status.setText(t("Доступна версия ","Нусхаи дастрас: ","Available version: ","نسخهٔ موجود: ")+found.tag);notes.setText(found.notes);download.setEnabled(true);}
        });}catch(Exception error){failed(error,ticket);}});
    }
    private void download(){
        if(busy||release==null)return;final int ticket=++generation;busy=true;check.setEnabled(false);download.setEnabled(false);install.setEnabled(false);progress.setVisibility(View.VISIBLE);progress.setProgress(0);
        status.setText(t("Скачиваю APK…","Боргирии APK…","Downloading APK…","در حال دانلود APK…"));GitHubUpdates.Release selected=release;
        operation=worker.submit(()->{try{File file=GitHubUpdates.download(this,selected,(done,total)->result(ticket,()->{int percent=(int)(done*100/total);progress.setProgress(percent);progress.setContentDescription(t("Скачивание: ","Боргирӣ: ","Download: ","دانلود: ")+percent+"%");}));if(Thread.currentThread().isInterrupted())return;result(ticket,()->{busy=false;apk=file;check.setEnabled(true);download.setEnabled(true);install.setEnabled(true);progress.setVisibility(View.GONE);status.setText(t("APK проверен: контрольная сумма, пакет и подпись совпадают. Нажмите «Установить проверенный APK».","APK санҷида шуд: ҳеш, баста ва имзо мувофиқанд. «Насби APK-и санҷидашуда»-ро пахш кунед.","APK verified: checksum, package and signing certificate match. Tap “Install verified APK”.","APK تأیید شد: مجموع بررسی، بسته و گواهی امضا مطابقت دارند. «نصب APK تأییدشده» را بزنید."));});}catch(Exception error){failed(error,ticket);}});
    }
    private void failed(Exception error,int ticket){
        if(error instanceof InterruptedIOException||Thread.currentThread().isInterrupted())return;
        String code=error instanceof GitHubUpdates.Failure?((GitHubUpdates.Failure)error).code:"network";
        result(ticket,()->{busy=false;check.setEnabled(true);download.setEnabled(release!=null);progress.setVisibility(View.GONE);
            if("private_or_missing".equals(code))status.setText(t("GitHub не открыл доступ к релизу: репозиторий закрыт или ещё нет опубликованной версии. Откройте страницу GitHub.","GitHub релизро дастрас накард: анбор пӯшида аст ё нусха ҳанӯз нашр нашудааст. Саҳифаи GitHub-ро кушоед.","GitHub did not provide the release: the repository is private or no release is published yet. Open the GitHub page.","GitHub نسخه را ارائه نکرد: مخزن خصوصی است یا هنوز نسخه‌ای منتشر نشده. صفحهٔ GitHub را باز کنید."));
            else if("rate_limit".equals(code))status.setText(t("GitHub временно ограничил запросы. Попробуйте позже.","GitHub дархостҳоро муваққатан маҳдуд кард. Баъдтар кӯшиш кунед.","GitHub temporarily limited requests. Try again later.","GitHub موقتاً درخواست‌ها را محدود کرده است. بعداً تلاش کنید."));
            else if("signature".equals(code)||"package".equals(code)||"checksum".equals(code)||"metadata".equals(code)||"untrusted_url".equals(code))status.setText(t("Проверка обновления не пройдена. Установка заблокирована; повторите проверку позже.","Навсозӣ аз санҷиш нагузашт. Насб баста шуд; баъдтар такрор кунед.","Update verification failed. Installation is blocked; check again later.","تأیید به‌روزرسانی ناموفق بود. نصب مسدود شد؛ بعداً دوباره بررسی کنید."));
            else status.setText(t("Не удалось получить обновление. Проверьте интернет и свободное место; чтение продолжает работать офлайн.","Навсозӣ гирифта нашуд. Интернет ва ҷойи холиро санҷед; хондан офлайн кор мекунад.","Could not get the update. Check your internet connection and free space; reading still works offline.","دریافت به‌روزرسانی ممکن نشد. اینترنت و فضای خالی را بررسی کنید؛ خواندن همچنان آفلاین کار می‌کند."));
        });
    }
    private void install(){
        if(apk==null||!apk.isFile())return;
        try{
            if(!getPackageManager().canRequestPackageInstalls()){
                pendingInstall=true;startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));return;
            }
            GitHubUpdates.validatePackage(this,apk);
            Uri uri=new Uri.Builder().scheme("content").authority(getPackageName()+".updates").appendPath("verified-update.apk").build();
            startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
        }catch(Exception error){install.setEnabled(false);status.setText(t("Не удалось открыть установку. Повторите скачивание или откройте страницу GitHub.","Насб кушода нашуд. Боргириро такрор кунед ё саҳифаи GitHub-ро кушоед.","Could not open the installer. Download again or open the GitHub page.","نصب‌کننده باز نشد. دوباره دانلود کنید یا صفحهٔ GitHub را باز کنید."));}
    }
    @Override protected void onResume(){super.onResume();if(pendingInstall){pendingInstall=false;if(getPackageManager().canRequestPackageInstalls())install();else status.setText(t("Разрешение установки не предоставлено. Его можно включить при следующем нажатии установки.","Иҷозати насб дода нашуд. Ҳангоми пахши навбатии насб онро фаъол карда метавонед.","Installation permission was not granted. You can enable it next time you tap Install.","مجوز نصب داده نشد. بار بعد که نصب را می‌زنید می‌توانید آن را فعال کنید."));}}
    @Override protected void onDestroy(){destroyed=true;generation++;if(operation!=null)operation.cancel(true);worker.shutdownNow();super.onDestroy();}
}
