package lessons.lesson3;

public class Zinnia {

    // Used to load the 'native-lib' library on application startup.
    static {
        System.loadLibrary("native-lib");
    }

    // Callback interface for training progress
    public interface ProgressCallback {
        boolean onProgress(int current, int total);
    }

    /**
     * A native method that is implemented by the 'native-lib' native library,
     * which is packaged with this application.
     */

    public native long zinniaRecognizerNew();
    public native int zinniaRecognizerOpen(long aRecognizer);
    public native int zinniaRecognizerOpenFile(long aRecognizer, String aFilePath);
    public native long zinniaRecognizerClassify(long aRecognizer,
                                                  long aCharacter,
                                                  long nbest);
    public native void zinniaRecognizerDestroy(long recognizer);

    public native long zinniaCharacterNew();
    public native void zinniaCharacterClear(long aCharacter);
    public native void zinniaCharacterSetWidth(long aCharacter, long width);
    public native void zinniaCharacterSetHeight(long aCharacter, long height);
    public native int zinniaCharacterAdd(long aCharacter, long id, int x, int y);
    public native void zinniaCharacterDestroy(long aCharacter);

    public native String zinniaResultValue(long result, long i);
    public native byte[] zinniaResultValueByteArray(long result, long i);
    public native float zinniaResultScore(long result, long i);
    public native long zinniaResultSize(long result);
    public native void zinniaResultDestroy(long result);

    public native long zinniaTrainerNew();
    public native void zinniaTrainerDestroy(long trainer);
    public native void zinniaTrainerSetProgressFunc(long trainer, ProgressCallback callback);
    public native boolean zinniaTrain(long trainer, String trainPath, String modelPath);

    public native void zinniaRecognizerClose(long recognizer);
}
