package tj.aminjon.sadoi;
import java.util.*;

public final class TimeDecimalTest {
 static int checks;static void same(String raw,String expected,String actual){checks++;if(!expected.equals(actual))throw new AssertionError(raw+": expected="+expected+" actual="+actual);}
 static String spoken(String raw){List<BilingualText.Part> parts=BilingualText.prepare(raw,"tg",1,TajikSymbols.ISOLATED,false,false,PronunciationRules.EMPTY,false,PhoneNumbers.GROUPED,"");return parts.isEmpty()?"":parts.get(0).text;}
 public static void main(String[] args){
  String[][] clocks={{"14:00","соат расо чордаҳ"},{"08:00","соат расо ҳашт"},{"00:00","соат расо сифр"},{"23:00","соат расо бисту се"},{"14:00:00","соат расо чордаҳ"},{"14:30","соат чордаҳу сӣ дақиқа"},{"14:30:05","соат чордаҳу сӣ дақиқа ва панҷ сония"},{"2:05","соат дуву панҷ дақиқа"}};
  for(String[] row:clocks){same(row[0],row[1],spoken(row[0]));same("legacy "+row[0],row[1],TajikText.normalize(row[0]));}
  same("label","Соат расо чордаҳ",spoken("Соати 14:00"));same("capital label","СОАТ расо чордаҳ",spoken("СОАТИ 14:00"));same("no repeated prefix","соат расо чордаҳ",spoken("соат 14:00"));
  same("exact seconds label","соат расо чордаҳ",spoken("соати 14:00:00"));same("NBSP label","Соат\u00a0расо чордаҳ",spoken("Соати\u00a014:00"));
  String[][] decimals={{"2,5","ду бутуну аз даҳ панҷ"},{"2.25","ду бутуну аз сад бисту панҷ"},{"2,005","ду бутуну аз ҳазор панҷ"},{"0,001","сифр бутуну аз ҳазор як"},{"0,0023","сифр бутуну аз даҳ ҳазор бисту се"},{"6,025","шаш бутуну аз ҳазор бисту панҷ"},{"12.50","дувоздаҳ бутуну аз сад панҷоҳ"},{"2,00","ду бутуну аз сад сифр"},{"1,00001","як бутуну аз сад ҳазор як"},{"0.000001","сифр бутуну аз миллион як"},{"0.000000001","сифр бутуну аз миллиард як"},{"2.000000000001","ду бутуну аз триллион як"}};
  for(String[] row:decimals){same(row[0],row[1],spoken(row[0]));same("legacy "+row[0],row[1],TajikText.normalize(row[0]));}
  same("negative minus sign","манфӣ ду бутуну аз сад панҷ",spoken("−2.05"));same("negative hyphen","манфӣ ду бутуну аз сад панҷ",spoken("-2.05"));same("negative whole","манфӣ чордаҳ",spoken("-14"));
  same("grouped decimal","як ҳазору дусаду сию чор бутуну аз сад панҷоҳ",spoken("1 234,50"));same("Arabic decimal","дувоздаҳ бутуну аз даҳ панҷ",spoken("١٢٫٥"));
  same("percent","ду бутуну аз сад бисту панҷ фоиз",TajikSymbols.prepare("2,25%",TajikSymbols.ALL,false));same("legacy percent","дувоздаҳ бутуну аз сад панҷоҳ фоиз",TajikText.normalize("12.50%"));
  String fallback="як вергул сифр сифр сифр сифр сифр сифр сифр сифр сифр сифр сифр сифр як";same("long fractional digits",fallback,spoken("1.0000000000001"));
  for(String raw:new String[]{"1.2.3","192.168.0.1","25:90","29.02.2025","соати корӣ"})same("preserve "+raw,raw,spoken(raw));
  same("date preserved","сию якуми октябри соли ду ҳазору бисту шаш",spoken("31.10.2026"));
  String spelled=TajikSymbols.prepare("14:00",TajikSymbols.ALL,true);if(!spelled.contains("дунуқта"))throw new AssertionError("spelling must still name colon");checks++;
  System.out.println("PASS "+checks+" time/decimal/precision/negative/date/spelling checks");
 }
}
