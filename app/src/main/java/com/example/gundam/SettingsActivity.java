package com.example.gundam;

import android.os.Bundle;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

/**
 * Every setting here changes the game, and each change is saved immediately
 * to SharedPreferences (Lab 8).
 */
public class SettingsActivity extends AppCompatActivity {

    private static final float MIN_SENSITIVITY = 0.6f;
    private static final float SENSITIVITY_STEP = 0.1f;

    private GameSettings settings;
    private SoundManager sounds;
    private TextView sensitivityValue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ScreenUtils.enterImmersive(this);
        setContentView(R.layout.activity_settings);
        ScreenUtils.padForCutout(findViewById(R.id.content));
        settings = new GameSettings(this);
        sounds = new SoundManager(this);

        ((TextView) findViewById(R.id.header_title)).setText(R.string.settings);
        findViewById(R.id.button_back).setOnClickListener(v -> finish());
        setUpDifficulty();
        setUpSound();
        setUpSwitches();
        setUpSensitivity();
    }

    private void setUpDifficulty() {
        RadioGroup group = findViewById(R.id.group_difficulty);
        group.check(MainActivity.radioIdFor(settings.getDifficulty()));
        group.setOnCheckedChangeListener((g, checkedId) ->
                settings.setDifficulty(MainActivity.difficultyFor(checkedId)));
    }

    private void setUpSound() {
        SwitchCompat soundSwitch = findViewById(R.id.switch_sound);
        SeekBar volume = findViewById(R.id.seek_volume);
        soundSwitch.setChecked(settings.isSoundOn());
        volume.setProgress(Math.round(settings.getVolume() * 10));
        volume.setEnabled(settings.isSoundOn());
        soundSwitch.setOnCheckedChangeListener((button, on) -> {
            settings.setSoundOn(on);
            volume.setEnabled(on);
            previewSound();
        });
        volume.setOnSeekBarChangeListener(new SimpleSeekBarListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                settings.setVolume(progress / 10f);
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                previewSound();
            }
        });
    }

    /** Plays a sample so the player hears the new volume straight away. */
    private void previewSound() {
        sounds.reloadSettings(settings);
        sounds.play(SoundManager.PICKUP);
    }

    private void setUpSwitches() {
        SwitchCompat vibration = findViewById(R.id.switch_vibration);
        vibration.setChecked(settings.isVibrationOn());
        vibration.setOnCheckedChangeListener((button, on) -> settings.setVibrationOn(on));

        SwitchCompat effects = findViewById(R.id.switch_effects);
        effects.setChecked(settings.isReducedEffects());
        effects.setOnCheckedChangeListener((button, on) -> settings.setReducedEffects(on));
    }

    private void setUpSensitivity() {
        SeekBar seek = findViewById(R.id.seek_sensitivity);
        sensitivityValue = findViewById(R.id.text_sensitivity);
        seek.setProgress(Math.round((settings.getSensitivity() - MIN_SENSITIVITY) / SENSITIVITY_STEP));
        showSensitivity(settings.getSensitivity());
        seek.setOnSeekBarChangeListener(new SimpleSeekBarListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                float value = MIN_SENSITIVITY + progress * SENSITIVITY_STEP;
                settings.setSensitivity(value);
                showSensitivity(value);
            }
        });
    }

    private void showSensitivity(float value) {
        sensitivityValue.setText(getString(R.string.settings_sensitivity_value, value));
    }

    @Override
    protected void onResume() {
        super.onResume();
        ScreenUtils.enterImmersive(this);
    }

    @Override
    protected void onDestroy() {
        sounds.release();
        super.onDestroy();
    }

    /** SeekBar has three callbacks; this lets each listener override only what it needs. */
    private abstract static class SimpleSeekBarListener implements SeekBar.OnSeekBarChangeListener {
        @Override
        public void onStartTrackingTouch(SeekBar bar) {
        }

        @Override
        public void onStopTrackingTouch(SeekBar bar) {
        }
    }
}
