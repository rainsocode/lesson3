package lessons.lesson3;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.slider.Slider;
import com.google.common.util.concurrent.ListenableFuture;

import java.util.List;
import java.util.concurrent.ExecutionException;

public class SettingsActivity extends AppCompatActivity {

    private Slider drawRedSlider, drawGreenSlider, drawBlueSlider, drawThicknessSlider;
    private Slider backgroundRedSlider, backgroundGreenSlider, backgroundBlueSlider;
    private Slider sizeSlider;
    private Slider autoCommitSlider;
    private RadioGroup positionRadioGroup;
    private SharedPreferences sharedPreferences;
    private StrokesView previewStrokesView;
    private LinearLayout imeContainerPreview;
    private FrameLayout previewContainer;
    private final String LEARNWORKER = "learnworker";
    public static final String PREFS_NAME = "ImeSettings";
    public static final String KEY_DRAW_RED = "draw_red";
    public static final String KEY_DRAW_GREEN = "draw_green";
    public static final String KEY_DRAW_BLUE = "draw_blue";
    public static final String KEY_DRAW_THICKNESS = "draw_thickness";
    public static final String KEY_BACKGROUND_RED = "background_red";
    public static final String KEY_BACKGROUND_GREEN = "background_green";
    public static final String KEY_BACKGROUND_BLUE = "background_blue";
    public static final String KEY_POSITION = "position";
    public static final String KEY_SIZE = "size";
    public static final String KEY_AUTO_COMMIT_DELAY = "auto_commit_delay";


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        WindowInsetsControllerCompat windowInsetsController =
                ViewCompat.getWindowInsetsController(getWindow().getDecorView());
        if (windowInsetsController != null) {
            int nightModeFlags =
                    getResources().getConfiguration().uiMode &
                            Configuration.UI_MODE_NIGHT_MASK;
            if (nightModeFlags == Configuration.UI_MODE_NIGHT_YES) {
                windowInsetsController.setAppearanceLightStatusBars(false);
            } else {
                windowInsetsController.setAppearanceLightStatusBars(true);
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.activity_settings_root), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        sharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        /*
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> {
            Intent intent = new Intent(SettingsActivity.this, MainActivity.class);
            startActivity(intent);
        });
        */

        drawRedSlider = findViewById(R.id.draw_red_slider);
        drawGreenSlider = findViewById(R.id.draw_green_slider);
        drawBlueSlider = findViewById(R.id.draw_blue_slider);
        drawThicknessSlider = findViewById(R.id.draw_thickness_slider);

        backgroundRedSlider = findViewById(R.id.background_red_slider);
        backgroundGreenSlider = findViewById(R.id.background_green_slider);
        backgroundBlueSlider = findViewById(R.id.background_blue_slider);

        positionRadioGroup = findViewById(R.id.position_radiogroup);
        sizeSlider = findViewById(R.id.size_slider);
        autoCommitSlider = findViewById(R.id.auto_commit_slider);

        DisplayMetrics displayMetrics = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getMetrics(displayMetrics);
        int screenWidth = displayMetrics.widthPixels;
        sizeSlider.setValueTo(screenWidth);
        sizeSlider.setValueFrom(300);

        previewStrokesView = findViewById(R.id.strokesViewPreview);
        imeContainerPreview = findViewById(R.id.ime_container_preview);
        if (previewStrokesView != null) {
            previewStrokesView.setMainActivity(null);
        }
        previewContainer = findViewById(R.id.preview_container);

        Button clr = (Button) findViewById(R.id.buttonCLR);
        clr.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                previewStrokesView.clearDrawings();
            }
        });

        setupSliderListeners();
        setupRadioListeners();
    }

    /*
    @Override
    public void onBackPressed() {
        Intent intent = new Intent(SettingsActivity.this, MainActivity.class);
        startActivity(intent);
        super.onBackPressed();
    }
    */

    @Override
    protected void onResume() {
        super.onResume();
        loadSettings();
    }

    @Override
    protected void onPause() {
        super.onPause();
    }

    private void loadSettings() {
        int drawRed = sharedPreferences.getInt(KEY_DRAW_RED, 0);
        int drawGreen = sharedPreferences.getInt(KEY_DRAW_GREEN, 0);
        int drawBlue = sharedPreferences.getInt(KEY_DRAW_BLUE, 0);
        int thickness = sharedPreferences.getInt(KEY_DRAW_THICKNESS, 5);
        int bgRed = sharedPreferences.getInt(KEY_BACKGROUND_RED, 94);
        int bgGreen = sharedPreferences.getInt(KEY_BACKGROUND_GREEN, 94);
        int bgBlue = sharedPreferences.getInt(KEY_BACKGROUND_BLUE, 94);
        int position = sharedPreferences.getInt(KEY_POSITION, Gravity.CENTER);
        int size = sharedPreferences.getInt(KEY_SIZE, 300);
        float autoCommitValue = sharedPreferences.getFloat(KEY_AUTO_COMMIT_DELAY, 2.0f);

        drawRedSlider.setValue(drawRed);
        drawGreenSlider.setValue(drawGreen);
        drawBlueSlider.setValue(drawBlue);
        drawThicknessSlider.setValue(thickness);
        backgroundRedSlider.setValue(bgRed);
        backgroundGreenSlider.setValue(bgGreen);
        backgroundBlueSlider.setValue(bgBlue);
        sizeSlider.setValue(size);
        autoCommitSlider.setValue(autoCommitValue);

        if (position == Gravity.LEFT) {
            positionRadioGroup.check(R.id.position_left_radio);
        } else if (position == Gravity.CENTER) {
            positionRadioGroup.check(R.id.position_center_radio);
        } else {
            positionRadioGroup.check(R.id.position_right_radio);
        }

        updatePreview(drawRed, drawGreen, drawBlue, thickness, bgRed, bgGreen, bgBlue, position, size);
    }

    private void setupSliderListeners() {
        SharedPreferences.Editor editor = sharedPreferences.edit();

        drawRedSlider.addOnChangeListener((slider, value, fromUser) -> {
            editor.putInt(KEY_DRAW_RED, (int) value).apply();
            updatePreview();
        });

        drawGreenSlider.addOnChangeListener((slider, value, fromUser) -> {
            editor.putInt(KEY_DRAW_GREEN, (int) value).apply();
            updatePreview();
        });

        drawBlueSlider.addOnChangeListener((slider, value, fromUser) -> {
            editor.putInt(KEY_DRAW_BLUE, (int) value).apply();
            updatePreview();
        });

        drawThicknessSlider.addOnChangeListener((slider, value, fromUser) -> {
            editor.putInt(KEY_DRAW_THICKNESS, (int) value).apply();
            updatePreview();
        });

        backgroundRedSlider.addOnChangeListener((slider, value, fromUser) -> {
            editor.putInt(KEY_BACKGROUND_RED, (int) value).apply();
            updatePreview();
        });

        backgroundGreenSlider.addOnChangeListener((slider, value, fromUser) -> {
            editor.putInt(KEY_BACKGROUND_GREEN, (int) value).apply();
            updatePreview();
        });

        backgroundBlueSlider.addOnChangeListener((slider, value, fromUser) -> {
            editor.putInt(KEY_BACKGROUND_BLUE, (int) value).apply();
            updatePreview();
        });

        sizeSlider.addOnChangeListener((slider, value, fromUser) -> {
            editor.putInt(KEY_SIZE, (int) value).apply();
            updatePreview();
        });

        autoCommitSlider.addOnChangeListener((slider, value, fromUser) -> {
            editor.putFloat(KEY_AUTO_COMMIT_DELAY, value).apply();
        });
    }

    private void setupRadioListeners() {
        positionRadioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            int position;
            if (checkedId == R.id.position_left_radio) {
                position = Gravity.LEFT;
            } else if (checkedId == R.id.position_center_radio) {
                position = Gravity.CENTER;
            } else {
                position = Gravity.RIGHT;
            }
            sharedPreferences.edit().putInt(KEY_POSITION, position).apply();
            updatePreview();
        });
    }

    private void updatePreview() {
        int drawRed = (int) drawRedSlider.getValue();
        int drawGreen = (int) drawGreenSlider.getValue();
        int drawBlue = (int) drawBlueSlider.getValue();
        int thickness = (int) drawThicknessSlider.getValue();
        int bgRed = (int) backgroundRedSlider.getValue();
        int bgGreen = (int) backgroundGreenSlider.getValue();
        int bgBlue = (int) backgroundBlueSlider.getValue();
        int checkedId = positionRadioGroup.getCheckedRadioButtonId();
        int position;
        if (checkedId == R.id.position_left_radio) {
            position = Gravity.LEFT;
        } else if (checkedId == R.id.position_center_radio) {
            position = Gravity.CENTER;
        } else {
            position = Gravity.RIGHT;
        }
        int size = (int) sizeSlider.getValue();

        updatePreview(drawRed, drawGreen, drawBlue, thickness, bgRed, bgGreen, bgBlue, position, size);
    }

    private void updatePreview(int drawRed, int drawGreen, int drawBlue, int thickness, int bgRed, int bgGreen, int bgBlue, int position, int size) {
        if (previewStrokesView != null) {
            previewStrokesView.setPaintColor( (int)(drawRed / 100f * 255), (int)(drawGreen / 100f * 255), (int)(drawBlue / 100f * 255));
            previewStrokesView.setStrokeThickness(thickness);
            previewStrokesView.setBackgroundColor(Color.rgb((int)(bgRed / 100f * 255), (int)(bgGreen / 100f * 255), (int)(bgBlue / 100f * 255)));
            ViewGroup.LayoutParams params = previewStrokesView.getLayoutParams();
            params.height = size;
            previewStrokesView.setLayoutParams(params);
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
    }
}
