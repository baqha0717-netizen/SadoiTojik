package tj.aminjon.sadoi;
public final class DiagnosticLog {
 public static final String PACKAGE="tj.aminjon.sadoi",NONCE="test_nonce";
 static String reason="",last="",events="",fault="";static int generic;
 static void reset(){reason="";last="";events="";fault="";generic=0;}
 public static String nonce(String s){return s;}
 public static String localeToken(String s){return s==null?"null":s.matches("[A-Za-z]{0,3}")?s:"other";}
 public static void event(android.content.Context c,String stage,String data){events+=stage+" "+data+"\n";}
 public static void fault(android.content.Context c,String stage,Throwable t){fault=stage;}
 public static void problem(android.content.Context c,String stage,String data,boolean e,boolean p){reason=data;}
 public static void engineError(android.content.Context c,int code,String v){generic++;reason="generic";}
 public static void receipt(android.content.Context c,String id,String voice,String status,long bytes,int rate){last=status;}
}
