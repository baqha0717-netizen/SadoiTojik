package android.util;
import java.io.*;
/** Host filesystem stand-in; Android atomic-write guarantees require device tests. */
public final class AtomicFile {
    private final File base,temp;public AtomicFile(File f){base=f;temp=new File(f+".new");}
    public FileOutputStream startWrite()throws IOException{return new FileOutputStream(temp);}
    public void finishWrite(FileOutputStream out)throws IOException{out.close();java.nio.file.Files.move(temp.toPath(),base.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);}
    public void failWrite(FileOutputStream out)throws IOException{out.close();temp.delete();}
}
