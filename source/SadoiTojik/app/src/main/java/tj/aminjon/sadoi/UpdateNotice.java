package tj.aminjon.sadoi;

import android.app.Activity;
import android.content.*;
import android.widget.Toast;
import java.lang.ref.WeakReference;

/** One small public metadata check per day while the app is opened; never a background installer. */
public final class UpdateNotice {
    public static void maybeCheck(Activity activity){
        android.content.SharedPreferences preferences=activity.getSharedPreferences("sadoi",0);
        long now=System.currentTimeMillis(),last=preferences.getLong("last_update_check",0);
        if(!preferences.getBoolean("check_updates",true)||(now>=last&&now-last<86400000L))return;
        preferences.edit().putLong("last_update_check",now).apply();WeakReference<Activity> reference=new WeakReference<>(activity);
        Thread worker=new Thread(()->{try{
            GitHubUpdates.Release release=GitHubUpdates.check();if(release==null||release.tag.equals(preferences.getString("announced_update","")))return;
            preferences.edit().putString("announced_update",release.tag).apply();Activity a=reference.get();if(a==null)return;
            a.runOnUiThread(()->{if(a.isFinishing()||a.isDestroyed())return;Toast.makeText(a,UiLanguage.choose(a,"Доступно обновление ","Навсозии дастрас: ","Update available: ","به‌روزرسانی موجود: ")+release.tag+UiLanguage.choose(a,". Откройте «Настройки → Обновления GitHub».",". «Танзимот → Навсозиҳои GitHub»-ро кушоед.",". Open Settings → GitHub updates.",". تنظیمات ← به‌روزرسانی‌های GitHub را باز کنید."),Toast.LENGTH_LONG).show();});
        }catch(Exception ignored){/* Offline speech must keep working without an update dialog. */}},"Sadoi-update-check");worker.setDaemon(true);worker.start();
    }
    private UpdateNotice(){}
}
