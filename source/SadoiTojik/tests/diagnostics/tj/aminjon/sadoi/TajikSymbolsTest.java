package tj.aminjon.sadoi;

public final class TajikSymbolsTest {
    static int checks=0;
    static void check(boolean ok,String reason){checks++;if(!ok)throw new AssertionError(reason);}
    static String names(String text){return TajikSymbols.prepare(text,TajikSymbols.ALL,false);}
    public static void main(String[] args){
        check(names("!").equals("аломати нидо"),"single exclamation");
        check(names("?").equals("аломати савол"),"single question");
        check(names("!?").indexOf("аломати нидо")<names("!?").indexOf("аломати савол"),"each adjacent sign in order");
        check(names("Восклицательный знак").equals("аломати нидо"),"screen reader Russian label");
        check(names("вопросительный знак").equals("аломати савол"),"question label");
        check(names("точка с запятой").equals("нуқтавергул"),"long label precedence");
        check(names("открывающая квадратная скобка").equals("қавси мураббаи кушода"),"bracket label");
        check(names("Салом вопросительный знак").contains("Салом аломати савол"),"inline reader label");
        check(names("Выберите нижнее подчёркивание").contains("хатти поён"),"inline Russian yo spelling");
        check(names("точка отсчета").equals("точка отсчета"),"ordinary Russian phrase not translated");
        check(names("вопросительный знакочет").equals("вопросительный знакочет"),"word boundaries");
        check(names("Салом, ҷаҳон!").contains("Салом вергул,"),"embedded comma");
        check(names("Салом, ҷаҳон!").contains("аломати нидо!"),"keep prosody boundary");
        check(TajikSymbols.prepare("Салом, ҷаҳон!",TajikSymbols.ISOLATED,false).equals("Салом, ҷаҳон!"),"natural paragraph mode");
        check(TajikSymbols.prepare("!?",TajikSymbols.ISOLATED,false).contains("аломати савол"),"navigation still names signs");
        check(names("...").equals("сенуқта"),"ASCII ellipsis");
        check(names("Салом...").contains("сенуқта"),"embedded ellipsis");
        check(names("…").equals("сенуқта"),"Unicode ellipsis");
        check(names(" ").equals("фосила"),"space");check(names("\t").equals("табулятсия"),"tab");
        check(names("\r\n").equals("сатри нав"),"Windows newline");
        check(names("и\u0304").equals("ӣ"),"decomposed Tajik letter");
        check(names("Қ").equals("ҳарфи калони қе"),"Tajik capital letter");
        check(names("9").equals("нуҳ"),"single digit");
        check(names("A").startsWith("ҳарфи калони лотинии"),"Latin char navigation");
        check(names("♥").equals("дил"),"emoji symbol");
        check(names("❤️").contains("дил")&&!names("❤️").contains("юникод"),"variation selector not pronounced");
        check(names("🧬").startsWith("рамзи юникод"),"unknown symbol has Tajik fallback");
        check(names("α").startsWith("ҳарфи юникод"),"unknown alphabet has Tajik fallback");
        String spelled=TajikSymbols.prepare("а !",TajikSymbols.ISOLATED,true);
        check(spelled.contains("а.")&&spelled.contains("фосила.")&&spelled.contains("аломати нидо."),"explicit character reading");
        check(TajikSymbols.prepare("",TajikSymbols.ALL,false).isEmpty(),"empty input");
        for(int cp=33;cp<=126;cp++)if(!Character.isLetterOrDigit(cp))check(!TajikSymbols.character(cp).startsWith("рамзи юникод"),"named ASCII punctuation "+cp);
        check(LanguagePolicy.firdavs(LanguagePolicy.ROBOT),"old robotic voice uses Firdavs");
        System.out.println("PASS "+checks+" Tajik symbol checks; mapped code points="+TajikSymbols.mappedCount());
    }
}
