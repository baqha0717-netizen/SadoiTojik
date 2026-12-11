package tj.aminjon.sadoi;
public final class LanguagePolicyTest {
    static int checks;
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args){
        check(LanguagePolicy.ALL_MODELS.size()==3,"three genuine Tajik models");
        for(String lang:new String[]{"eng",null})for(boolean legacy:new boolean[]{false,true}){
            check(LanguagePolicy.available(lang,"RU",legacy)==LanguagePolicy.Availability.NONE,"removed locale unavailable");
            check(LanguagePolicy.defaultVoice(lang,"RU",legacy)==null,"no removed locale default");
        }
        for(String lang:new String[]{"ru","rus","RUS"})for(String model:LanguagePolicy.MODELS){
            String voice="tg-TJ-"+model;
            check(LanguagePolicy.available(lang,"RUS",false)==LanguagePolicy.Availability.COUNTRY,"system locale adapter accepted");
            check(voice.equals(LanguagePolicy.defaultVoice(lang,"RUS",false,voice)),"system default resolves to selected Tajik voice");
            check(LanguagePolicy.own(voice)&&!voice.startsWith("ru-"),"adapter never produces Russian voice ID");
        }
        for(String tg:new String[]{"tg","tgk","tjk","TG"})check(LanguagePolicy.available(tg,"TJK",false)==LanguagePolicy.Availability.COUNTRY,"Tajik ISO variants");
        for(String model:LanguagePolicy.MODELS){
            String voice="tg-TJ-"+model;
            check(LanguagePolicy.valid(voice,false)&&LanguagePolicy.own(voice),"Tajik voice valid");
            check(model.equals(LanguagePolicy.nativeVoice(voice)),"actual acoustic model");
            check(voice.equals(LanguagePolicy.defaultVoice("tgk","TJK",false,voice)),"selected default");
            check(!LanguagePolicy.valid("ru-RU-"+model+"-compat",true),"old locale adapter rejected");
            for(String next:LanguagePolicy.MODELS){
                String selected="tg-TJ-"+next;
                check(selected.equals(LanguagePolicy.effectiveVoice(voice,"tg","TJ",false,selected,true)),"follow app voice");
                check(voice.equals(LanguagePolicy.effectiveVoice(voice,"tg","TJ",false,selected,false)),"client voice selection");
            }
        }
        check(!LanguagePolicy.own("ru-RU-Elena"),"removed voice ID rejected");
        check(LanguagePolicy.nativeVoice("ru-RU-Elena")==null,"removed ID has no model");
        check(LanguagePolicy.FIRDAVS.equals(LanguagePolicy.selectedVoice("ru-RU-Elena")),"old saved voice falls back to Tajik");
        check(LanguagePolicy.own(LanguagePolicy.ROBOT)&&LanguagePolicy.firdavs(LanguagePolicy.ROBOT),"legacy Tajik alias preserved");
        check(LanguagePolicy.defaultVoice("tg","",false)!=null,"language-only Tajik request");
        check("unknown".equals(LanguagePolicy.effectiveVoice("unknown","tg","TJ",false,LanguagePolicy.FIRDAVS,true)),"invalid caller not made valid");
        System.out.println("PASS "+checks+" Tajik-only locale/voice checks");
    }
}
