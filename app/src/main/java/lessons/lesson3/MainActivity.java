package lessons.lesson3;

import static java.lang.reflect.Array.getInt;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;
import androidx.work.WorkRequest;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.*;
import android.view.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ExecutionException;

import android.graphics.*;
import android.view.inputmethod.InputMethodManager;

import com.google.common.util.concurrent.ListenableFuture;


public class MainActivity extends AppCompatActivity implements SharedPreferences.OnSharedPreferenceChangeListener {

    // フォーカスを制御するためのオブジェクト
    InputMethodManager inputMethodManager;
    ViewGroup mainLayout;
    private LinearLayout imeContainerPreview;
    private FrameLayout previewContainer;
    private SharedPreferences sharedPreferences;

    private EditText et;
    private SelectCharacterView scv;
    private TextView learningStatusValue;
    private StrokesView sv;

    private Button sav, bld;

    ArrayList<CheckerCharacter> checkerCharacters;
    ArrayList<CheckerCharacter> currentList;
    CheckerCharacter checkerCharacter;
    int selectionIndex = -1;

    // strokeList を読込むときに使う変数たち
    Reader rd;
    int lineNo;  // 行数をカウント
    boolean endOfFile;  // ファイルの終わりフラグ
    int lastCh;  // 前回呼んだ文字

    // strokeList を書出すときに使う変数たち
    Writer wr;

    BroadcastReceiver mReceiver;
    String LEARNWORKER = "learnworker";

    private Handler autoCommitHandler = new Handler();
    private Runnable autoCommitRunnable;
    private long autoCommitDelay = 2000; // Default 2 seconds

    private Handler statusUpdateHandler;
    private Runnable statusUpdateRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        prepareTrainFile();

