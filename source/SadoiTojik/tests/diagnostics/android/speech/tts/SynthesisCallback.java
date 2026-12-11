package android.speech.tts;
/** Test surface matches the public Android interface; the real APK uses android.jar. */
public interface SynthesisCallback {
    int getMaxBufferSize();int start(int sampleRate,int format,int channels);
    int audioAvailable(byte[] buffer,int offset,int length);int done();
    void error();void error(int code);boolean hasStarted();boolean hasFinished();
    default void rangeStart(int frame,int start,int end){}
}
