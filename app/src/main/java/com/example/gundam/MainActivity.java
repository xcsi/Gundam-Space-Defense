package com.example.gundam;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.gundam.game.GameBalance;

import java.util.Locale;

/**
 * The main menu. PLAY opens the pilot dialog; the other buttons open
 * Leaderboard, Settings and How to Play with explicit Intents (Lab 1-3).
 */
public class MainActivity extends AppCompatActivity {

    private GameSettings settings;
    private SoundManager sounds;
    private final ObjectAnimator[] animators = new ObjectAnimator[2];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ScreenUtils.enterImmersive(this);
        setContentView(R.layout.activity_main);
        ScreenUtils.padForCutout(findViewById(R.id.menu_content));
        settings = new GameSettings(this);
        sounds = new SoundManager(this);

        findViewById(R.id.button_play).setOnClickListener(v -> {
            sounds.play(SoundManager.CLICK);
            showPilotDialog();
        });
        findViewById(R.id.button_leaderboard).setOnClickListener(v -> open(LeaderboardActivity.class));
        findViewById(R.id.button_settings).setOnClickListener(v -> open(SettingsActivity.class));
        findViewById(R.id.button_help).setOnClickListener(v -> open(HelpActivity.class));
        startShipAnimation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ScreenUtils.enterImmersive(this);
        sounds.reloadSettings(settings);
        showBestScore();
    }

    @Override
    protected void onDestroy() {
        for (ObjectAnimator animator : animators) {
            if (animator != null) {
                animator.cancel();
            }
        }
        sounds.release();
        super.onDestroy();
    }

    private void open(Class<?> screen) {
        sounds.play(SoundManager.CLICK);
        startActivity(new Intent(this, screen));
    }

    private void showBestScore() {
        TextView best = findViewById(R.id.best_score);
        String difficulty = GameBalance.difficultyName(settings.getBestScoreDifficulty());
        best.setText(String.format(Locale.US, "%s  %06d  ·  %s",
                getString(R.string.best_score_label), settings.getBestScore(), difficulty));
    }

    /** The ship gently floats and its engine flickers: two simple property animations. */
    private void startShipAnimation() {
        View ship = findViewById(R.id.hero_ship);
        View glow = findViewById(R.id.engine_glow);
        float lift = -10f * getResources().getDisplayMetrics().density;
        animators[0] = ObjectAnimator.ofFloat(ship, View.TRANSLATION_Y, 0f, lift);
        animators[1] = ObjectAnimator.ofFloat(glow, View.SCALE_Y, 0.75f, 1.15f);
        animators[0].setDuration(1800);
        animators[1].setDuration(160);
        for (ObjectAnimator animator : animators) {
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setRepeatMode(ValueAnimator.REVERSE);
            animator.start();
        }
        glow.setPivotY(0f);
    }

    // ------------------------------------------------------- pilot dialog

    /** AlertDialog with a custom layout: call sign + difficulty (Lab 6). */
    private void showPilotDialog() {
        View content = LayoutInflater.from(this).inflate(R.layout.dialog_player_name, null);
        EditText nameInput = content.findViewById(R.id.input_name);
        RadioGroup difficultyGroup = content.findViewById(R.id.group_difficulty);
        nameInput.setText(settings.getPlayerName());
        nameInput.setSelection(nameInput.getText().length());
        difficultyGroup.check(radioIdFor(settings.getDifficulty()));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(content)
                .setPositiveButton(R.string.launch, (d, which) -> launch(nameInput, difficultyGroup))
                .setNegativeButton(R.string.cancel, null)
                .create();
        nameInput.setOnEditorActionListener((view, actionId, event) -> {
            boolean enter = event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER;
            if (actionId == EditorInfo.IME_ACTION_GO || enter) {
                dialog.dismiss();
                launch(nameInput, difficultyGroup);
                return true;
            }
            return false;
        });
        dialog.show();
    }

    private void launch(EditText nameInput, RadioGroup difficultyGroup) {
        String name = nameInput.getText().toString().trim().toUpperCase(Locale.US);
        if (name.isEmpty()) {
            name = getString(R.string.default_pilot);
        }
        int difficulty = difficultyFor(difficultyGroup.getCheckedRadioButtonId());
        settings.setPlayerName(name);
        settings.setDifficulty(difficulty);

        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra(GameActivity.EXTRA_PLAYER, name);
        intent.putExtra(GameActivity.EXTRA_DIFFICULTY, difficulty);
        startActivity(intent);
    }

    static int radioIdFor(int difficulty) {
        if (difficulty == GameBalance.EASY) {
            return R.id.radio_easy;
        }
        return difficulty == GameBalance.HARD ? R.id.radio_hard : R.id.radio_normal;
    }

    static int difficultyFor(int radioId) {
        if (radioId == R.id.radio_easy) {
            return GameBalance.EASY;
        }
        return radioId == R.id.radio_hard ? GameBalance.HARD : GameBalance.NORMAL;
    }
}
