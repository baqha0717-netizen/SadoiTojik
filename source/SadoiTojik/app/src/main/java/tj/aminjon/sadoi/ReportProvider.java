package tj.aminjon.sadoi;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

/** Private read-only report files; Android enforces temporary per-URI grants. */
public final class ReportProvider extends ContentProvider {
    public static final String AUTHORITY=AppIdentity.PACKAGE+".reports";
    private File file(Uri uri)throws FileNotFoundException{
        if(!AUTHORITY.equals(uri.getAuthority())||uri.getPathSegments().size()!=1)throw new FileNotFoundException("uri");
        String name=uri.getLastPathSegment();if(name==null||!name.matches("SadoiTojik-Report-[a-f0-9-]{36}\\.txt"))throw new FileNotFoundException("name");
        File file=new File(new File(getContext().getCacheDir(),"reports"),name);if(!file.isFile())throw new FileNotFoundException("missing");return file;
    }
    @Override public boolean onCreate(){return true;}
    @Override public String getType(Uri uri){return "text/plain";}
    @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{if(!"r".equals(mode))throw new FileNotFoundException("read_only");return ParcelFileDescriptor.open(file(uri),ParcelFileDescriptor.MODE_READ_ONLY);}
    @Override public Cursor query(Uri uri,String[] projection,String selection,String[] args,String sort){
        try{File file=file(uri);String[] columns=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;MatrixCursor c=new MatrixCursor(columns,1);Object[] values=new Object[columns.length];
            for(int i=0;i<columns.length;i++){if(OpenableColumns.DISPLAY_NAME.equals(columns[i]))values[i]=file.getName();else if(OpenableColumns.SIZE.equals(columns[i]))values[i]=file.length();}c.addRow(values);return c;
        }catch(FileNotFoundException e){return null;}
    }
    @Override public Uri insert(Uri uri,ContentValues values){throw new UnsupportedOperationException("read_only");}
    @Override public int update(Uri uri,ContentValues values,String selection,String[] args){throw new UnsupportedOperationException("read_only");}
    @Override public int delete(Uri uri,String selection,String[] args){throw new UnsupportedOperationException("read_only");}
}
