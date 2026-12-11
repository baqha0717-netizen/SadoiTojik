package tj.aminjon.sadoi;

import java.util.*;

public final class SymbolSelectionTest {
    private static int checks;
    private static void check(boolean value,String reason){checks++;if(!value)throw new AssertionError(reason);}
    private static String text(String raw,int mode,String excluded,boolean spell){return TajikSymbols.prepare(raw,mode,spell,SymbolPreferences.decode(excluded));}
    public static void main(String[] args){
        check(SymbolPreferences.normalize("#!#!").equals("!#"),"choices round-trip canonically");
        check(SymbolPreferences.change("!#",'!',true).equals("#"),"turning on one sign preserves other exclusions");
        check(SymbolPreferences.change("#",'@',false).equals("#@"),"turning off one sign adds exclusion");
        for(int mode=0;mode<2;mode++){
            check(text("!",mode,"!",false).isEmpty(),"disabled single sign is silent, including navigation");
            check(text("! #",mode,"!#",false).isEmpty(),"only excluded symbols complete silently");
            String mixed=text("!? # @",mode,"!#",false);
            check(!mixed.contains("аломати нидо")&&!mixed.contains("панҷара"),"excluded names absent");
            check(mixed.contains("аломати савол")&&mixed.contains("аломати почтаи электронӣ"),"allowed signs still named");
            String sentence=text("Салом, ҷаҳон! # Калима.",mode,",!#.",false);
            check(sentence.contains("Салом, ҷаҳон!")&&sentence.endsWith("Калима."),"sentence cues retained");
            check(!sentence.contains("вергул")&&!sentence.contains("аломати нидо")&&!sentence.contains("панҷара")&&!sentence.contains("нуқта"),"no excluded names in sentence");
            check(text("Салом#ҷаҳон",mode,"#",false).contains("Салом ҷаҳон"),"removing sign never joins words");
            check(text("восклицательный знак",mode,"!",false).isEmpty(),"whole screen-reader label suppressed");
            check(text("Текст восклицательный знак конец",mode,"!",false).contains("Текст"),"inline label retains surrounding text");
            check(!text("Текст восклицательный знак конец",mode,"!",false).contains("аломати нидо"),"inline label obeys choice");
            check(!text("@",mode,"#",false).isEmpty(),"unrelated symbol stays readable");
            check(text("!",mode,"!",true).contains("аломати нидо"),"explicit spelling remains available");
        }
        check(text("Салом!",TajikSymbols.ALL,"#",false).contains("аломати нидо"),"all mode keeps enabled inline sign");
        check(text("Салом!",TajikSymbols.ISOLATED,"#",false).equals("Салом!"),"isolated mode keeps inline pause without naming enabled sign");
        check(text("！",0,"!",false).contains("аломати нидо"),"width variants selected separately");
        check(text("👍🏽",0,"👍",false).isEmpty(),"complete skin-tone sequence removed with disabled base");
        check(text("Салом 👍🏽 ҷаҳон",0,"👍",false).equals("Салом ҷаҳон"),"emoji modifier never read as an orphan");
        check(text("...",0,"…",false).isEmpty(),"ASCII ellipsis obeys ellipsis choice");
        check(text("Салом...",0,"…",false).equals("Салом..."),"ellipsis pause retained");
        check(text("12,5 фоиз. Соати 14:30.",0,".,:",false).contains("дувоздаҳ бутуну аз даҳ панҷ"),"numeric semantics unchanged");
        check(text("12,5 фоиз. Соати 14:30.",0,".,:",false).contains("чордаҳу сӣ дақиқа"),"clock reading unchanged");
        check(text("25%",0,"%",false).contains("бисту панҷ")&&!text("25%",0,"%",false).contains("фоиз"),"percent sign excluded without deleting quantity");
        check(text("$25",0,"$",false).contains("бисту панҷ")&&!text("$25",0,"$",false).contains("доллар"),"currency glyph cannot be reinterpreted by backend");
        for(String invalid:new String[]{"а","a","7"," ","\n","\uD800","#hello"}){
            boolean rejected=false;try{SymbolPreferences.normalize(invalid);}catch(IllegalArgumentException e){rejected=true;}
            check(rejected,"backup rejects non-symbol input");check(SymbolPreferences.decode(invalid).isEmpty(),"damaged preferences safe to read");
        }
        StringBuilder all=new StringBuilder();
        for(int cp:TajikSymbols.catalog(false).keySet()){
            check(SymbolPreferences.configurable(cp),"catalog entry is configurable: "+Integer.toHexString(cp));
            check(TajikSymbols.catalog(true).get(cp)!=null,"catalog has both languages");
            String glyph=new String(Character.toChars(cp));
            check(text(glyph,0,glyph,false).isEmpty(),"every catalog sign can be silenced");
            check(!text(glyph,0,"",false).isEmpty(),"every catalog sign can be re-enabled");all.append(glyph);
        }
        Map<String,Object> settings=new HashMap<>();settings.put(SymbolPreferences.KEY,"#!#");
        check(SettingsSchema.validate(settings).get(SymbolPreferences.KEY).equals("!#"),"backup preserves selection");
        check(SettingsSchema.keys().contains(SymbolPreferences.KEY),"restore/reset includes selection key");
        List<BilingualText.Part> parts=BilingualText.prepare("# !", "tg",1,0,false,false,PronunciationRules.EMPTY,false,1,"#!");
        check(parts.isEmpty(),"real text preparation yields a silent request");
        check(SymbolPreferences.decode(all.toString()).size()==TajikSymbols.catalog(false).size(),"all-off fits bounded preferences");
        System.out.println("PASS "+checks+" per-symbol selection/Unicode/prosody/screen-reader labels/backup checks");
    }
}
