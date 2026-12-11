package tj.aminjon.sadoi;

import android.speech.tts.*;
import java.util.*;

/** Runs the real service, policy and monitored callback against host Android boundaries. */
public final class ServiceRoutingTest {
    private static int checks;
    private static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    private static final class Audio implements SynthesisCallback {
        int starts,bytes,done,errors,code,rate,firstSample,startResult,audioResult,doneResult;boolean finished,throwStart,wrongThread;
        final Thread synthesisThread=Thread.currentThread();String terminalOrder="";
        private void thread(){wrongThread|=Thread.currentThread()!=synthesisThread;}
        public int getMaxBufferSize(){return 8192;}
        public int start(int sr,int format,int channels){thread();starts++;rate=sr;if(throwStart)throw new IllegalStateException("test output start failure");return startResult;}
        public int audioAvailable(byte[] b,int o,int n){thread();if(audioResult!=0)return audioResult;if(bytes==0&&n>=2)firstSample=(short)((b[o]&255)|(b[o+1]<<8));bytes+=n;return 0;}
        public int done(){thread();done++;terminalOrder+="done;";finished=true;return doneResult;}
        public void error(){error(-3);}public void error(int c){thread();errors++;terminalOrder+="error;";code=c;finished=true;}
        public boolean hasStarted(){return starts>0;}public boolean hasFinished(){return finished;}
        public void rangeStart(int f,int s,int e){}
    }
    private static Audio request(TajikTtsService service,String voice,String language){
        DiagnosticLog.reset();Audio audio=new Audio();service.onSynthesizeText(new SynthesisRequest(voice,language,"RUS","PRIVATE_TEXT"),audio);return audio;
    }
    public static void main(String[] args){
        TajikTtsService service=new TajikTtsService();service.onCreate();
        try{
            for(Voice voice:service.onGetVoices())check(voice.getLocale().getLanguage().equals("tg"),"only Tajik voices advertised");
            check(LanguagePolicy.FIRDAVS.equals(service.onGetDefaultVoiceNameFor("ru","RU","")),"Russian system locale resolves to a Tajik voice");
            check(service.onIsLanguageAvailable("rus","RUS","")>=0,"system locale initialization no longer fails");
            Audio initial=request(service,null,"rus");check(initial.firstSample==250,"default 125 percent reaches real PCM callback");
            List<String> voices=new ArrayList<>();for(String name:LanguagePolicy.ALL_MODELS)voices.add("tg-TJ-"+name);voices.add(LanguagePolicy.ROBOT);
            for(boolean follow:new boolean[]{true,false}){
                service.getSharedPreferences("sadoi",0).edit().putString("voice",LanguagePolicy.FIRUZ).putBoolean("follow_app_voice",follow).apply();
                for(String voice:voices)for(String language:new String[]{"tg","tgk","tjk","ru","rus","en","",null}){
                    int before=FirdavsEngine.calls;Audio a=request(service,voice,language);
                    check(a.errors==0&&a.done==1&&a.starts==1&&a.bytes>0&&a.rate==24000,"explicit Tajik voice reaches PCM with stale locale");
                    check(FirdavsEngine.calls==before+1,"one native synthesis per request");
                    check((follow?"Firuz":LanguagePolicy.nativeVoice(voice)).equals(FirdavsEngine.lastModel),"selected or requested acoustic model preserved");
                    check(DiagnosticLog.generic==0,"successful request does not record engine error");
                }
            }
            for(String voice:new String[]{null,""}){
                Audio a=request(service,voice,"tgk");check(a.errors==0&&a.done==1,"language-only Tajik request remains valid");
                int before=FirdavsEngine.calls;a=request(service,voice,"eng");
                check(a.code==-8&&a.errors==1&&a.done==1&&a.bytes==0,"unsupported language-only request rejected and completed");
                check(FirdavsEngine.calls==before,"rejected request never reaches voice engine");
                check(DiagnosticLog.reason.contains("reason=unsupported_language")&&DiagnosticLog.generic==0,"detailed reason survives monitored callback");
                check(!DiagnosticLog.reason.contains("PRIVATE_TEXT")&&!DiagnosticLog.events.contains("PRIVATE_TEXT"),"no spoken text in diagnostics");
            }
            // Exact failure from the supplied report: TalkBack, no voice, rus/RUS.
            for(String selected:LanguagePolicy.ALL_MODELS)for(boolean follow:new boolean[]{true,false}){
                String selectedId="tg-TJ-"+selected;
                service.getSharedPreferences("sadoi",0).edit().putString("voice",selectedId).putBoolean("follow_app_voice",follow).apply();
                for(String language:new String[]{"ru","rus","RUS"})for(String name:new String[]{null,""}){
                    check(service.onLoadLanguage(language,"RUS","")>=0,"language loading accepts system locale adapter");
                    String resolved=service.onGetDefaultVoiceNameFor(language,"RUS","");
                    check(selectedId.equals(resolved),"system initialization chooses configured Tajik voice");
                    Voice advertised=null;for(Voice v:service.onGetVoices())if(v.getName().equals(resolved))advertised=v;
                    check(advertised!=null&&advertised.getLocale().getLanguage().equals("tg"),"resolved voice exists with genuine Tajik locale");
                    check(service.onLoadVoice(resolved)==0,"Android client can load the resolved voice");
                    int before=FirdavsEngine.calls;Audio a=request(service,name,language);
                    check(a.errors==0&&a.done==1&&a.bytes>0&&FirdavsEngine.calls==before+1,"reported null-voice request completes instead of error -8");
                    check(selected.equals(FirdavsEngine.lastModel),"system-locale adapter synthesizes selected Tajik model");
                    check(DiagnosticLog.reason.isEmpty()&&DiagnosticLog.events.contains("SYSTEM_LOCALE_BRIDGE"),"successful compatibility route has explicit diagnostic event");
                    Audio modern=request(service,resolved,"tgk");
                    check(modern.errors==0&&modern.done==1,"client request updated to Tajik locale remains valid");
                }
            }
            for(String voice:new String[]{"ru-RU-Elena","ru-RU-Firdavs-compat","Firdavs","unknown\nPRIVATE_TEXT"}){
                int before=FirdavsEngine.calls;Audio a=request(service,voice,"tg");
                check(a.code==-8&&a.errors==1&&FirdavsEngine.calls==before,"removed or invalid voice is not reactivated");
                check(DiagnosticLog.reason.contains("reason=invalid_voice")&&!DiagnosticLog.reason.contains(voice),"safe distinct invalid-voice reason");
                check(!DiagnosticLog.reason.contains("PRIVATE_TEXT")&&!DiagnosticLog.events.contains("PRIVATE_TEXT"),"untrusted voice ID not logged");
            }
            // Real request preparation uses persisted options, including requests
            // with no explicit voice from a Russian system locale.
            for(String selected:LanguagePolicy.ALL_MODELS)for(int mode=0;mode<3;mode++)for(int punctuation=0;punctuation<2;punctuation++){
                service.getSharedPreferences("sadoi",0).edit().putString("voice","tg-TJ-"+selected).putBoolean("follow_app_voice",true).putInt("phone_number_mode",mode).putInt("punctuation_mode",punctuation).putBoolean("ignore_emojis",true).apply();
                DiagnosticLog.reset();Audio a=new Audio();int before=FirdavsEngine.calls;
                service.onSynthesizeText(new SynthesisRequest(null,"rus","RUS","93 123 45 67 😀"),a);
                check(a.errors==0&&a.done==1&&a.bytes>0&&FirdavsEngine.calls==before+1,"phone and emoji options reach valid PCM route");
                check(PhoneNumbers.prepare("93 123 45 67",mode).equals(FirdavsEngine.lastText.trim()),"persisted mode controls exact text passed to acoustic engine");
                check(!DiagnosticLog.events.contains("93 123 45 67")&&!DiagnosticLog.reason.contains("93 123 45 67"),"phone number never written to diagnostics");
                before=FirdavsEngine.calls;Audio silent=new Audio();
                service.onSynthesizeText(new SynthesisRequest(null,"rus","RUS","👨‍👩‍👧‍👦"),silent);
                check(silent.errors==0&&silent.done==1&&silent.bytes==0&&FirdavsEngine.calls==before,"ignored emoji-only request completes silently without engine errors");
                service.getSharedPreferences("sadoi",0).edit().putBoolean("ignore_emojis",false).apply();
                Audio enabled=new Audio();service.onSynthesizeText(new SynthesisRequest(null,"rus","RUS","😀"),enabled);
                check(enabled.errors==0&&enabled.bytes>0&&FirdavsEngine.calls==before+1,"switching option off restores emoji speech on next request");
            }
            for(String model:LanguagePolicy.ALL_MODELS){
                service.getSharedPreferences("sadoi",0).edit().putString("voice","tg-TJ-"+model).putInt("punctuation_mode",0).putBoolean("ignore_emojis",false).putString(SymbolPreferences.KEY,"#!").apply();
                Audio selected=new Audio();service.onSynthesizeText(new SynthesisRequest(null,"rus","RUS","Салом! # @"),selected);
                check(selected.errors==0&&selected.bytes>0&&model.equals(FirdavsEngine.lastModel),"selected signs reach current acoustic model");
                check(!FirdavsEngine.lastText.contains("панҷара")&&!FirdavsEngine.lastText.contains("аломати нидо")&&FirdavsEngine.lastText.contains("аломати почтаи электронӣ"),"service applies individual exclusions");
                int before=FirdavsEngine.calls;Audio silent=new Audio();service.onSynthesizeText(new SynthesisRequest(null,"rus","RUS","#!"),silent);
                check(silent.errors==0&&silent.done==1&&silent.bytes==0&&FirdavsEngine.calls==before,"excluded-only utterance completes without engine error");
                service.getSharedPreferences("sadoi",0).edit().putString(SymbolPreferences.KEY,"").apply();
                Audio restored=new Audio();service.onSynthesizeText(new SynthesisRequest(null,"rus","RUS","!"),restored);
                check(restored.errors==0&&restored.bytes>0&&FirdavsEngine.lastText.contains("аломати нидо"),"changing choice takes effect on next external request");
            }
            for(String model:LanguagePolicy.ALL_MODELS)for(boolean follow:new boolean[]{true,false})for(int gain:new int[]{50,100,125,200}){
                service.getSharedPreferences("sadoi",0).edit().putString("voice","tg-TJ-"+model).putBoolean("follow_app_voice",follow).putInt("speech_volume",gain).apply();
                Audio result=request(service,null,"rus");
                check(result.errors==0&&result.done==1&&result.bytes==16&&result.rate==24000,"gain preserves duration, format and completion for external requests");
                check(result.firstSample==gain*2,"selected gain arrives exactly once in callback");
            }
            PronunciationRules.Rule common=new PronunciationRules.Rule("PRIVATE_TEXT","умумӣ",true),specific=new PronunciationRules.Rule("PRIVATE_TEXT","махсус",true);
            PronunciationCatalog catalog=new PronunciationCatalog(Arrays.asList(new PronunciationCatalog.Group("all","All","*",true,Arrays.asList(common)),new PronunciationCatalog.Group("firuz","Firuz",LanguagePolicy.FIRUZ,true,Arrays.asList(specific))));
            try{service.getSharedPreferences("sadoi",0).edit().putString(PronunciationStore.KEY,CatalogCodec.json(catalog).toString()).putBoolean("dictionary_enabled",true).putBoolean("follow_app_voice",false).apply();}catch(Exception e){throw new AssertionError(e);}
            Audio generic=request(service,LanguagePolicy.FIRDAVS,"tg");check(generic.done==1&&FirdavsEngine.lastText.trim().equals("умумӣ"),"common collection reaches real service frontend");
            Audio scoped=request(service,LanguagePolicy.FIRUZ,"tg");check(scoped.done==1&&FirdavsEngine.lastText.trim().equals("махсус"),"dictionary follows explicit requested voice when app-follow is disabled");
            Audio retired=request(service,LanguagePolicy.NEURAL,"tg");check(retired.done==1&&retired.rate==24000&&FirdavsEngine.lastModel.equals("Firdavs"),"retired identifier safely redirects to Firdavs");
            check(service.onGetVoices().stream().noneMatch(v->LanguagePolicy.NEURAL.equals(v.getName())),"removed voice never advertised");
            service.getSharedPreferences("sadoi",0).edit().putBoolean("tone_enabled",true).putInt("tone_bass",6).putInt("tone_brightness",3).putInt("tone_contrast",30).apply();
            Audio toned=request(service,LanguagePolicy.FIRDAVS,"tg");check(toned.done==1&&toned.bytes==generic.bytes&&toned.firstSample!=generic.firstSample,"real service applies tone before PCM callback");
            BuiltinEdits builtins=BuiltinEdits.EMPTY.change(BuiltinEdits.id("symbols","аломати нидо"),"хониши шахсӣ");
            BuiltinDictionaryStore.save(service,builtins);
            service.getSharedPreferences("sadoi",0).edit().putBoolean("follow_app_voice",false).apply();
            for(String model:LanguagePolicy.MODELS){Audio a=new Audio();service.onSynthesizeText(new SynthesisRequest("tg-TJ-"+model,"tg","TJ","!"),a);check(a.done==1&&FirdavsEngine.lastText.equals("хониши шахсӣ"),"built-in edit reaches each voice");}
            android.os.Bundle bypass=new android.os.Bundle();bypass.putBoolean(DiagnosticLog.PACKAGE+":skip_builtin_dictionary",true);
            Audio preview=new Audio();service.onSynthesizeText(new SynthesisRequest(LanguagePolicy.FIRDAVS,"tg","TJ","!").params(bypass,1),preview);check(FirdavsEngine.lastText.equals("аломати нидо"),"own preview can compare original without deleting edits");
            Audio outsider=new Audio();service.onSynthesizeText(new SynthesisRequest(LanguagePolicy.FIRDAVS,"tg","TJ","!").params(bypass,42),outsider);check(FirdavsEngine.lastText.equals("хониши шахсӣ"),"external app cannot bypass user's built-in edits");
            BuiltinDictionaryStore.save(service,BuiltinEdits.EMPTY);Audio reset=new Audio();service.onSynthesizeText(new SynthesisRequest(LanguagePolicy.FIRDAVS,"tg","TJ","!"),reset);check(FirdavsEngine.lastText.equals("аломати нидо"),"reset takes effect on next utterance");
            check(!DiagnosticLog.events.contains("хониши шахсӣ"),"diagnostics exclude built-in edit text");
            for(String model:LanguagePolicy.MODELS){
                for(String[] sample:new String[][]{{"14:00","соат расо чордаҳ"},{"14:00:00","соат расо чордаҳ"},{"2,05","ду бутуну аз сад панҷ"},{"-2.05","манфӣ ду бутуну аз сад панҷ"}}){
                    Audio a=new Audio();service.onSynthesizeText(new SynthesisRequest("tg-TJ-"+model,"tg","TJ",sample[0]),a);check(a.done==1&&FirdavsEngine.lastText.equals(sample[1]),"time and decimal fixes reach each native voice: "+model+" "+sample[0]);
                }
            }
            String[] exactHours={"сифр","як","ду","се","чор","панҷ","шаш","ҳафт","ҳашт","нуҳ","даҳ","ёздаҳ","дувоздаҳ","сездаҳ","чордаҳ","понздаҳ","шонздаҳ","ҳабдаҳ","ҳаждаҳ","нуздаҳ","бист","бисту як","бисту ду","бисту се"};
            for(String model:LanguagePolicy.MODELS)for(int hour=0;hour<24;hour++){
                String time=String.format(Locale.ROOT,"%02d:00",hour),expected="соат расо "+exactHours[hour];
                for(String source:new String[]{time,time+":00","соат "+time,"соати "+time,"соат "+time+":00","соати "+time+":00"}){
                    Audio audio=new Audio();service.onSynthesizeText(new SynthesisRequest("tg-TJ-"+model,"tg","TJ",source),audio);
                    check(expected.equals(FirdavsEngine.lastText)&&model.equals(FirdavsEngine.lastModel)&&audio.done==1&&audio.errors==0&&audio.bytes>0,"all exact hours, six input forms, each voice: "+model+" "+source);
                }
            }
            for(String model:LanguagePolicy.MODELS)for(int mode:new int[]{PhoneNumbers.GROUPED,PhoneNumbers.PAIRS}){
                service.getSharedPreferences("sadoi",0).edit().putInt("phone_number_mode",mode).apply();
                for(String[] sample:new String[][]{{"90-90","навад навад"},{"80 59","ҳаштод панҷоҳу нуҳ"},{"93 1239090","наваду се саду бисту се навад навад"}}){
                    String expectedSample=mode==PhoneNumbers.PAIRS&&sample[0].startsWith("93")?"наваду се дувоздаҳ се навад навад":sample[1];
                    Audio a=new Audio();service.onSynthesizeText(new SynthesisRequest("tg-TJ-"+model,"tg","TJ",sample[0]),a);
                    check(a.done==1&&a.errors==0&&FirdavsEngine.lastText.equals(expectedSample)&&model.equals(FirdavsEngine.lastModel),"number groups reach each voice: "+model+" "+sample[0]);
                }
                String expected=mode==PhoneNumbers.GROUPED?"нуҳ се як ду се навад навад":"наваду се дувоздаҳ се навад навад";
                Audio a=new Audio();service.onSynthesizeText(new SynthesisRequest("tg-TJ-"+model,"tg","TJ","931239090"),a);
                check(a.done==1&&a.errors==0&&FirdavsEngine.lastText.equals(expected),"last four spoken as pairs for each voice and mode");
            }
            // External engine users must receive a terminal callback after every
            // failure/cancellation, then be able to submit another utterance.
            service.getSharedPreferences("sadoi",0).edit().putBoolean("follow_app_voice",false).apply();
            for(String model:LanguagePolicy.MODELS)for(int failure=1;failure<=3;failure++){
                FirdavsEngine.failNext=failure;
                Audio broken=request(service,"tg-TJ-"+model,"tgk");
                check(broken.errors==1&&broken.code==-3&&broken.done==1&&"error;done;".equals(broken.terminalOrder),"native failure completes error then done for "+model+" stage "+failure);
                check(!broken.wrongThread&&"ERROR_-3".equals(DiagnosticLog.last)&&"VOICE_SYNTH_FAILED".equals(DiagnosticLog.fault),"native failure completion stays on synthesis thread with original diagnostic");
                Audio recovered=request(service,"tg-TJ-"+model,"tgk");
                check(recovered.errors==0&&recovered.done==1&&recovered.bytes>0&&!recovered.wrongThread,"next external request after native failure produces PCM");
            }
            for(int failure=0;failure<4;failure++){
                Audio rejected=new Audio();
                if(failure==0)rejected.startResult=-1;
                if(failure==1)rejected.audioResult=-1;
                if(failure==2)rejected.doneResult=-1;
                if(failure==3)rejected.throwStart=true;
                service.onSynthesizeText(new SynthesisRequest(LanguagePolicy.FIRDAVS,"tg","TJ","Салом"),rejected);
                check(rejected.done==1&&!rejected.wrongThread,"output rejection/exception still completes once on synthesis thread");
                check(failure==2?rejected.errors==0:rejected.errors==1,"output failure is reported once before completion");
                Audio next=request(service,LanguagePolicy.FIRUZ,"tgk");
                check(next.done==1&&next.errors==0&&next.bytes>0,"next voice works after output failure");
            }
            DiagnosticLog.reset();Audio preparation=new Audio();
            service.onSynthesizeText(new SynthesisRequest(LanguagePolicy.FIRDAVS,"tg","TJ",null),preparation);
            check(preparation.errors==1&&preparation.done==1&&"error;done;".equals(preparation.terminalOrder)&&"SYNTH_UNEXPECTED".equals(DiagnosticLog.fault),"preparation exception completes before returning to intermediary engine");
            check(request(service,LanguagePolicy.FIRDAVS,"tgk").bytes>0,"next utterance works after preparation exception");
            for(String model:LanguagePolicy.MODELS){
                FirdavsEngine.duringNext=()->service.onStop();
                Audio stopped=request(service,"tg-TJ-"+model,"tgk");
                check(stopped.done==1&&stopped.errors==1&&stopped.code==-2&&!stopped.wrongThread&&"CANCELLED".equals(DiagnosticLog.last),"stop completes once on synthesis thread for "+model);
                check(request(service,"tg-TJ-"+model,"tgk").bytes>0,"next request works after stop for "+model);
            }
            service.getSharedPreferences("sadoi",0).edit().putBoolean("follow_app_voice",true).putString("voice",LanguagePolicy.FIRDAVS).apply();
            FirdavsEngine.duringNext=()->service.getSharedPreferences("sadoi",0).edit().putString("voice",LanguagePolicy.FIRUZ).apply();
            Audio changed=request(service,LanguagePolicy.FIRDAVS,"tgk");
            check(changed.errors==1&&changed.code==-2&&changed.done==1&&"CANCELLED".equals(DiagnosticLog.last),"selection change closes old utterance before next voice");
            Audio changedNext=request(service,LanguagePolicy.FIRDAVS,"tgk");
            check(changedNext.errors==0&&changedNext.done==1&&changedNext.bytes>0&&"Firuz".equals(FirdavsEngine.lastModel),"next utterance uses newly selected voice");
            System.out.println("PASS "+checks+" real-service routing/PCM-callback/rejection/privacy/recovery checks (host fake audio backend)");
        }finally{service.onDestroy();}
    }
}
