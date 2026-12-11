package tj.aminjon.sadoi;

import android.content.*;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Creates only a new app-owned TXT in Downloads, with no storage permission. */
public final class JournalDownload {
    public static String save(Context context,String report)throws IOException{
        String name="SadoiTojik-Journal-"+new java.text.SimpleDateFormat("yyyyMMdd-HHmmss",java.util.Locale.ROOT).format(new java.util.Date())+"-"+java.util.UUID.randomUUID().toString().substring(0,8)+".txt";
        ContentResolver resolver=context.getContentResolver();ContentValues values=new ContentValues();
        values.put(MediaStore.Downloads.DISPLAY_NAME,name);values.put(MediaStore.Downloads.MIME_TYPE,"text/plain");values.put(MediaStore.Downloads.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/SadoiTojik");values.put(MediaStore.Downloads.IS_PENDING,1);
        Uri uri=null;boolean completed=false;
        try{
            uri=resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values);if(uri==null)throw new IOException("insert");
            try(OutputStream out=resolver.openOutputStream(uri,"w")){if(out==null)throw new IOException("stream");out.write(report.getBytes(StandardCharsets.UTF_8));}
            ContentValues publish=new ContentValues();publish.put(MediaStore.Downloads.IS_PENDING,0);if(resolver.update(uri,publish,null,null)<=0)throw new IOException("publish");
            completed=true;return "Download/SadoiTojik/"+name;
        }finally{if(uri!=null&&!completed)try{resolver.delete(uri,null,null);}catch(RuntimeException ignored){}}
    }
    private JournalDownload(){}
}
