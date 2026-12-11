package tj.aminjon.sadoi;
import java.util.*;

public final class PronunciationRulesTest {
    static int checks;
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    static PronunciationRules.Rule rule(String a,String b){return new PronunciationRules.Rule(a,b,true);}
    static void invalid(Runnable test,String why){boolean threw=false;try{test.run();}catch(IllegalArgumentException e){threw=true;}check(threw,why);}
    public static void main(String[] args){
        PronunciationRules rules=new PronunciationRules(Arrays.asList(rule("Насриддин","Нас риддин"),rule("ДМТ","донишгоҳ")));
        check(rules.apply("Салом, Насриддин!").equals("Салом, Нас риддин!"),"whole-word substitution");
        check(rules.apply("НАСРИДДИН").equals("Нас риддин"),"case-insensitive match");
        check(rules.apply("Насриддинов").equals("Насриддинов"),"do not rewrite suffixes");
        check(rules.apply("_Насриддин").equals("_Насриддин"),"do not rewrite identifier suffix");
        check(rules.apply("Насриддин2").equals("Насриддин2"),"digit boundary");
        check(rules.apply("Насриддин\u0301").equals("Насриддин\u0301"),"combining mark boundary");
        PronunciationRules phrases=new PronunciationRules(Arrays.asList(rule("Амин","кӯтоҳ"),rule("Амин Ҷон","Аминҷон")));
        check(phrases.apply("Амин Ҷон ва Амин").equals("Аминҷон ва кӯтоҳ"),"longest phrase wins");
        check(phrases.apply("Амин\u00a0Ҷон").equals("Аминҷон"),"nonbreaking phrase whitespace");
        check(new PronunciationRules(Arrays.asList(rule("и\u0304","дароз"))).apply("ӣ").equals("дароз"),"NFC source and text");
        check(new PronunciationRules(Arrays.asList(rule("абв","$1\\foo"))).apply("абв").equals("$1\\foo"),"replacement metacharacters literal");
        check(new PronunciationRules(Arrays.asList(rule("а.б","дуруст"))).apply("ахб а.б").equals("ахб дуруст"),"pattern metacharacters literal");
        PronunciationRules chained=new PronunciationRules(Arrays.asList(rule("алфа","бета"),rule("бета","гамма")));
        check(chained.apply("алфа бета").equals("бета гамма"),"no recursive replacement");
        check(new PronunciationRules(Arrays.asList(new PronunciationRules.Rule("салом","дигар",false))).apply("салом").equals("салом"),"disabled rule ignored");
        check(PronunciationRules.EMPTY.apply("Салом").equals("Салом"),"empty dictionary preserves text");
        invalid(()->new PronunciationRules(Arrays.asList(rule("салом","а"),rule("САЛОМ","б"))),"duplicate rejected");
        invalid(()->rule("!?","а"),"source needs a letter");invalid(()->rule("а"," "),"empty replacement rejected");
        invalid(()->rule(String.join("",Collections.nCopies(121,"а")),"а"),"source length bounded");
        List<PronunciationRules.Rule> many=new ArrayList<>();for(int i=0;i<=PronunciationRules.MAX_RULES;i++)many.add(rule("калима"+i,"овоз"));invalid(()->new PronunciationRules(many),"dictionary size bounded");
        List<BilingualText.Part> p=BilingualText.prepare("ДМТ","ru",0,1,false,true,rules);
        check(p.size()==1&&p.get(0).language.equals("tg")&&p.get(0).text.trim().equals("донишгоҳ"),"dictionary overrides built-in abbreviation and language hint");
        p=BilingualText.prepare("Привет Насриддин","ru",0,1,false,true,rules);
        check(p.size()==1&&p.get(0).language.equals("tg")&&p.get(0).text.equals("Привет Нас риддин"),"custom name applies in Tajik-only text");
        p=BilingualText.prepare("Насриддин","ru",1,1,true,true,rules);
        check(!p.get(0).text.contains("Нас риддин"),"character reading bypasses dictionary");
        p=BilingualText.prepare("Салом.\n\nМан хубам.","ru",0,1,false,true,rules);
        check(p.size()==1&&p.get(0).text.contains("\n\n"),"paragraph boundary kept under Russian locale");
        PronunciationRules initials=new PronunciationRules(Arrays.asList(rule("А. Ҷон","Аминҷон")));
        p=BilingualText.prepare("А. Ҷон","ru",0,1,false,true,initials);
        check(p.size()==1&&p.get(0).text.trim().equals("Аминҷон"),"initials phrase not split at protected punctuation");
        check(SpeechStyle.ssml("Салом.\n\nТоҷикистон!",180).contains("<break time=\"180ms\"/>"),"paragraph breath added");
        check(!SpeechStyle.ssml("Салом.\n\nТоҷикистон!",0).contains("<break"),"extra pause can be off");
        check(SpeechStyle.ssml("а\r\n \r\nб",999).contains("800ms"),"pause bounded and CRLF normalized");
        check(SpeechStyle.ssml("<voice>&\u0000",180).equals("<speak>&lt;voice&gt;&amp;</speak>"),"XML escaped and invalid control removed");
        check(!SpeechStyle.ssml("Салом? Хуб!",180).contains("<break"),"native sentence intonation retained");
        System.out.println("PASS "+checks+" dictionary and speech-style checks");
    }
}
