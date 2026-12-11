import tj.aminjon.sadoi.*;
import com.github.olga_yakovleva.rhvoice.TTSClient;
import org.json.*;
import java.util.*;

public final class Release070Test {
    static int checks;
    static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    interface Action{void run()throws Exception;}
    static void reject(Action action,String why)throws Exception{boolean rejected=false;try{action.run();}catch(IllegalArgumentException|JSONException expected){rejected=true;}check(rejected,why);}
    static final class Audio implements TTSClient {
        List<Short> values=new ArrayList<>();int rates;boolean reject;
        public boolean setSampleRate(int rate){rates++;return true;}
        public boolean playSpeech(short[] data){if(reject)return false;for(short s:data)values.add(s);return true;}
    }
    public static void main(String[] args)throws Exception{
        List<PronunciationRules.Rule> rules=Arrays.asList(new PronunciationRules.Rule("Тоҷикистон","То ҷи кис тон",true),new PronunciationRules.Rule("Калима\\мисол","калима",false));
        for(String encoded:Arrays.asList(DictionaryCodec.json(rules).toString(),DictionaryCodec.txt(rules),"\ufeff"+DictionaryCodec.txt(rules))){
            List<PronunciationRules.Rule> decoded=DictionaryCodec.decode(encoded);check(decoded.size()==2&&decoded.get(0).source.equals(rules.get(0).source)&&!decoded.get(1).enabled&&decoded.get(1).source.equals(rules.get(1).source),"roundtrip Unicode/escapes/disabled");
        }
        reject(()->DictionaryCodec.decode("{\"version\":2,\"entries\":[]}"),"future dictionary rejected");
        reject(()->DictionaryCodec.decode("{\"version\":1,\"entries\":[{\"source\":42,\"replacement\":\"а\",\"enabled\":true}]}"),"coercion rejected");
        reject(()->DictionaryCodec.decode("#sadoi-dict-v1\nкалима\tовоз\tperhaps"),"TXT boolean strict");
        reject(()->DictionaryCodec.decode("#sadoi-dict-v1\nкалима\\q\tовоз\ttrue"),"unknown escape rejected");
        reject(()->DictionaryCodec.decode("#sadoi-dict-v1\nсалом\tовоз\ttrue\nСАЛОМ\tдигар\ttrue"),"duplicates rejected case-insensitively");
        List<PronunciationRules.Rule> full=new ArrayList<>();for(int i=0;i<200;i++)full.add(new PronunciationRules.Rule("калима"+i,"овоз",true));
        check(DictionaryCodec.decode(DictionaryCodec.json(full).toString()).size()==200,"all 200 preserved");
        List<PronunciationRules.Rule> more=Arrays.asList(new PronunciationRules.Rule("нав","овоз",true));
        check(DictionaryCodec.merge(full,more,false).size()==201,"expanded dictionaries accept more than 200 rules");
        List<PronunciationRules.Rule> incoming=Arrays.asList(new PronunciationRules.Rule("ТОҶИКИСТОН","нав",false));
        check(DictionaryCodec.conflicts(rules,incoming)==1,"conflicts counted");
        check(DictionaryCodec.merge(rules,incoming,false).get(0).replacement.equals(rules.get(0).replacement),"keep conflict");
        check(!DictionaryCodec.merge(rules,incoming,true).get(0).enabled,"replace conflict preserves disabled");
        Map<String,Object> map=new LinkedHashMap<>();map.put("rate",100);map.put("voice",LanguagePolicy.FIRDAVS);check(SettingsSchema.validate(map).size()==2,"valid settings");
        for(String forbidden:Arrays.asList("text","diagnostic_id","cache","unknown")){Map<String,Object> bad=new HashMap<>();bad.put(forbidden,"secret");reject(()->SettingsSchema.validate(bad),"no document/path import");}
        Map<String,Object> bad=new HashMap<>();bad.put("rate",0);reject(()->SettingsSchema.validate(bad),"rate bounds");bad.put("rate",100.5);reject(()->SettingsSchema.validate(bad),"fraction rejected");bad.put("rate","100");reject(()->SettingsSchema.validate(bad),"numeric string rejected");
        check(!RequestGuard.cancelled(1,1,false,true,"B","B"),"new request survives delayed preference notification");
        check(RequestGuard.cancelled(1,1,false,true,"A","B"),"old followed voice cancelled");
        check(!RequestGuard.cancelled(1,1,false,false,"A","B"),"explicit client voice preserved");
        check(RequestGuard.cancelled(1,2,false,false,"A","A"),"stop generation cancels");
        check(RequestGuard.cancelled(1,1,true,false,"A","A"),"destroy cancels");
        String styled=SpeechStyle.ssml("Салом, ҷаҳон. Соат: ҳозир!",180,60,100,80,100);
        check(styled.contains(",<break time=\"60ms\"/>")&&styled.contains(".<break time=\"100ms\"/>")&&styled.contains(":<break time=\"80ms\"/>"),"punctuation pauses");
        check(!SpeechStyle.ssml("12,5 14:30 31.10.2026 https://example.com/a.b www.example.tj mail@example.tj",180,60,100,80,100).contains("<break"),"numbers links mail protected");
        check(!SpeechStyle.ssml("и т. д. имрӯз",180,60,100,80,100).contains("<break"),"abbreviation protected");
        check(SpeechStyle.ssml("Салом.\n\nҷаҳон",300,60,100,80,100).equals("<speak>Салом.<break time=\"300ms\"/>ҷаҳон</speak>"),"no stacked sentence/paragraph pause");
        check(SpeechStyle.ssml("Салом!",180,0,100,0,150).contains("150ms"),"pause coefficient");
        check(!SpeechStyle.ssml("<break time=\"9s\"/>",180,60,100,80,100).contains("<break time=\"9s\""),"SSML injection escaped");
        for(String key:Arrays.asList("fast","study","slow","book"))check(SettingsSchema.validate(ReadingProfile.preset(key)).size()==10,"preset schema");
        PcmProcessor p=new PcmProcessor(24000);int max=0;for(int i=0;i<24000;i++)max=Math.max(max,Math.abs((int)p.sample((short)(i%2==0?32767:-32768))));check(max<=29204,"bounded symmetric output");
        p=new PcmProcessor(24000);boolean zero=true;for(int i=0;i<24000;i++)zero&=p.sample((short)0)==0;check(zero,"silence stays silence");
        Audio untouched=new Audio();PcmStream bypass=new PcmStream(untouched,false,false);bypass.setSampleRate(24000);bypass.beginPart(false);bypass.playSpeech(new short[]{-32768,-1,0,1,32767});bypass.endPart(false);check(untouched.values.equals(Arrays.asList((short)-32768,(short)-1,(short)0,(short)1,(short)32767)),"original PCM exact");
        Audio joined=new Audio();PcmStream stream=new PcmStream(joined,false,true);stream.setSampleRate(24000);stream.beginPart(false);
        for(int i=0;i<10;i++){short[] chunk=new short[37];Arrays.fill(chunk,(short)1000);check(stream.playSpeech(chunk),"short streaming chunks");}stream.endPart(true);
        check(joined.values.size()==370&&joined.values.get(369)==0,"tail retained and boundary faded without loss");
        stream.beginPart(true);short[] next=new short[370];Arrays.fill(next,(short)-1000);stream.playSpeech(next);stream.endPart(false);
        check(joined.values.size()==740&&Math.abs(joined.values.get(370))<20&&joined.values.get(739)==-1000,"next head only faded, final tail preserved");
        Audio rejected=new Audio();PcmStream stopped=new PcmStream(rejected,true,true);stopped.setSampleRate(24000);rejected.reject=true;check(!stopped.playSpeech(new short[500])&&!stopped.playSpeech(new short[500]),"rejection permanently stops stream");
        System.out.println("PASS "+checks+" release 070 codec/cancellation/pause/PCM checks");
    }
}
