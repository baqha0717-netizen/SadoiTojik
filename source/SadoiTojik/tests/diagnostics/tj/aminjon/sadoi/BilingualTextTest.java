package tj.aminjon.sadoi;
import java.util.*;
public final class BilingualTextTest {
    static int checks;
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args){
        for(String fallback:new String[]{"ru","tg"})for(int mode:new int[]{0,1,2})for(boolean oldFlag:new boolean[]{true,false}){
            List<BilingualText.Part> parts=BilingualText.prepare("Салом! Как дела? Ман хубам.",fallback,mode,TajikSymbols.ISOLATED,false,oldFlag);
            check(parts.size()==1&&parts.get(0).language.equals("tg"),"legacy mode cannot select removed voice");
            check(parts.get(0).text.contains("Салом")&&parts.get(0).text.contains("Ман хубам"),"Tajik text preserved");
        }
        check(BilingualText.prepare("","tg",1,1,false,false).isEmpty(),"empty input");
        check(BilingualText.prepare(null,"tg",1,1,false,false).isEmpty(),"null input");
        check(BilingualText.prepare("Соати 16:56","ru",2,1,false,true).get(0).text.equals("Соат шонздаҳу панҷоҳу шаш дақиқа"),"clock rule retained");
        check(BilingualText.prepare(" ","tg",1,1,false,false).get(0).text.equals("фосила"),"space navigation");
        check(BilingualText.prepare("\r\n","tg",1,1,false,false).get(0).text.equals("сатри нав"),"newline navigation");
        check(BilingualText.prepare("вопросительный знак","tg",1,1,false,false).get(0).text.equals("аломати савол"),"reader labels retained");
        check(BilingualText.prepare("🙂","tg",1,1,false,false).get(0).text.equals("рӯи каме хандон"),"edited emoji retained");
        check(BilingualText.prepare("Ӣ","tg",1,1,true,false).get(0).text.contains("ҳарфи калони ӣ"),"edited spelling retained");
        PronunciationRules rules=new PronunciationRules(Arrays.asList(new PronunciationRules.Rule("Алиф","санҷиш",true)));
        check(BilingualText.prepare("Алиф","tg",1,1,false,false,rules).get(0).text.equals("санҷиш"),"dictionary applies");
        check(!BilingualText.prepare("Алиф","tg",1,1,true,false,rules).get(0).text.contains("санҷиш"),"spelling bypasses dictionary");
        System.out.println("PASS "+checks+" Tajik-only text checks");
    }
}
