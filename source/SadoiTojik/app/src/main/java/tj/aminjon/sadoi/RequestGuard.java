package tj.aminjon.sadoi;

/** Unrelated preference notifications must never cancel a new utterance. */
public final class RequestGuard {
    public static boolean cancelled(long ticket,long current,boolean closing,boolean follows,String selectedAtStart,String currentSelection){
        return closing||ticket!=current||follows&&!selectedAtStart.equals(currentSelection);
    }
    private RequestGuard(){}
}
