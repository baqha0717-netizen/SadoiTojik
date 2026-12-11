package tj.aminjon.sadoi;

/** Neutral display names; private native identifiers remain untouched. */
final class UiText {
    static String display(String text){
        if(text==null)return "";
        return text.replace("com.github.olga_yakovleva.rhvoice.","engine.")
            .replace("RHVOICE","SPEECH_ENGINE").replace("RHVoice","SpeechEngine").replace("rhvoice","speech-engine");
    }
    private UiText(){}
}
