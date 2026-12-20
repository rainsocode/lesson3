/*
 * Created by yumi-haya on 26/2/2017.
 */

package lessons.lesson3;

import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.inputmethodservice.InputMethodService;
import android.os.Build;
import android.os.Handler;
import android.text.InputType;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.graphics.*;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.util.Log;

import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DrawCharacterIME extends InputMethodService implements View.OnClickListener, SharedPreferences.OnSharedPreferenceChangeListener {

    // クラスが読み込まれると同時に、ネイティブライブラリをロードする
    static {
        System.loadLibrary("native-lib");
    }

    private Zinnia zinnia;
    private long recognizer;
    private long character;

    // 初期化が完了したかを管理するフラグ
    private volatile boolean isRecognizerReady = false;

    private String zinniaResult1 = " ", zinniaResult2 = "　", zinniaResult3 = "\t";
    private ImageButton button1, button2, button3;
    private Button buttonCL, buttonBS, buttonENT;
    private DrawView drawView;
    private LinearLayout imeView;
    private BroadcastReceiver mReceiver;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    private SharedPreferences sharedPreferences;

    // Auto-commit additions
    private final Handler autoCommitHandler = new Handler();
    private Runnable autoCommitRunnable;
    private long autoCommitDelay = 2000; // Default: 2 seconds

    // New state flags for improved auto-commit logic
    private final Object commitLock = new Object();
    private volatile boolean isRecognitionRunning = false;
    private volatile boolean timerExpired = false;


    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    @Override
    public void onInitializeInterface() {
        super.onInitializeInterface();

        sharedPreferences = getSharedPreferences(SettingsActivity.PREFS_NAME, MODE_PRIVATE);
        sharedPreferences.registerOnSharedPreferenceChangeListener(this);
        updateAutoCommitDelay(); // Load initial delay

        // 時間のかかる初期化処理をバックグラウンドスレッドで実行
        executorService.execute(() -> {
            prepareModelFile();
            zinnia = new Zinnia();
            recognizer = zinnia.zinniaRecognizerNew();
            String filepath = (new File(getExternalFilesDir(null), "zinniamodel")).getAbsolutePath();
            zinnia.zinniaRecognizerOpenFile(recognizer, filepath);
            character = zinnia.zinniaCharacterNew();
            // 初期化完了フラグを立てる
            isRecognizerReady = true;
        });

        IntentFilter filter = new IntentFilter("lessons.lesson3.RELOAD_MODEL");
        mReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                executorService.execute(() -> {
                    isRecognizerReady = false; // 再読み込み中はフラグを下ろす
                    zinnia.zinniaRecognizerClose(recognizer);
                    String filepath = (new File(getExternalFilesDir(null), "zinniamodel")).getAbsolutePath();
                    zinnia.zinniaRecognizerOpenFile(recognizer, filepath);
                    isRecognizerReady = true; // 再読み込み完了
                });
            }
        };
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(mReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(mReceiver, filter);
        }
    }

    @Override
    public void onWindowShown() {
        super.onWindowShown();
        Window window = getWindow().getWindow();
        if (window != null) {
            WindowCompat.setDecorFitsSystemWindows(window, false);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.getInsetsController().setSystemBarsAppearance(
                        WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
                        WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
                );
            }
        }
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        updateDrawViewSettings();
        updateImeViewSettings();
    }

    @Override
    public void onFinishInputView(boolean finishingInput) {
        cancelAutoCommit(); // Stop timer when view is closed
        super.onFinishInputView(finishingInput);
    }

    @Override
    public View onCreateInputView() {
        Context themeContext = new ContextThemeWrapper(this, R.style.AppTheme);
        LayoutInflater inflater = (LayoutInflater) themeContext.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        imeView = (LinearLayout) inflater.inflate(R.layout.draw_character_view, null);

        final int initialLeft = imeView.getPaddingLeft();
        final int initialTop = imeView.getPaddingTop();
        final int initialRight = imeView.getPaddingRight();
        final int initialBottom = imeView.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(imeView, (v, insets) -> {
            androidx.core.graphics.Insets navigationBars = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
            v.setPadding(initialLeft, initialTop, initialRight, initialBottom + navigationBars.bottom + 10);
            return insets;
        });

        button1 = (ImageButton) imeView.findViewById(R.id.button1);
        button1.setOnClickListener(this);
        button2 = (ImageButton) imeView.findViewById(R.id.button2);
        button2.setOnClickListener(this);
        button3 = (ImageButton) imeView.findViewById(R.id.button3);
        button3.setOnClickListener(this);
        buttonCL = (Button) imeView.findViewById(R.id.buttonCL);
        buttonCL.setOnClickListener(this);
        buttonBS = (Button) imeView.findViewById(R.id.buttonBS);
        buttonBS.setOnClickListener(this);
        buttonENT = (Button) imeView.findViewById(R.id.buttonENT);
        buttonENT.setOnClickListener(this);

        drawView = (DrawView) imeView.findViewById(R.id.drawView);
        drawView.setDrawCharacterIME(this);

        clearDrawings();

        return imeView;
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        if (key.equals(SettingsActivity.KEY_AUTO_COMMIT_DELAY)) {
            updateAutoCommitDelay();
        } else {
            updateDrawViewSettings();
            updateImeViewSettings();
        }
    }

    private void updateAutoCommitDelay() {
        if (sharedPreferences != null) {
            float delayInSeconds = sharedPreferences.getFloat(SettingsActivity.KEY_AUTO_COMMIT_DELAY, 2.0f);
            this.autoCommitDelay = (long) (delayInSeconds * 1000);
        }
    }

    private void updateDrawViewSettings() {
        if (drawView != null) {
            int red = sharedPreferences.getInt(SettingsActivity.KEY_DRAW_RED, 0);
            int green = sharedPreferences.getInt(SettingsActivity.KEY_DRAW_GREEN, 0);
            int blue = sharedPreferences.getInt(SettingsActivity.KEY_DRAW_BLUE, 0);
            int thickness = sharedPreferences.getInt(SettingsActivity.KEY_DRAW_THICKNESS, 5);
            drawView.setPaintColor((int)(red / 100f * 255), (int)(green / 100f * 255), (int)(blue / 100f * 255));
            drawView.setStrokeThickness(thickness);
            drawView.setBackgroundColor(Color.rgb(
                    (int)(sharedPreferences.getInt(SettingsActivity.KEY_BACKGROUND_RED, 94) / 100f * 255),
                    (int)(sharedPreferences.getInt(SettingsActivity.KEY_BACKGROUND_GREEN, 94) / 100f * 255),
                    (int)(sharedPreferences.getInt(SettingsActivity.KEY_BACKGROUND_BLUE, 94) / 100f * 255)
            ));

            int size = sharedPreferences.getInt(SettingsActivity.KEY_SIZE, 300);
            ViewGroup.LayoutParams params = drawView.getLayoutParams();
            params.height = size;
            drawView.setLayoutParams(params);
        }
    }

    private void updateImeViewSettings() {
        Window window = getWindow().getWindow();
        if (window != null) {
            int position = sharedPreferences.getInt(SettingsActivity.KEY_POSITION, Gravity.CENTER);

            WindowManager.LayoutParams attrs = window.getAttributes();
            attrs.gravity = Gravity.BOTTOM;
            window.setAttributes(attrs);

            if (imeView != null) {
                imeView.setGravity(position);
            }
        }
    }

    private void startAutoCommit() {
        cancelAutoCommit(); // Always cancel previous timer
        if (autoCommitDelay <= 0) return;

        synchronized (commitLock) {
            timerExpired = false; // Reset flag for the new timer
        }

        autoCommitRunnable = () -> {
            synchronized (commitLock) {
                timerExpired = true; // Mark that timer has expired
                if (!isRecognitionRunning) {
                    // If recognition is not busy, proceed to commit.
                    if (button1 != null && zinniaResult1 != null && !zinniaResult1.trim().isEmpty()) {
                        onClick(button1);
                    }
                }
                // If recognition IS running, do nothing here.
                // strokeListChanged() will handle the commit upon completion.
            }
        };
        autoCommitHandler.postDelayed(autoCommitRunnable, autoCommitDelay);
    }

    private void cancelAutoCommit() {
        if (autoCommitRunnable != null) {
            autoCommitHandler.removeCallbacks(autoCommitRunnable);
            autoCommitRunnable = null;
        }
        synchronized (commitLock) {
            timerExpired = false; // Reset the flag on any cancellation
        }
    }

    // Called from DrawView when ACTION_DOWN is detected
    public void userIsDrawing() {
        cancelAutoCommit();
    }

    public void strokeListChanged() {
        if (!isRecognizerReady) {
            return;
        }
        
        startAutoCommit();

        ArrayList<ArrayList<Point>> strokeList = drawView.getStrokeList();
        int lastix = strokeList.size() - 1;

        if (lastix < 0) {
            cancelAutoCommit();
            return;
        }

        if (lastix == 0) {
            zinnia.zinniaCharacterClear(character);
            zinnia.zinniaCharacterSetWidth(character, (long) (drawView.getWidth()));
            zinnia.zinniaCharacterSetHeight(character, (long) (drawView.getHeight()));
        }

        ArrayList<Point> stroke = strokeList.get(lastix);
        patchStroke(stroke);
        for (Point point : stroke) {
            zinnia.zinniaCharacterAdd(character, (long) lastix, point.x, point.y);
        }

        // --- Recognition Block ---
        synchronized (commitLock) {
            isRecognitionRunning = true;
        }
        long result = zinnia.zinniaRecognizerClassify(recognizer, character, 3);
        // --- End Recognition Block ---

        // --- Post-recognition processing ---
        String newResult1 = " ";
        String newResult2 = "　";
        String newResult3 = "\t";

        if (zinnia.zinniaResultSize(result) > 0) {
            newResult1 = CheckerCharacter.replacePunctuations(
                    new String(zinnia.zinniaResultValueByteArray(result, 0))
            );
        }
        if (zinnia.zinniaResultSize(result) > 1) {
            newResult2 = CheckerCharacter.replacePunctuations(
                    new String(zinnia.zinniaResultValueByteArray(result, 1))
            );
        }
        if (zinnia.zinniaResultSize(result) > 2) {
            newResult3 = CheckerCharacter.replacePunctuations(
                    new String(zinnia.zinniaResultValueByteArray(result, 2))
            );
        }

        zinnia.zinniaResultDestroy(result);

        // Synchronize the final block to update UI and check flags atomically
        synchronized (commitLock) {
            isRecognitionRunning = false;

            // Update member variables and UI with new results
            zinniaResult1 = newResult1;
            zinniaResult2 = newResult2;
            zinniaResult3 = newResult3;

            setText(button1, zinniaResult1);
            setText(button2, zinniaResult2);
            setText(button3, zinniaResult3);

            // Check if timer expired while we were recognizing
            if (timerExpired) {
                // Timer already fired, so commit the new result immediately.
                if (button1 != null && zinniaResult1 != null && !zinniaResult1.trim().isEmpty()) {
                    onClick(button1);
                }
                // Reset the flag since we've handled it.
                timerExpired = false;
            }
        }
    }

    private void patchStroke(ArrayList<Point> stroke) {
        if (stroke.size() >= 2) {
            Point first = stroke.get(0);
            Point last = stroke.get(stroke.size() - 1);
            if ((first.x == last.x) && (first.y == last.y)) {
                last.x += 1;
                last.y += 1;
            }
        }
    }

    private void setText(ImageButton aButton, String aString) {
        if (aButton.isLaidOut()) {
            // すでにレイアウト済みであれば、すぐにBitmapを設定
            aButton.setImageBitmap(stringToBitmap(aButton, aString));
        } else {
            //まだレイアウトされていない場合、レイアウト後に実行されるように予約
            aButton.post(() -> aButton.setImageBitmap(stringToBitmap(aButton, aString)));
        }
    }

    public Bitmap stringToBitmap(ImageButton aButton, String aString) {

        Paint p = new Paint();
        Bitmap b;
        Canvas c;

        int width = aButton.getWidth();
        if (width <= 0) {
            width = 96; // デフォルトの幅
        }
        width *= 0.5f;

        int height = aButton.getHeight();
        if (height <= 0) {
            height = 96; // デフォルトの高さ
        }
        height *= 0.5f;

        p.setAntiAlias(true);
        p.setColor(Color.BLACK);
        p.setTextSize(height *0.8f);
        int strWidth = (int) p.measureText(aString);

        b = Bitmap.createBitmap((int)(width*1.2f), height*2, Bitmap.Config.ARGB_8888);
        c = new Canvas(b);
        c.drawText(aString, width/2 -strWidth/2 +8, height *1.3f, p);

        // まぎらわしいカナには後ろに カナ とかつける
        String hks = "りへべぺ";  // まぎらわしいひらがな
        String kks = "ーエオカセタトニハヒメヘベペリロ";  // まぎらわしいカタカナ
        String ns = "019";  // まぎらわしい数字
        String as = "IoOltq";  // まぎらわしい英字
        String ss= "-+";  // まぎらわしい記号

        String comment = "";
        if (!aString.equals("")) {
            if (hks.contains(aString)) comment = "かな";
            if (kks.contains(aString)) comment = "カナ";
            if (ns.contains(aString)) comment = "数";
            if (as.contains(aString)) comment = "英";
            if (ss.contains(aString)) comment = "記";
            p.setTextSize(height *0.8f *0.4f);
            c.drawText(comment, width/2 +strWidth/2 +10, height *1.3f, p);
        }

        return b;
    }

    @Override
    public void onClick(View v) {
        cancelAutoCommit(); // Cancel timer on any user interaction

        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;

        if (v.getId() == R.id.button1) {
            ic.commitText(zinniaResult1, 1);
            clearDrawings();
        } else if (v.getId() == R.id.button2) {
            ic.commitText(zinniaResult2, 1);
            clearDrawings();
        } else if (v.getId() == R.id.button3) {
            ic.commitText(zinniaResult3, 1);
            clearDrawings();
        } else if (v.getId() == R.id.buttonCL) {
            clearDrawings();
        } else if (v.getId() == R.id.buttonBS) {
            if (ic.getSelectedText(0) == null) {
                CharSequence before = ic.getTextBeforeCursor(2, 0);
                if (before.length() == 2 && Character.isSurrogatePair(before.charAt(0), before.charAt(1))) {
                    ic.deleteSurroundingText(2, 0);
                } else {
                    ic.deleteSurroundingText(1, 0);
                }
            } else {
                ic.commitText("", 1);
            }
        } else if (v.getId() == R.id.buttonENT) {
            EditorInfo ei = getCurrentInputEditorInfo();
            if ((ei.inputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) == 0) {
                if (ei.actionId != 0) {
                    ic.performEditorAction(ei.actionId);
                } else if ((ei.imeOptions & EditorInfo.IME_MASK_ACTION) != EditorInfo.IME_ACTION_NONE) {
                    ic.performEditorAction(ei.imeOptions & EditorInfo.IME_ACTION_NONE);
                }
            } else {
                ic.commitText(System.getProperty("line.separator"), 1);
            }
            clearDrawings();
        }
    }

    public void clearDrawings() {
        cancelAutoCommit(); // Cancel timer on clear
        if (drawView != null) {
            drawView.clearDrawings();
        }
        zinniaResult1 = " ";
        zinniaResult2 = "　";
        zinniaResult3 = "\t";
        if (button1 != null) setText(button1, zinniaResult1);
        if (button2 != null) setText(button2, zinniaResult2);
        if (button3 != null) setText(button3, zinniaResult3);
    }

    public void prepareModelFile() {
        File file = new File(getExternalFilesDir(null), "zinniamodel");
        if (!file.exists()) {
            try (InputStream in = getResources().openRawResource(R.raw.zinniamodel);
                 FileOutputStream out = new FileOutputStream(file)) {
                byte[] buf = new byte[1024];
                int len;
                while ((len = in.read(buf)) > 0) {
                    out.write(buf, 0, len);
                }
            } catch (Exception exc) {
                Log.e("lesson3", "Failed to prepare model file", exc);
            }
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        cancelAutoCommit(); // Clean up timer
        if (mReceiver != null) {
            unregisterReceiver(mReceiver);
            mReceiver = null;
        }
        sharedPreferences.unregisterOnSharedPreferenceChangeListener(this);
        executorService.execute(() -> {
            if (recognizer != 0) {
                zinnia.zinniaRecognizerDestroy(recognizer);
                recognizer = 0;
            }
            if (character != 0) {
                zinnia.zinniaCharacterDestroy(character);
                character = 0;
            }
        });
        executorService.shutdown();
    }
}
