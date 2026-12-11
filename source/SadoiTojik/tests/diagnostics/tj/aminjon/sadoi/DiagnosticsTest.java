package tj.aminjon.sadoi;
import android.speech.tts.SynthesisCallback;

public final class DiagnosticsTest {
    static int checks=0;
    static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    static final class Output implements SynthesisCallback {
        int startResult=0,audioResult=0,doneResult=0,errorCode=0,frames=0,doneCalls=0,errorCalls=0;boolean started=false,finished=false;
        String terminalOrder="";
        public int getMaxBufferSize(){return 2048;}
        public int start(int sr,int f,int c){started=true;return startResult;}
        public int audioAvailable(byte[] b,int offset,int n){return audioResult;}
        public int done(){doneCalls++;terminalOrder+="done;";finished=true;return doneResult;}
        public void error(){error(-1);}public void error(int code){errorCalls++;terminalOrder+="error;";finished=true;errorCode=code;}
        public boolean hasStarted(){return started;}public boolean hasFinished(){return finished;}
        public void rangeStart(int frame,int start,int end){frames=frame;}
    }
    static DiagnosticCallback monitor(Output output){DiagnosticLog.reset();return new DiagnosticCallback(null,output,"test-id","Firdavs");}
    public static void main(String[] args){
        check(DiagnosticRules.assess(false,true,true,false,false,null,0)==DiagnosticRules.Result.NOT_SELECTED,"configured choice separate from connection");
        check(DiagnosticRules.assess(true,false,true,true,false,null,0)==DiagnosticRules.Result.DIRECT_FAILED,"direct connection failure");
        check(DiagnosticRules.assess(true,true,true,false,true,"DONE",100)==DiagnosticRules.Result.CONFIRMED,"matching service PCM receipt overrides missing client metadata");
        check(DiagnosticRules.assess(true,true,true,false,false,null,0)==DiagnosticRules.Result.CLIENT_MISMATCH,"missing metadata without receipt remains unconfirmed");
        check(DiagnosticRules.assess(true,true,true,true,false,null,0)==DiagnosticRules.Result.WAITING,"metadata alone is insufficient");
        check(DiagnosticRules.assess(true,true,true,true,true,null,0)==DiagnosticRules.Result.NO_RECEIPT,"onDone without service receipt insufficient");
        check(DiagnosticRules.assess(true,true,true,true,true,"DONE",0)==DiagnosticRules.Result.EMPTY_AUDIO,"empty synthesis insufficient");
        check(DiagnosticRules.assess(true,true,true,true,true,"CLIENT_ERROR",4096)==DiagnosticRules.Result.REQUEST_FAILED,"playback error not success");
        check(DiagnosticRules.assess(true,true,true,true,true,"ERROR_-8",0)==DiagnosticRules.Result.REQUEST_FAILED,"unsupported language error");
        check(DiagnosticRules.assess(true,true,true,true,true,"DONE",4096)==DiagnosticRules.Result.CONFIRMED,"actual PCM success");
        Output out=new Output();DiagnosticCallback cb=monitor(out);
        check(cb.getMaxBufferSize()==2048,"buffer limit forwarded");cb.start(24000,2,1);check(cb.hasStarted(),"started forwarded");
        cb.audioAvailable(new byte[80],0,80);cb.audioAvailable(new byte[40],0,40);cb.rangeStart(23,2,9);check(out.frames==23,"range marker forwarded");cb.done();
        check(DiagnosticLog.bytes==120&&"DONE".equals(DiagnosticLog.status),"accepted PCM counted");cb.finish("CANCELLED");check(DiagnosticLog.count==1&&"DONE".equals(DiagnosticLog.status),"completion not overwritten");
        out=new Output();out.audioResult=-1;cb=monitor(out);cb.start(24000,2,1);cb.audioAvailable(new byte[80],0,80);
        check(DiagnosticLog.bytes==0&&"AUDIO_REJECTED".equals(DiagnosticLog.status),"rejected PCM not counted");
        out=new Output();out.doneResult=-1;cb=monitor(out);cb.start(24000,2,1);cb.done();check("DONE_REJECTED".equals(DiagnosticLog.status),"done rejection recorded");
        out=new Output();cb=monitor(out);cb.error(-8);check(out.errorCode==-8&&"ERROR_-8".equals(DiagnosticLog.status),"error code retained");
        out=new Output();cb=monitor(out);cb.start(24000,2,1);cb.audioAvailable(new byte[60],0,60);cb.finish("CANCELLED");check("CANCELLED".equals(DiagnosticLog.status)&&DiagnosticLog.bytes==60,"partial canceled output not success");
        out=new Output();out.startResult=-1;cb=monitor(out);cb.start(24000,2,1);check("START_REJECTED".equals(DiagnosticLog.status),"start rejection recorded");
        out=new Output();cb=monitor(out);cb.start(24000,2,1);cb.cancel();check(out.finished&&out.errorCode==-2&&"CANCELLED".equals(DiagnosticLog.status),"selection cancellation closes framework callback");
        out=new Output();cb=monitor(out);cb.cancel();check(DiagnosticLog.engineErrors==0,"stop is not a last engine error");cb.error(-3);check(DiagnosticLog.engineErrors==0,"late error after cancellation ignored by last-error recorder");
        out=new Output();cb=monitor(out);cb.error(-2);check(DiagnosticLog.engineErrors==0,"STOPPED code excluded");
        out=new Output();cb=monitor(out);cb.error(-3);check(DiagnosticLog.engineErrors==1,"synthesis error saved independently of ordinary events");cb.error(-3);check(DiagnosticLog.engineErrors==1,"terminal error saved once");
        out=new Output();cb=monitor(out);cb.start(24000,2,1);cb.done();check(DiagnosticLog.engineErrors==0,"success preserves existing last error");
        out=new Output();cb=monitor(out);cb.noteDetailedFailure();cb.error(-3);check(DiagnosticLog.engineErrors==0,"per-request detailed failure is not overwritten by generic callback");
        out=new Output();cb=monitor(out);cb.error(-3);cb.error(-8);cb.complete(false);cb.complete(false);cb.error(-3);
        check(out.errorCalls==1&&out.doneCalls==1&&"error;done;".equals(out.terminalOrder),"one error followed by exactly one framework done, even when hasFinished is already true");
        check("ERROR_-3".equals(DiagnosticLog.status)&&DiagnosticLog.count==1,"error receipt survives framework completion");
        out=new Output();cb=monitor(out);cb.start(24000,2,1);cb.done();cb.complete(true);cb.error(-3);
        check(out.doneCalls==1&&out.errorCalls==0&&"DONE".equals(DiagnosticLog.status),"late stop and failure never alter successful completion");
        out=new Output();cb=monitor(out);cb.complete(true);cb.complete(true);
        check(out.errorCode==-2&&out.errorCalls==1&&out.doneCalls==1&&"CANCELLED".equals(DiagnosticLog.status),"cancellation completes once before a following utterance");
        out=new Output();cb=monitor(out);cb.complete(false);
        check(out.errorCode==-3&&out.doneCalls==1&&"error;done;".equals(out.terminalOrder),"unfinished request fails and completes instead of silently abandoning callback");
        out=new Output();out.startResult=-1;cb=monitor(out);cb.start(24000,2,1);cb.error(-5);cb.complete(false);
        check(out.doneCalls==1&&out.errorCalls==1&&"START_REJECTED".equals(DiagnosticLog.status),"rejected start still closes framework callback without hiding rejection");
        out=new Output();out.audioResult=-1;cb=monitor(out);cb.start(24000,2,1);cb.audioAvailable(new byte[8],0,8);cb.error(-5);cb.complete(false);
        check(out.doneCalls==1&&out.errorCalls==1&&DiagnosticLog.bytes==0&&"AUDIO_REJECTED".equals(DiagnosticLog.status),"rejected PCM is completed and is never counted as accepted audio");
        out=new Output();out.doneResult=-1;cb=monitor(out);cb.done();cb.complete(false);
        check(out.doneCalls==1&&"DONE_REJECTED".equals(DiagnosticLog.status),"rejected done is not retried");
        System.out.println("PASS "+checks+" diagnostic behavior checks");
    }
}
