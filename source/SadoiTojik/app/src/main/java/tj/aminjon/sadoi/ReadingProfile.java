package tj.aminjon.sadoi;

import java.util.*;

/** Preset rate is for our preview client, never multiplied into external client rate. */
public final class ReadingProfile {
    public static Map<String,Object> preset(String name){
        int rate,comma,sentence,colon,paragraph;
        switch(name){
            case "fast":rate=135;comma=80;sentence=180;colon=120;paragraph=100;break;
            case "study":rate=90;comma=300;sentence=650;colon=450;paragraph=600;break;
            case "slow":rate=75;comma=400;sentence=800;colon=600;paragraph=800;break;
            case "book":rate=100;comma=180;sentence=400;colon=250;paragraph=400;break;
            default:throw new IllegalArgumentException("preset");
        }
        Map<String,Object> values=new LinkedHashMap<>();values.put("reading_preset",name);values.put("rate",rate);values.put("comma_pause",comma);values.put("sentence_pause",sentence);values.put("colon_pause",colon);values.put("paragraph_pause",paragraph);values.put("pause_scale",100);values.put("natural_phrasing",true);values.put("natural_pitch",true);values.put("punctuation_mode",TajikSymbols.ISOLATED);return values;
    }
    private ReadingProfile(){}
}
