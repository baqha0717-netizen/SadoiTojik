package tj.aminjon.sadoi;
import java.util.*;
public final class PhoneTailTest {
 static int n;static void eq(String expected,String actual){n++;if(!expected.equals(actual))throw new AssertionError("expected="+expected+" actual="+actual);}
 static String pair(int value){return value<10?"сифр "+TajikText.number(value):TajikText.number(value);}
 static String speech(String raw,int mode,int punctuation){List<BilingualText.Part> parts=BilingualText.prepare(raw,"tg",1,punctuation,false,false,PronunciationRules.EMPTY,false,mode,"");return parts.isEmpty()?"":parts.get(0).text;}
 public static void main(String[] args){
  eq("навад навад",PhoneNumbers.prepare("90-90",1));eq("ҳаштод панҷоҳу нуҳ",PhoneNumbers.prepare("80 59",1));
  eq("наваду се саду бисту се навад навад",PhoneNumbers.prepare("93 1239090",1));
  eq("наваду се саду бисту се навад навад",PhoneNumbers.prepare("93 123 909 0",1));
  eq("навад навад",PhoneNumbers.prepare("90\u201190",1));
  eq("сифр панҷ сифр нуҳ",PhoneNumbers.prepare("05 09",1));
  for(int tail=0;tail<10000;tail++){
   String raw="93123"+String.format(Locale.ROOT,"%04d",tail),ending=pair(tail/100)+" "+pair(tail%100);
   eq("нуҳ се як ду се "+ending,PhoneNumbers.prepare(raw,1));
   eq("наваду се дувоздаҳ се "+ending,PhoneNumbers.prepare(raw,2));
  }
  for(String prefix:new String[]{"123","1234","12345","123456","1234567","12345678","123456789","1234567890","12345678901"}){
   String number=prefix+"9090";
   String expected=TajikReading.digits(prefix)+" навад навад";
   if(prefix.length()==3)expected=TajikText.number(Long.parseLong(prefix))+" навад навад";
   eq(expected,PhoneNumbers.prepare(number,1));
  }
  for(int mode=0;mode<3;mode++)for(int punctuation=0;punctuation<2;punctuation++){
   eq("навад навад",speech("90-90",mode,punctuation));eq("ҳаштод панҷоҳу нуҳ",speech("80 59",mode,punctuation));
   eq("нуҳ ҳазору навад",speech("9090",mode,punctuation));
   for(String raw:new String[]{"93 1239090","93 123 90 90","93 123 909 0","93-123-90-90"})if(mode!=0)eq(mode==1?"наваду се саду бисту се навад навад":"наваду се дувоздаҳ се навад навад",speech(raw,mode,punctuation));
  }
  eq("нуҳ се як ду се нуҳ сифр нуҳ сифр",PhoneNumbers.prepare("931239090",0));
  eq("ҷамъ нуҳсаду наваду ду наваду се саду бисту се навад навад",PhoneNumbers.prepare("+992 (93) 1239090",1));
  eq(PhoneNumbers.prepare("+992 (93) 1239090",1),PhoneNumbers.prepare("+۹۹۲ (۹۳) ۱۲۳۹۰۹۰",1));
  for(String raw:new String[]{"12-05-26","2026-11-19","31.10.2026","9:09.0","90 - 90","90−90","-123456789","1 234 567","80 759","192.168.0.1","https://x/931239090","AB931239090","931239090кг"})for(int mode=0;mode<3;mode++)eq(raw,PhoneNumbers.prepare(raw,mode));
  String spell=TajikSymbols.prepare("90-90",0,true);n++;if(!spell.contains("нуҳ.")||!spell.contains("нимтире"))throw new AssertionError("explicit character spelling preserved");
  System.out.println("PASS "+n+" last-four-pairs/group-boundary/mode/leading-zero/date/time/identifier checks");
 }
}
