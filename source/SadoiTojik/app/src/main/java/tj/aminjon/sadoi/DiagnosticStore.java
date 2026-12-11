package tj.aminjon.sadoi;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** Bounded private files. Exception messages and document content are never accepted. */
public final class DiagnosticStore {
    private static final Object LOCK=new Object();
    static final int EVENTS_LIMIT=65536,ISSUES_LIMIT=32768;
    private final File events,issues,last;
    public DiagnosticStore(File dir){events=new File(dir,"tts-diagnostics.log");issues=new File(dir,"tts-issues.log");last=new File(dir,"tts-last-engine-error.txt");}
    private static String clean(String s,int max){if(s==null)return "(null)";return s.replace('\r',' ').replace('\n',' ').substring(0,Math.min(max,s.length()));}
    private static String code(String s){return s!=null&&s.matches("[A-Z0-9_]{1,64}")?s:"DIAGNOSTIC_EVENT";}
    private static String stamp(){return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z",Locale.ROOT).format(new Date());}
    public static String safeThrowable(Throwable error){
        StringBuilder b=new StringBuilder(error.getClass().getName());
        appendFrames(b,error.getStackTrace());
        Throwable cause=error.getCause();if(cause!=null)b.append(" cause_type=").append(cause.getClass().getName());return b.toString();
    }
    public static String safeFrames(StackTraceElement[] frames){StringBuilder b=new StringBuilder();appendFrames(b,frames);return b.toString();}
    private static void appendFrames(StringBuilder b,StackTraceElement[] frames){
        for(int i=0;i<Math.min(8,frames.length);i++){
            StackTraceElement f=frames[i];b.append(" at ").append(token(f.getClassName())).append('.').append(token(f.getMethodName())).append(':').append(f.getLineNumber());
        }
    }
    private static String token(String s){return s!=null&&s.matches("[A-Za-z0-9_.$<>-]{1,220}")?s:"omitted";}
    public void event(boolean enabled,String stage,String metadata){if(!enabled)return;synchronized(LOCK){try{append(events,stamp()+" "+code(stage)+" "+clean(metadata,600)+"\n",EVENTS_LIMIT);}catch(IOException ignored){}}}
    public void issue(String stage,String metadata,boolean engine,boolean preserveRecent){synchronized(LOCK){try{
        String value=stamp()+" "+code(stage)+" "+clean(metadata,3000)+"\n";append(issues,value,ISSUES_LIMIT);
        long age=System.currentTimeMillis()-last.lastModified();
        if(engine&&(!preserveRecent||!last.exists()||last.length()==0||age<0||age>2000))atomic(last,value.getBytes(StandardCharsets.UTF_8));
    }catch(IOException ignored){}}}
    public String events(){synchronized(LOCK){return readQuiet(events,EVENTS_LIMIT);}}
    public String issues(){synchronized(LOCK){return readQuiet(issues,ISSUES_LIMIT);}}
    public String lastError(){synchronized(LOCK){return readQuiet(last,4096);}}
    public void clearJournal(){synchronized(LOCK){try{atomic(events,new byte[0]);atomic(issues,new byte[0]);}catch(IOException ignored){}}}
    public void clearLastError(){synchronized(LOCK){try{atomic(last,new byte[0]);}catch(IOException ignored){}}}
    private static String readQuiet(File f,int max){try{return new String(read(f,max),StandardCharsets.UTF_8);}catch(IOException e){return "DIAGNOSTIC_FILE_UNAVAILABLE type="+e.getClass().getSimpleName()+"\n";}}
    private static byte[] read(File f,int max)throws IOException{if(!f.isFile())return new byte[0];try(RandomAccessFile in=new RandomAccessFile(f,"r")){int n=(int)Math.min(max,in.length());byte[] b=new byte[n];in.seek(in.length()-n);in.readFully(b);return b;}}
    private static void append(File f,String line,int max)throws IOException{
        byte[] b=line.getBytes(StandardCharsets.UTF_8);
        if(f.length()+b.length>max){byte[] old=read(f,max);int from=Math.max(0,old.length-max/2);while(from<old.length&&old[from]!='\n')from++;atomic(f,Arrays.copyOfRange(old,Math.min(old.length,from+1),old.length));}
        try(FileOutputStream out=new FileOutputStream(f,true)){out.write(b);}
    }
    private static void atomic(File f,byte[] bytes)throws IOException{
        File tmp=new File(f.getParentFile(),f.getName()+".tmp");try(FileOutputStream out=new FileOutputStream(tmp)){out.write(bytes);}
        try{Files.move(tmp.toPath(),f.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(tmp.toPath(),f.toPath(),StandardCopyOption.REPLACE_EXISTING);}
    }
}
