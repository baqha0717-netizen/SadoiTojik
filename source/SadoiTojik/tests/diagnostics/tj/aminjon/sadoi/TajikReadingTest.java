package tj.aminjon.sadoi;

public final class TajikReadingTest {
    static int checks;
    static void check(boolean value,String reason){checks++;if(!value)throw new AssertionError(reason);}
    static String read(String text){return TajikSymbols.prepare(text,TajikSymbols.ALL,false);}
    static String natural(String text){return TajikSymbols.prepare(text,TajikSymbols.ISOLATED,false);}
    public static void main(String[] args){
        check(TajikEmotions.mappedCount()>3000,"large offline Tajik emoji dictionary");
        check(read("😊").equals("рӯи хандон бо чашмони хандон"),"happy emotion");
        check(read("😢").equals("рӯи гирён"),"sad emotion");
        check(read("😡").equals("рӯи бадқавоқ"),"angry emotion");
        check(!read("😱😍😂").contains("юникод"),"fear love laughter");
        check(read("😊😢").equals("рӯи хандон бо чашмони хандон рӯи гирён"),"adjacent emotions remain separate");
        check(natural("Салом 😊").equals("Салом рӯи хандон бо чашмони хандон"),"inline emotion in natural punctuation mode");
        check(!read("👨‍👩‍👧‍👦").contains("юникод")&&read("👨‍👩‍👧‍👦").startsWith("оила"),"ZWJ family is one name");
        check(read("👍🏽").contains("ранги миёнаи пӯст"),"skin tone sequence");
        check(read("🇹🇯").equals("парчами Тоҷикистон"),"Tajikistan flag");
        check(read("🇷🇺").contains("Русия"),"country flag local name");
        check(!read("1️⃣").contains("юникод"),"keycap sequence");
        check(read("❤️").equals(read("❤")),"variation selector equivalent");
        check(read("‼⁉⌚⏰⭐▶").indexOf("юникод")<0,"BMP emoji and emotional punctuation named");
        check(!read("▶").contains("нохунак"),"display label quotes are not spoken as punctuation");
        check(TajikSymbols.prepare("👍🏽",TajikSymbols.ISOLATED,true).indexOf("ранги миёнаи пӯст")>0,"character mode retains composed emoji");
        check(read(":-)").equals("табассум"),"text smile");
        check(read(":'(").equals("гиря"),"text crying");
        check(read(";)").equals("чашмакзанӣ"),"text wink");
        check(natural("Салом:-)").equals("Салом табассум"),"smile after a word");
        check(natural("https://example.tj").equals("https://example.tj"),"URL untouched by smile detector");
        check(natural("эмодзи:)").contains("табассум"),"text smile next to Cyrillic");
        check(read("улыбающееся лицо с улыбающимися глазами").equals(read("😊")),"Russian reader emoji label");
        check(read("smiling face with smiling eyes").equals(read("😊")),"English reader emoji label");
        check(natural("Салом улыбающееся лицо с улыбающимися глазами").equals("Салом "+read("😊")),"inline reader label");
        check(natural("Он сказал любовь и семья").equals("Он сказал любовь и семья"),"ordinary Russian prose preserved");
        check(natural("смайлик грусть").equals("ғамгинӣ"),"prefixed mood label");
        check(natural("31.10.2026").equals("сию якуми октябри соли ду ҳазору бисту шаш"),"Tajik date");
        check(natural("2026-10-31").equals(natural("31.10.2026")),"ISO date");
        check(natural("29.02.2024").startsWith("бисту нуҳуми феврали"),"leap date");
        check(natural("29.02.2025").equals("29.02.2025"),"invalid calendar date not invented");
        check(natural("1.2.3").equals("1.2.3"),"software version not read as date");
        check(natural("192.168.0.1").equals("192.168.0.1"),"IP not a date or decimal");
        check(read("14:30").equals("соат чордаҳу сӣ дақиқа"),"clock before punctuation naming");
        check(natural("Соати 14:30").equals("Соат чордаҳу сӣ дақиқа"),"do not repeat clock prefix");
        check(natural("08:00").equals("соат расо ҳашт"),"whole hour");
        check(natural("16:56").equals("соат шонздаҳу панҷоҳу шаш дақиқа"),"reported clock uses соат");
        check(natural("Соат 16:56").equals("Соат шонздаҳу панҷоҳу шаш дақиқа"),"correct clock label not duplicated");
        check(natural("Соати 16:56").equals("Соат шонздаҳу панҷоҳу шаш дақиқа"),"legacy clock label corrected");
        check(natural("СОАТИ 16:56").equals("СОАТ шонздаҳу панҷоҳу шаш дақиқа"),"capitalized clock label preserved");
        check(natural("Соати\u00a016:56").startsWith("Соат"),"nonbreaking clock space");
        check(natural("соати корӣ").equals("соати корӣ"),"ordinary possessive phrase preserved");
        check(natural("соати дастӣ").equals("соати дастӣ"),"watch phrase preserved");
        check(natural("Соати 25:90").equals("Соати 25:90"),"invalid time not rewritten");
        check(TajikText.normalize("Соат 16:56").equals("соат шонздаҳу панҷоҳу шаш дақиқа"),"legacy frontend uses single clock label");
        check(TajikText.normalize("Соати 16:56").equals("соат шонздаҳу панҷоҳу шаш дақиқа"),"legacy frontend corrects clock label");
        check(natural("2:05").equals("соат дуву панҷ дақиқа"),"vowel-final two joins naturally");
        check(natural("3:05").equals("соат сею панҷ дақиқа"),"vowel-final three joins naturally");
        check(natural("22:05").equals("соат бисту дуву панҷ дақиқа"),"compound hour ending two");
        check(natural("23:05").equals("соат бисту сею панҷ дақиқа"),"compound hour ending three");
        check(natural("14:30:05").endsWith("панҷ сония"),"seconds");
        check(natural("25:90").equals("25:90"),"invalid clock preserved");
        check(read("12,5").equals("дувоздаҳ бутуну аз даҳ панҷ"),"decimal comma");
        check(read("−2.05").equals("манфӣ ду бутуну аз сад панҷ"),"negative decimal");
        check(natural("1 234,50").equals("як ҳазору дусаду сию чор бутуну аз сад панҷоҳ"),"grouped decimal");
        check(natural("١٢٫٥").contains("дувоздаҳ"),"Arabic digits accepted");
        check(natural("0012").equals("сифр сифр як ду"),"leading zero identifier");
        check(natural("123456789012345678901234").startsWith("як ду се"),"long numbers do not overflow");
        check(natural("+992 90 123 45 67").equals("ҷамъ нуҳ нуҳ ду нуҳ сифр як ду се чор панҷ шаш ҳафт"),"phone digits");
        check(natural("25км").equals("бисту панҷ километр"),"attached unit");
        check(natural("60 км/соат").equals("шаст километр дар як соат"),"compound unit");
        check(natural("5 м²").equals("панҷ метри мураббаъ"),"square metres");
        check(natural("ҶТ").equals("Ҷумҳурии Тоҷикистон"),"Tajik acronym");
        check(natural("Ғазал, қаҳрамон, ҷаҳон, ҳунар, рӯз, тоҷикӣ.").equals("Ғазал, қаҳрамон, ҷаҳон, ҳунар, рӯз, тоҷикӣ."),"Tajik letters and prose preserved");
        check(TajikSymbols.prepare("12:30",TajikSymbols.ALL,true).contains("дунуқта"),"spelling bypasses numeric expansion");
        check(TajikSymbols.prepare("31.10.2026",TajikSymbols.ALL,true).contains("нуқта"),"date spelling bypass");
        long start=System.nanoTime();StringBuilder big=new StringBuilder();for(int i=0;i<600;i++)big.append("Салом 😊 14:30. ");
        check(natural(big.toString()).contains("дақиқа"),"long reader input");
        check((System.nanoTime()-start)/1e9<8,"dictionary lookup remains bounded on long text");
        System.out.println("PASS "+checks+" emotion and Tajik reading checks; emoji names="+TajikEmotions.mappedCount());
    }
}
