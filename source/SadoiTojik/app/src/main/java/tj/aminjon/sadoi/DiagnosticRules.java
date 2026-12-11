package tj.aminjon.sadoi;

/** Conclusions use configured choice, client metadata and actual service receipts separately. */
public final class DiagnosticRules {
    public enum Result { NOT_SELECTED,DIRECT_FAILED,CLIENT_MISMATCH,REQUEST_FAILED,CONFIRMED,EMPTY_AUDIO,NO_RECEIPT,WAITING }
    public static Result assess(boolean selected,boolean directReady,boolean defaultReady,boolean defaultHasOwnVoice,boolean completed,String receipt,long bytes){
        if(!selected)return Result.NOT_SELECTED;
        if(!directReady)return Result.DIRECT_FAILED;
        if(!defaultReady)return Result.CLIENT_MISMATCH;
        // A matching nonce receipt is stronger than nullable/stale client voice metadata.
        if(receipt!=null){
            if(!"DONE".equals(receipt))return Result.REQUEST_FAILED;
            return bytes>0?Result.CONFIRMED:Result.EMPTY_AUDIO;
        }
        if(!defaultHasOwnVoice)return Result.CLIENT_MISMATCH;
        return completed?Result.NO_RECEIPT:Result.WAITING;
    }
    private DiagnosticRules(){}
}
