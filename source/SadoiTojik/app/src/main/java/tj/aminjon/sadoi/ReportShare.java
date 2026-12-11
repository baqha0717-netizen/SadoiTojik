package tj.aminjon.sadoi;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class ReportShare {
    public static void preview(Activity activity,String report,boolean tajik){
        ScrollView scroll=new ScrollView(activity);TextView text=new TextView(activity);int pad=Math.round(20*activity.getResources().getDisplayMetrics().density);text.setPadding(pad,pad,pad,pad);text.setTextSize(17);text.setTextIsSelectable(true);
        text.setText((UiLanguage.text(activity,"Отчёт содержит устройство, параметры голоса, клиентов и журнал. Прочитанный текст и словарь не включены. Получателя выбираете вы.\n\n","Ҳисобот дастгоҳ, танзимоти овоз, мизоҷон ва журналро дар бар мегирад. Матни хондашуда ва луғат дохил намешаванд. Қабулкунандаро худатон интихоб мекунед.\n\n"))+report);scroll.addView(text);
        new AlertDialog.Builder(activity).setTitle(UiLanguage.text(activity,"Просмотр отчёта","Пешнамоиши ҳисобот")).setView(scroll).setNegativeButton(UiLanguage.text(activity,"Отмена","Бекор кардан"),null).setPositiveButton(UiLanguage.text(activity,"Выбрать приложение","Интихоби барнома"),(d,w)->{
            try{
                File dir=new File(activity.getCacheDir(),"reports");if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("directory");
                File[] old=dir.listFiles();if(old!=null){Arrays.sort(old,Comparator.comparingLong(File::lastModified));for(int i=0;i<old.length;i++)if(old[i].lastModified()<System.currentTimeMillis()-86400000L||i<old.length-8)old[i].delete();}
                File file=new File(dir,"SadoiTojik-Report-"+UUID.randomUUID()+".txt");try(FileOutputStream out=new FileOutputStream(file)){out.write(report.getBytes(StandardCharsets.UTF_8));}
                Uri uri=new Uri.Builder().scheme("content").authority(ReportProvider.AUTHORITY).appendPath(file.getName()).build();
                Intent send=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT,"Садои тоҷик "+AppVersion.NAME+" — diagnostics").putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                send.setClipData(ClipData.newRawUri("diagnostic report",uri));activity.startActivity(Intent.createChooser(send,UiLanguage.text(activity,"Отправить отчёт","Фиристодани ҳисобот")));
            }catch(Exception e){DiagnosticLog.fault(activity,"REPORT_SHARE_FAILED",e);Toast.makeText(activity,UiLanguage.text(activity,"Не удалось открыть отправку. Сохраните или скопируйте отчёт.","Фиристодан нашуд. Ҳисоботро нигоҳ доред ё нусхабардорӣ кунед."),Toast.LENGTH_LONG).show();}
        }).show();
    }
    private ReportShare(){}
}