        setContentView(R.layout.activity_main);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                Intent intent = new Intent(MainActivity.this, SettingsActivity.class);
                startActivity(intent);
            }
        });

        mainLayout = findViewById(R.id.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(mainLayout, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        imeContainerPreview = findViewById(R.id.ime_container_preview);
        previewContainer = findViewById(R.id.preview_container);

        sharedPreferences = getSharedPreferences(SettingsActivity.PREFS_NAME, MODE_PRIVATE);
        sharedPreferences.registerOnSharedPreferenceChangeListener(this);
        updateAutoCommitDelay();

        inputMethodManager = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);

        et = (EditText) findViewById(R.id.edittext);
        et.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable editable) {
                setList();
            }
        });
        scv = (SelectCharacterView) findViewById(R.id.selectcharacterview);
        scv.setMainActivity(this);
        learningStatusValue = findViewById(R.id.learning_status_value);
        sv = (StrokesView) findViewById(R.id.strokesView);
        sv.setMainActivity(this);
        Button clr = (Button) findViewById(R.id.buttonCLR);
        clr.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sv.clearDrawings();
                scv.invalidate();
                cancelAutoCommit();
            }
        });
        Button add = (Button) findViewById(R.id.buttonADD);
        add.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addNewCheckerCharacter();
                cancelAutoCommit();
            }
        });
        Button del = (Button) findViewById(R.id.buttonDEL);
        del.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                deleteCheckerCharacter();
                cancelAutoCommit();
            }
        });
        Button rel = (Button) findViewById(R.id.buttonREL);
        rel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                readStrokeList();
                setList();
                sv.clearDrawings();
                cancelAutoCommit();
            }
        });
        sav = (Button) findViewById(R.id.buttonSAV);
        sav.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                et.requestFocus();
                inputMethodManager.showSoftInput(et, InputMethodManager.SHOW_IMPLICIT);
            }
        });
        bld = findViewById(R.id.buttonBLD);
        bld.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                WorkManager.getInstance(MainActivity.this).cancelAllWorkByTag(LEARNWORKER);
                writeStrokeList();

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    NotificationChannel channel = new NotificationChannel("learn_channel", "Learn Channel", NotificationManager.IMPORTANCE_DEFAULT);
                    NotificationManager notificationManager = getSystemService(NotificationManager.class);
                    notificationManager.createNotificationChannel(channel);
                }

                WorkRequest learnWorkRequest =
                        new OneTimeWorkRequest.Builder(LearnWorker.class)
                                .addTag(LEARNWORKER)
                                .build();
                WorkManager
                        .getInstance(MainActivity.this)
                        .enqueue(learnWorkRequest);
                setSavBld();
            }
        });

        statusUpdateHandler = new Handler(Looper.getMainLooper());
        statusUpdateRunnable = new Runnable() {
            @Override
            public void run() {
                updateLearningStatus();
                statusUpdateHandler.postDelayed(this, 1000);
            }
        };

        IntentFilter filter = new IntentFilter("lessons.lesson3.RELOAD_MODEL");
        mReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent ){
                setSavBld();
            }
        };
        registerReceiver( mReceiver, filter, Context.RECEIVER_NOT_EXPORTED);

        readStrokeList();
    }

    public void prepareTrainFile() {
        File file = new File(getExternalFilesDir(null), "zinniatrain.txt");
        if (!file.exists()) {
            FileOutputStream out;
            InputStream in;
            try {
                in = getResources().openRawResource(R.raw.zinniatrain);
                out = new FileOutputStream(file);
                byte[] buf = new byte[1024];
                int len;
                while ((len = in.read(buf)) > 0) {
                    out.write(buf, 0, len);
                }
                in.close();
                out.close();
            } catch (Exception exc) {
                Log.d("lesson3", exc.toString());
            }
        }
    }

    @Override
    public void onPause() {
        super.onPause();

        statusUpdateHandler.removeCallbacks(statusUpdateRunnable);
        cancelAutoCommit();
    }

    @Override
    public void onResume() {
        super.onResume();

        statusUpdateHandler.post(statusUpdateRunnable);

        if (et.requestFocus()) {
            InputMethodManager imm = (InputMethodManager)
                    getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.showSoftInput(et, InputMethodManager.SHOW_IMPLICIT);
        }

        setSavBld();
        updateImeSettings();
    }

    private void setSavBld() {
        ListenableFuture<List<WorkInfo>> lf = WorkManager
                .getInstance(MainActivity.this)
                .getWorkInfosByTag(LEARNWORKER);

        try {
            boolean isRunningOrEnqueued = false;
            List<WorkInfo> lwi = lf.get();
            for (WorkInfo wi : lwi) {
                if (wi.getState() == WorkInfo.State.RUNNING || wi.getState() == WorkInfo.State.ENQUEUED) {
                    isRunningOrEnqueued = true;
                    break;
                }
            }
            // sav.setEnabled(!isRunningOrEnqueued);
            bld.setEnabled(true); // LRN button is always enabled
        } catch (ExecutionException | InterruptedException e) {
            // throw new RuntimeException(e);
             // sav.setEnabled(true);
             bld.setEnabled(true);
        }
    }

    private void readStrokeList() {

        String trainfilepath = getExternalFilesDir(null).getAbsolutePath() + "/zinniatrain.txt";

        try {
            checkerCharacters = new ArrayList<CheckerCharacter>();
            rd=new BufferedReader(new InputStreamReader(Files.newInputStream(Paths.get(trainfilepath)), StandardCharsets.UTF_8));
            lineNo = 1;

            endOfFile = false;
            lastCh = 0;
            while ( !endOfFile ) {
                readCheckerCharacter();
            }

            rd.close();
        } catch(CheckerException | IOException e) {
            e.printStackTrace();
        }
    }

    private void readCheckerCharacter() throws IOException, CheckerException {
        // System.out.println("readCheckerCharacter");
        while ( !(readToken().equals("(")) )  {
            if (endOfFile)  return;
        }
        if ( !(readToken().equals( "character" )) )  throw new CheckerException();
        checkerCharacter = new CheckerCharacter();
        readBody();
        readWidth();
        readHeight();
        readStrokes();
        if ( !(readToken().equals(")")) )  throw new CheckerException();
        checkerCharacters.add(checkerCharacter);
    }

    private void readBody() throws IOException, CheckerException {
        if ( !(readToken().equals("(")) )  throw new CheckerException();
        if ( !(readToken().equals("value")) )  throw new CheckerException();
        checkerCharacter.setBody(readToken());
        if ( !(readToken().equals(")")) )  throw new CheckerException();
    }

    private void readWidth() throws IOException, CheckerException {
        if ( !(readToken().equals("(")) )  throw new CheckerException();
        if ( !(readToken().equals("width")) )  throw new CheckerException();
        checkerCharacter.setWidth(Integer.parseInt(readToken()));
        if ( !(readToken().equals(")")) )  throw new CheckerException();
    }

    private void readHeight() throws IOException, CheckerException {
        if ( !(readToken().equals("(")) )  throw new CheckerException();
        if ( !(readToken().equals("height")) )  throw new CheckerException();
        checkerCharacter.setHeight(Integer.parseInt(readToken()));
        if ( !(readToken().equals(")")) )  throw new CheckerException();
    }

    private void readStrokes() throws IOException, CheckerException {  // 文字testerChに限り読む→違ってたらエラー
        if ( !(readToken().equals("(")) )  throw new CheckerException();
        if ( !(readToken().equals("strokes")) )  throw new CheckerException();
        ArrayList<ArrayList<Point>> strokes = new ArrayList<ArrayList<Point>>();
        while (!endOfFile) {  // stroke"s" の読み込み
            String token = readToken();
            if ( token.equals(")") )  break;
            if ( !(token.equals("(")) )  throw new CheckerException();
            ArrayList<Point> stroke = new ArrayList<Point>();
            while (!endOfFile) {  // stroke ひとつの読み込み
                token = readToken();
                if ( token.equals(")") )  break;
                if ( !(token.equals("(")) )  throw new CheckerException();
                int x = Integer.parseInt(readToken());
                int y = Integer.parseInt(readToken());
                if ( !(readToken().equals(")")) )   throw new CheckerException();
                stroke.add(new Point(x, y));
            }
            patchStroke(stroke);
            strokes.add(stroke);
        }
        checkerCharacter.setStrokes(strokes);
    }

    // strokeの最初の点の座標と最後の点の座標が同一だったらlearn.cppでエラーになるので手当する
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

    private String readToken() throws IOException {
        StringBuilder token = new StringBuilder();

        if ( lastCh == ')' ) {  // 前回の文字が残っていたらそれを返す
            token.append((char) lastCh);
            lastCh = 0;
            // System.out.println(token);
            return token.toString();
        }

        int ch;
        while((ch = rd.read()) != -1) {
            switch (ch) {
                case '\n':
                    lineNo++;
                    if (!token.toString().equals(""))  {
                        // System.out.println("n " + token);
                        return token.toString();
                    }
                    break;
                case '\r':
                    if (!token.toString().equals(""))  {
                        // System.out.println("r" + token);
                        return token.toString();
                    }
                    break;
                case ' ':
                    if (!token.toString().equals(""))  {
                        // System.out.println("sp " + token);
                        return token.toString();
                    }
                    break;
                case '(':
                    token = new StringBuilder("(");
                    // System.out.println("(" + token);
                    return token.toString();
                case ')':
                    if (!token.toString().equals("")) {
                        lastCh = ')';
                        // System.out.println( token);
                        return token.toString();
                    }
                    token = new StringBuilder(")");
                    // System.out.println(token);
                    return token.toString();
                default:
                    token.append((char) ch);
                    // System.out.println("default " + token);
            }
        }
        endOfFile = true;
        // System.out.println("eof " + token);
        return token.toString();
    }

    private void writeStrokeList() {

        String trainfilepath = getExternalFilesDir(null).getAbsolutePath() + "/zinniatrain.txt";

        try {
            wr = new BufferedWriter(new OutputStreamWriter(Files.newOutputStream(Paths.get(trainfilepath)), StandardCharsets.UTF_8));

            wr.write("\r\n");
            for (CheckerCharacter aCheckerCharacter : checkerCharacters) {
                if (aCheckerCharacter.getStrokes().size() != 0) {
                    wr.write("(character (value ");
                    wr.write(CheckerCharacter.reversePunctuations(aCheckerCharacter.getBody()));
                    wr.write(") (width ");
                    wr.write(String.valueOf(aCheckerCharacter.getWidth()));
                    wr.write(") (height ");
                    wr.write(String.valueOf(aCheckerCharacter.getHeight()));
                    wr.write(") (strokes ");
                    for (ArrayList<Point> stroke : aCheckerCharacter.getStrokes()) {
                        patchStroke(stroke);
                        wr.write("(");
                        for (Point point : stroke) {
                            wr.write("(");
                            wr.write(String.valueOf(point.x));
                            wr.write(" ");
                            wr.write(String.valueOf(point.y));
                            wr.write(")");
                        }
                        wr.write(")");
                    }
                    wr.write("))\r\n");
                }
            }
            wr.close();
        }
        catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void setList() {
        String filterString = String.valueOf(et.getText());
        if (filterString.length() != 0) {
            filterString = filterString.substring(0,1);
        }
        currentList = new ArrayList<>();
        for (CheckerCharacter cc : checkerCharacters) {
            if (CheckerCharacter.replacePunctuations(cc.getBody()).equals(filterString)) {
                currentList.add(cc);
            }
        }
        scv.setCurrentList(currentList);
        selectionIndex = -1;  // not selected
    }

    public void selectionChanged() {
        cancelAutoCommit();
        selectionIndex = scv.getSelectionIndex();
        if (selectionIndex < 0)  {
            sv.resetDrawings();
        }
        else {
            sv.setCheckerCharacter(currentList.get(selectionIndex));
            inputMethodManager.hideSoftInputFromWindow(mainLayout.getWindowToken(),
                    InputMethodManager.HIDE_NOT_ALWAYS);
        }
    }

    public void strokesListChanged() {
        inputMethodManager.hideSoftInputFromWindow(mainLayout.getWindowToken(),
                InputMethodManager.HIDE_NOT_ALWAYS);
        startAutoCommit();
    }

    private void startAutoCommit() {
        cancelAutoCommit();
        autoCommitRunnable = new Runnable() {
            @Override
            public void run() {
                if (selectionIndex < 0 && currentList != null && !currentList.isEmpty()) {
                    scv.setSelectionIndex(0);
                    selectionChanged();
                }
            }
        };
        autoCommitHandler.postDelayed(autoCommitRunnable, autoCommitDelay);
    }

    private void cancelAutoCommit() {
        if (autoCommitRunnable != null) {
            autoCommitHandler.removeCallbacks(autoCommitRunnable);
            autoCommitRunnable = null;
        }
    }

    public void addNewCheckerCharacter() {
        String bodyString;
        bodyString = String.valueOf(et.getText());
        if (bodyString.equals(""))  return;
        bodyString = bodyString.substring(0,1);
        checkerCharacter = new CheckerCharacter();
        checkerCharacter.setBody(bodyString);
        checkerCharacter.setWidth(200);
        checkerCharacter.setHeight(200);
        checkerCharacters.add(checkerCharacter);
        setList();
        selectionIndex = currentList.size() -1;
        scv.setSelectionIndex(selectionIndex);
        sv.setCheckerCharacter(currentList.get(selectionIndex));
    }

    public void deleteCheckerCharacter() {
        if (selectionIndex < 0)  return;
        checkerCharacters.remove(currentList.get(selectionIndex));
        setList();
        sv.clearDrawings();
    }

    public void invalidateSCV() {
        scv.invalidate();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mReceiver != null) {
            unregisterReceiver(mReceiver);
            mReceiver = null;
        }
        sharedPreferences.unregisterOnSharedPreferenceChangeListener(this);
        cancelAutoCommit();
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        if (key.equals(SettingsActivity.KEY_AUTO_COMMIT_DELAY)) {
            updateAutoCommitDelay();
        } else {
            updateImeSettings();
        }
    }

    private void updateAutoCommitDelay() {
        float delayInSeconds = sharedPreferences.getFloat(SettingsActivity.KEY_AUTO_COMMIT_DELAY, 2.0f);
        this.autoCommitDelay = (long) (delayInSeconds * 1000);
    }

    private void updateImeSettings() {
        int drawRed = sharedPreferences.getInt(SettingsActivity.KEY_DRAW_RED, 0);
        int drawGreen = sharedPreferences.getInt(SettingsActivity.KEY_DRAW_GREEN, 0);
        int drawBlue = sharedPreferences.getInt(SettingsActivity.KEY_DRAW_BLUE, 0);
        int thickness = sharedPreferences.getInt(SettingsActivity.KEY_DRAW_THICKNESS, 5);
        int bgRed =sharedPreferences.getInt(SettingsActivity.KEY_BACKGROUND_RED, 240);
        int bgGreen = sharedPreferences.getInt(SettingsActivity.KEY_BACKGROUND_GREEN, 240);
        int bgBlue = sharedPreferences.getInt(SettingsActivity.KEY_BACKGROUND_BLUE, 240);
        int position = sharedPreferences.getInt(SettingsActivity.KEY_POSITION, Gravity.CENTER);
        int size = sharedPreferences.getInt(SettingsActivity.KEY_SIZE, 300);

        updatePreview(drawRed, drawGreen, drawBlue, thickness, bgRed, bgGreen, bgBlue, position, size);
    }

    private void updatePreview(int drawRed, int drawGreen, int drawBlue, int thickness, int bgRed, int bgGreen, int bgBlue, int position, int size) {
        if (sv != null) {
            sv.setPaintColor((int) (drawRed / 100f * 255), (int) (drawGreen / 100f * 255), (int) (drawBlue / 100f * 255));
            sv.setStrokeThickness(thickness);
            sv.setBackgroundColor(Color.rgb((int) (bgRed / 100f * 255), (int) (bgGreen / 100f * 255), (int) (bgBlue / 100f * 255)));
            ViewGroup.LayoutParams params = sv.getLayoutParams();
            params.height = size;
            sv.setLayoutParams(params);
        }
        if (imeContainerPreview != null) {
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) imeContainerPreview.getLayoutParams();
            params.gravity = position;
            imeContainerPreview.setLayoutParams(params);
        }
        if (previewContainer != null) {
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) previewContainer.getLayoutParams();
            params.bottomMargin = 10;
            previewContainer.setLayoutParams(params);
        }
        if (scv != null) {
            scv.setPaintColor((int) (drawRed / 100f * 255), (int) (drawGreen / 100f * 255), (int) (drawBlue / 100f * 255));
            scv.setBackgroundColor((int) (bgRed / 100f * 255), (int) (bgGreen / 100f * 255), (int) (bgBlue / 100f * 255));
        }
    }

    private void updateLearningStatus() {
        ListenableFuture<List<WorkInfo>> future = WorkManager.getInstance(this).getWorkInfosByTag(LEARNWORKER);
        future.addListener(() -> {
            try {
                List<WorkInfo> workInfos = future.get();
                boolean isRunning = false;
                for (WorkInfo info : workInfos) {
                    if (info.getState() == WorkInfo.State.RUNNING || info.getState() == WorkInfo.State.ENQUEUED) {
                        isRunning = true;
                        break;
                    }
                }
                if (learningStatusValue != null) {
                    learningStatusValue.setText(isRunning ? "Learning process is running" : "Learning process is staying");
                }
            } catch (ExecutionException | InterruptedException e) {
                if (learningStatusValue != null) {
                    learningStatusValue.setText("Error");
                }
            }
        }, ContextCompat.getMainExecutor(this));
    }

}
