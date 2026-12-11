package android.speech.tts; public interface SynthesisCallback {
 int getMaxBufferSize();int start(int r,int f,int c);int audioAvailable(byte[] b,int o,int n);int done();void error();void error(int c);boolean hasStarted();boolean hasFinished();void rangeStart(int frame,int start,int end);
}
