package tj.aminjon.sadoi;

import android.content.Context;
import android.speech.tts.SynthesisCallback;
import android.speech.tts.TextToSpeech;

/** Counts accepted PCM bytes, rather than treating an enqueued request as success. */
final class DiagnosticCallback implements SynthesisCallback {
    private final Context context;private final SynthesisCallback target;private String id,voice;
    private final long requestedAt;private long firstPcmMs=-1;
    private long bytes=0;private int rate=0;private boolean terminal=false,detailedFailure=false;
    // A diagnostic receipt and error() do not complete the framework callback.
    // Track done() separately, including when a framework call rejects audio.
    private boolean doneCalled=false,errorCalled=false;
    private int doneResult=TextToSpeech.ERROR;
    DiagnosticCallback(Context context,SynthesisCallback target,String id,String voice){this(context,target,id,voice,System.nanoTime());}
    DiagnosticCallback(Context context,SynthesisCallback target,String id,String voice,long requestedAt){this.context=context;this.target=target;this.id=DiagnosticLog.nonce(id);this.voice=voice;this.requestedAt=requestedAt;}
    void identify(String id,String voice){this.id=DiagnosticLog.nonce(id);this.voice=voice;}
    @Override public int getMaxBufferSize(){return target.getMaxBufferSize();}
    @Override public int start(int sr,int format,int channels){
        int result=target.start(sr,format,channels);rate=sr;
        DiagnosticLog.event(context,"PCM_START","voice="+voice+" sr="+sr+" format="+format+" channels="+channels+" result="+result);
        if(result!=TextToSpeech.SUCCESS)finish("START_REJECTED");return result;
    }
    @Override public int audioAvailable(byte[] data,int offset,int count){int result=target.audioAvailable(data,offset,count);if(result==TextToSpeech.SUCCESS){if(count>0&&firstPcmMs<0){firstPcmMs=(System.nanoTime()-requestedAt)/1000000;DiagnosticLog.event(context,"FIRST_PCM","voice="+voice+" latency_ms="+firstPcmMs);}bytes+=count;}else finish("AUDIO_REJECTED");return result;}
    @Override public int done(){
        if(doneCalled)return doneResult;
        doneCalled=true;
        try{doneResult=target.done();return doneResult;}
        finally{
            DiagnosticLog.event(context,"PCM_DONE","voice="+voice+" result="+doneResult+" after_error="+errorCalled);
            finish(doneResult==TextToSpeech.SUCCESS?"DONE":"DONE_REJECTED");
        }
    }
    @Override public void error(){
        if(doneCalled||errorCalled)return;
        errorCalled=true;
        if(!terminal&&!detailedFailure)DiagnosticLog.engineError(context,TextToSpeech.ERROR_SYNTHESIS,voice);
        try{target.error();}finally{finish("ERROR");}
    }
    @Override public void error(int code){
        if(doneCalled||errorCalled)return;
        errorCalled=true;
        if(!terminal&&!detailedFailure&&code!=-2)DiagnosticLog.engineError(context,code,voice);
        try{target.error(code);}finally{finish("ERROR_"+code);}
    }
    @Override public boolean hasStarted(){return target.hasStarted();}
    @Override public boolean hasFinished(){return target.hasFinished();}
    @Override public void rangeStart(int frame,int start,int end){target.rangeStart(frame,start,end);}
    void noteDetailedFailure(){detailedFailure=true;}
    void cancel(){
        if(doneCalled||errorCalled)return;
        errorCalled=true;
        try{target.error(-2);}finally{finish("CANCELLED");}
    }
    /** Called on the synthesis thread before onSynthesizeText returns, on every path. */
    void complete(boolean cancelled){
        try{
            if(!doneCalled&&!errorCalled){
                if(cancelled)cancel();
                else if(!terminal)error(TextToSpeech.ERROR_SYNTHESIS);
            }
        }finally{done();}
    }
    void finish(String status){
        if(terminal)return;terminal=true;
        DiagnosticLog.event(context,"SYNTH_END","voice="+voice+" status="+status+" pcm_bytes="+bytes+" sr="+rate+" first_pcm_ms="+firstPcmMs+" synth_ms="+((System.nanoTime()-requestedAt)/1000000));
        DiagnosticLog.receipt(context,id,voice,status,bytes,rate);
    }
}
