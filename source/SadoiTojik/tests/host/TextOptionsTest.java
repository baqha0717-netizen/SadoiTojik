package tj.aminjon.sadoi;

import java.util.*;

public final class TextOptionsTest {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static void eq(String expected,String actual){check(expected.equals(actual),"expected ["+expected+"] got ["+actual+"]");}
    private static String prepared(String raw,int punctuation,boolean spell,boolean ignore,int mode){
        StringBuilder out=new StringBuilder();for(BilingualText.Part p:BilingualText.prepare(raw,"tg",1,punctuation,spell,false,PronunciationRules.EMPTY,ignore,mode))out.append(p.text);return out.toString();
    }
    public static void main(String[] args){
        String local="93 123 45 67";
        eq("нуҳ се як ду се чор панҷ шаш ҳафт",PhoneNumbers.prepare(local,PhoneNumbers.DIGITS));
        eq("наваду се саду бисту се чилу панҷ шасту ҳафт",PhoneNumbers.prepare(local,PhoneNumbers.GROUPED));
        eq("наваду се дувоздаҳ се чилу панҷ шасту ҳафт",PhoneNumbers.prepare(local,PhoneNumbers.PAIRS));
        eq("ҷамъ нуҳ нуҳ ду нуҳ се як ду се чор панҷ шаш ҳафт",PhoneNumbers.prepare("+992 (93) 123-45-67",0));
        eq("ҷамъ нуҳсаду наваду ду наваду се саду бисту се чилу панҷ шасту ҳафт",PhoneNumbers.prepare("+992 (93) 123-45-67",1));
        eq("сифр нуҳ наваду се дувоздаҳ сию чор панҷоҳу шаш",PhoneNumbers.prepare("09 93 12 34 56",1));
        eq("нуҳ се сифр панҷ сифр сифр як",PhoneNumbers.prepare("9305001",0));
        eq("наваду се сифр панҷоҳ сифр як",PhoneNumbers.prepare("9305001",2));
        eq(PhoneNumbers.prepare("+992 93 123 45 67",1),PhoneNumbers.prepare("+۹۹۲ ۹۳ ۱۲۳ ۴۵ ۶۷",1));
        for(String unchanged:new String[]{"03.11.2026","2026-11-03","03-11-2026","16:56:27","12,5","1 234 567","123 456 789","-123456789","AB123456789","123456789кг","123456789/2","https://x/123456789","1234567890123456","12345", "123 456", "Соли 2026"}){
            for(int mode=0;mode<3;mode++)eq(unchanged,PhoneNumbers.prepare(unchanged,mode));
        }
        check(PhoneNumbers.prepare("Телефон: 123 456 789",1).contains("саду бисту се"),"phone context overrides thousands ambiguity");
        eq("нуҳ се як ду се чор панҷ шаш ҳафт, як ду се чор панҷ шаш ҳафт",PhoneNumbers.prepare("931234567, 1234567",0));
        eq(PhoneNumbers.prepare(local,1),PhoneNumbers.prepare(local,99));
        for(String punctuation:new String[]{".",",","!","?",":",";"})eq(PhoneNumbers.prepare(local,1)+punctuation,PhoneNumbers.prepare(local+punctuation,1));
        eq("ҷамъ нуҳсаду наваду ду наваду се саду бисту се чилу панҷ шасту ҳафт.",PhoneNumbers.prepare("+992 (93) 123-45-67.",1));
        eq("+123 456 789 012 345 678",PhoneNumbers.prepare("+123 456 789 012 345 678",1));
        for(String emoji:new String[]{"😀","👍🏽","👨‍👩‍👧‍👦","🇹🇯","1️⃣","❤️","👩🏽‍💻",":-)",":(",";)","<3","улыбающееся лицо","эмодзи улыбающееся лицо"}){
            for(int punctuation=0;punctuation<2;punctuation++)for(boolean spell:new boolean[]{false,true})eq("",prepared(emoji,punctuation,spell,true,1));
            check(!prepared(emoji,0,false,false,1).isEmpty(),"disabled filter retains emoji reading "+emoji);
        }
        eq("Салом ҷаҳон",prepared("Салом😀ҷаҳон",1,false,true,1));
        check(prepared("Салом! 😀 Ҷаҳон?",0,false,true,1).contains("аломати"),"punctuation remains enabled");
        eq("семья",TajikEmotions.strip("семья"));
        eq("Новая Зеландия",TajikEmotions.strip("Новая Зеландия"));
        eq("",prepared("🫩",1,false,true,1));
        eq("https://example.com/:)",TajikEmotions.strip("https://example.com/:)"));
        check(!prepared("\n",0,true,true,1).isEmpty(),"spelling newline unaffected");
        for(int punctuation=0;punctuation<2;punctuation++)for(int mode=0;mode<3;mode++){
            String result=prepared("Рақам: +992 (93) 123-45-67 😀",punctuation,false,true,mode);
            check(!result.contains("табассум")&&!result.contains("ҷамъ ҷамъ")&&!result.contains("қавс")&&!result.contains("тире"),"phone formatting removed before symbol expansion");
        }
        check(prepared(local,1,true,false,2).contains("нуҳ. се."),"explicit spelling keeps digit order");
        Map<String,Object> settings=new HashMap<>();settings.put("ignore_emojis",true);settings.put("phone_number_mode",2);
        check(SettingsSchema.validate(settings).equals(settings),"new settings supported by backup schema");
        for(Object invalid:new Object[]{-1,3,1.5,"2",Double.NaN}){settings.put("phone_number_mode",invalid);boolean rejected=false;try{SettingsSchema.validate(settings);}catch(IllegalArgumentException e){rejected=true;}check(rejected,"invalid phone mode rejected");}
        System.out.println("PASS "+checks+" emoji filter/phone modes/number boundaries/backup schema checks");
    }
}
