package tj.aminjon.sadoi;
import java.util.*;
public final class OrthographyUpdateTest {
 private static int checks;
 private static void eq(String expected,String actual){checks++;if(!expected.equals(actual))throw new AssertionError("Expected ["+expected+"] got ["+actual+"]");}
 public static void main(String[] args){
  String[] letters="а б в г ғ д е ё ж з и ӣ й к қ л м н о п р с т у ӯ ф х ҳ ч ҷ ш ъ э ю я".split(" ");
  String[] names="а бе ве ге ғе де йэ йо же зе и ӣ йот ка қе ле ме не о пе ре се те у ӯ фе хе ҳе че ҷе ше сакта э йу йа".split(" ");
  for(int i=0;i<letters.length;i++){
   eq(names[i],TajikSymbols.character(letters[i].codePointAt(0)));
   eq("ҳарфи калони "+names[i],TajikSymbols.character(letters[i].toUpperCase(Locale.ROOT).codePointAt(0)));
  }
  eq("ӣ",TajikSymbols.prepare("и\u0304",TajikSymbols.ISOLATED,false));
  eq("ҳарфи калони йот",TajikSymbols.prepare("Й",TajikSymbols.ISOLATED,false));
  String[][] cases={
   {"8-уми март","ҳаштуми март"},{"23-юми феврал","бисту сеюми феврал"},
   {"30-юмин солгард","сиюмин солгард"},{"12-ум","дувоздаҳум"},
   {"1-ум","якум"},{"2-юм","дуюм"},{"3-юм","сеюм"},
   {"20-ум","бистум"},{"21-умин","бисту якумин"},{"33-юми","сию сеюми"},
   {"102-юм","саду дуюм"},{"103-юмин","саду сеюмин"},
   {"3-то себ","сето себ"},{"5-то китоб","панҷто китоб"},{"20-то","бистто"},
   {"30-то","сито"},{"100-то","садто"},
   {"۸-уми март","ҳаштуми март"},{"۳-то","сето"},
   {"8‑уми март","ҳаштуми март"},{"30‐юмин","сиюмин"},
   {"3-ЮМ","сеюм"},{"5-УМИН","панҷумин"}
  };
  for(String[] row:cases){
   eq(row[1],TajikReading.expand(row[0]));
   eq(row[1],TajikSymbols.prepare(row[0],TajikSymbols.ISOLATED,false));
   List<BilingualText.Part> parts=BilingualText.prepare(row[0],"tg",1,TajikSymbols.ISOLATED,false,false);
   eq(row[1],parts.get(0).text);
  }
  // Spelling must preserve original characters rather than expand ordinal meaning.
  String spelling=TajikSymbols.prepare("8-уми",TajikSymbols.ISOLATED,true);
  if(!spelling.contains("нимтире")||spelling.contains("ҳаштуми"))throw new AssertionError(spelling);checks++;
  eq("суҳбат, гурӯҳ, кӯҳ, муҳтарам",TajikReading.expand("суҳбат, гурӯҳ, кӯҳ, муҳтарам"));
  System.out.println("PASS "+checks+" official alphabet, numeric suffix, Unicode and preparation-path checks");
 }
}
