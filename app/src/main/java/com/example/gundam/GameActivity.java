package com.example.gundam;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;

import com.example.gundam.game.GameBalance;
import com.example.gundam.game.GameEngine;
import com.example.gundam.game.GameListener;
import com.example.gundam.game.PowerUp;

/**
 * Hosts one round of the game. It connects the plain-Java engine to Android:
 * the Canvas view, sounds, vibration, the pause menu and the Activity lifecycle.
 */
public class GameActivity extends AppCompatActivity implements GameListener, GameView.Callback {

    public static final String EXTRA_PLAYER = "player";
    public static final String EXTRA_DIFFICULTY = "difficulty";

    private static final String TAG = "GundamLifecycle";
    private static final String STATE_LEVEL = "level";
    private static final String STATE_SCORE = "score";
    private static final String STATE_HEALTH = "health";
    private static final String STATE_KILLS = "kills";
    private static final String STATE_COMBO = "best_combo";
    private static final String STATE_TIME = "play_time";

    private GameView gameView;
    private View pauseOverlay;
    private Button soundButton;
    private TextView pauseStatus;
    private GameEngine engine;
    private GameSettings settings;
    private SoundManager sounds;
    private Vibrator vibrator;
    private String playerName;
    private int difficulty;
    private boolean startPaused;
    private int keyX;
    private int keyY;

    /** Pauses the game when headphones are unplugged, so sound does not suddenly blast (Lab 10). */
    private final BroadcastReceiver noisyReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (AudioManager.ACTION_AUDIO_BECOMING_NOISY.equals(intent.getAction()) && gameView.isRunning()) {
                pauseGame();
                Toast.makeText(context, R.string.headphones_paused, Toast.LENGTH_SHORT).show();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");
        ScreenUtils.enterImmersive(this);
        setContentView(R.layout.activity_game);

        settings = new GameSettings(this);
        sounds = new SoundManager(this);
        vibrator = getSystemService(Vibrator.class);
        playerName = getIntent().getStringExtra(EXTRA_PLAYER);
        difficulty = getIntent().getIntExtra(EXTRA_DIFFICULTY, GameBalance.NORMAL);

        engine = new GameEngine(difficulty, System.nanoTime());
        engine.setListener(this);
        if (savedInstanceState != null) {
            restoreRound(savedInstanceState);
            startPaused = true;
        }

        gameView = findViewById(R.id.game_view);
        gameView.applySettings(settings);
        gameView.setEngine(engine, this);
        setUpPauseMenu();
        handleCutout();
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (pauseOverlay.getVisibility() == View.VISIBLE) {
                    resumeGame();
                } else {
                    pauseGame();
                }
            }
        });
    }

    private void setUpPauseMenu() {
        pauseOverlay = findViewById(R.id.pause_overlay);
        pauseStatus = findViewById(R.id.pause_status);
        soundButton = findViewById(R.id.button_sound);
        findViewById(R.id.button_pause).setOnClickListener(v -> pauseGame());
        findViewById(R.id.button_resume).setOnClickListener(v -> resumeGame());
        soundButton.setOnClickListener(v -> toggleSound());
        findViewById(R.id.button_restart).setOnClickListener(v -> restartRound());
        findViewById(R.id.button_quit).setOnClickListener(v -> quitRound());
        updateSoundButton();
    }

    /** Keeps the HUD and the pause button clear of a camera notch. */
    private void handleCutout() {
        View pauseButton = findViewById(R.id.button_pause);
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) pauseButton.getLayoutParams();
        int baseTop = params.topMargin;
        int baseEnd = params.getMarginEnd();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root), (root, windowInsets) -> {
            Insets safe = ScreenUtils.safeInsets(windowInsets);
            gameView.setTopInset(safe.top);
            params.topMargin = baseTop + safe.top;
            params.setMarginEnd(baseEnd + safe.right);
            pauseButton.setLayoutParams(params);
            return windowInsets;
        });
    }

    // ----------------------------------------------------------- lifecycle

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "onStart");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "onResume");
        ScreenUtils.enterImmersive(this);
        ContextCompat.registerReceiver(this, noisyReceiver,
                new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), ContextCompat.RECEIVER_NOT_EXPORTED);
        sounds.resumeAll();
        if (startPaused) {
            showPauseMenu();
        } else {
            gameView.resume();
        }
    }

    @Override
    protected void onPause() {
        Log.d(TAG, "onPause");
        unregisterReceiver(noisyReceiver);
        if (gameView.isRunning()) {
            pauseGame();
        }
        startPaused = true;
        sounds.pauseAll();
        super.onPause();
    }

    @Override
    protected void onStop() {
        Log.d(TAG, "onStop");
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        Log.d(TAG, "onDestroy");
        sounds.release();
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_LEVEL, engine.getLevel());
        outState.putInt(STATE_SCORE, engine.getScore());
        outState.putInt(STATE_HEALTH, engine.getPlayer().health);
        outState.putInt(STATE_KILLS, engine.getKills());
        outState.putInt(STATE_COMBO, engine.getBestCombo());
        outState.putFloat(STATE_TIME, engine.getPlayTime());
    }

    private void restoreRound(Bundle state) {
        engine.restoreProgress(state.getInt(STATE_LEVEL, 1), state.getInt(STATE_SCORE),
                state.getInt(STATE_HEALTH, 3), state.getInt(STATE_KILLS),
                state.getInt(STATE_COMBO), state.getFloat(STATE_TIME));
    }

    // -------------------------------------------------------------- pause

    private void pauseGame() {
        gameView.pause();
        showPauseMenu();
    }

    private void showPauseMenu() {
        pauseStatus.setText(getString(R.string.hud_level, engine.getLevel()) + " · " + engine.getScore());
        pauseOverlay.setVisibility(View.VISIBLE);
        findViewById(R.id.button_resume).requestFocus();
    }

    private void resumeGame() {
        startPaused = false;
        pauseOverlay.setVisibility(View.GONE);
        sounds.play(SoundManager.CLICK);
        gameView.resume();
    }

    private void toggleSound() {
        settings.setSoundOn(!settings.isSoundOn());
        sounds.reloadSettings(settings);
        updateSoundButton();
        sounds.play(SoundManager.CLICK);
    }

    private void updateSoundButton() {
        soundButton.setText(settings.isSoundOn() ? R.string.sound_on : R.string.sound_off);
    }

    /** QUIT: a round with points ends on the Game Over screen, which saves the result. */
    private void quitRound() {
        if (engine != null && engine.getScore() > 0) {
            onRoundFinished(engine);
        } else {
            finish();
        }
    }

    private void restartRound() {
        // Keep the best score even when the round is abandoned.
        if (engine != null) {
            settings.submitScore(engine.getScore(), difficulty);
        }
        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra(EXTRA_PLAYER, playerName);
        intent.putExtra(EXTRA_DIFFICULTY, difficulty);
        startActivity(intent);
        finish();
    }

    // ------------------------------------------------------- end of round

    /** Explicit Intent with extras: the results travel to GameOverActivity (Lab 3). */
    @Override
    public void onRoundFinished(GameEngine finished) {
        Intent intent = new Intent(this, GameOverActivity.class);
        intent.putExtra(GameOverActivity.EXTRA_PLAYER, playerName);
        intent.putExtra(GameOverActivity.EXTRA_DIFFICULTY, difficulty);
        intent.putExtra(GameOverActivity.EXTRA_SCORE, finished.getScore());
        intent.putExtra(GameOverActivity.EXTRA_LEVEL, finished.getLevel());
        intent.putExtra(GameOverActivity.EXTRA_KILLS, finished.getKills());
        intent.putExtra(GameOverActivity.EXTRA_COMBO, finished.getBestCombo());
        intent.putExtra(GameOverActivity.EXTRA_SECONDS, Math.round(finished.getPlayTime()));
        startActivity(intent);
        finish();
    }

    // -------------------------------------------------------- engine events

    @Override
    public void onPlayerShoot() {
        sounds.play(engine.getPlayer().isRapidFire() ? SoundManager.SHOOT_RAPID : SoundManager.SHOOT);
    }

    @Override
    public void onEnemyHit() {
        sounds.play(SoundManager.ENEMY_HIT);
    }

    @Override
    public void onEnemyDestroyed(boolean bigExplosion) {
        sounds.play(bigExplosion ? SoundManager.BIG_EXPLOSION : SoundManager.EXPLOSION);
    }

    @Override
    public void onPlayerDamaged() {
        sounds.play(SoundManager.DAMAGE);
        gameView.showDamage();
        vibrate();
    }

    @Override
    public void onShieldBlocked() {
        sounds.play(SoundManager.SHIELD);
    }

    @Override
    public void onPowerUpCollected(PowerUp.Type type) {
        sounds.play(type == PowerUp.Type.SHIELD ? SoundManager.SHIELD : SoundManager.PICKUP);
    }

    @Override
    public void onSideAttackWarning() {
        sounds.play(SoundManager.WARNING);
    }

    @Override
    public void onBossWarning() {
        sounds.play(SoundManager.WARNING);
    }

    @Override
    public void onLevelComplete(int level) {
        sounds.play(SoundManager.LEVEL_CLEAR);
    }

    @Override
    public void onGameOver() {
        sounds.play(SoundManager.BIG_EXPLOSION);
        sounds.play(SoundManager.GAME_OVER);
        vibrate();
    }

    @SuppressWarnings("deprecation") // vibrate(long) is the only option before Android 8
    private void vibrate() {
        if (!settings.isVibrationOn() || vibrator == null || !vibrator.hasVibrator()) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE));
        } else {
            vibrator.vibrate(40);
        }
    }

    // ----------------------------------------------- keyboard (emulator)

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        switch (event.getKeyCode()) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_A:
                keyX = down ? -1 : 0;
                break;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_D:
                keyX = down ? 1 : 0;
                break;
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_W:
                keyY = down ? -1 : 0;
                break;
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_S:
                keyY = down ? 1 : 0;
                break;
            case KeyEvent.KEYCODE_P:
            case KeyEvent.KEYCODE_ESCAPE:
                if (down && event.getRepeatCount() == 0) {
                    getOnBackPressedDispatcher().onBackPressed();
                }
                return true;
            default:
                return super.dispatchKeyEvent(event);
        }
        if (pauseOverlay.getVisibility() == View.VISIBLE) {
            return super.dispatchKeyEvent(event);
        }
        engine.setKeyboardDirection(keyX, keyY);
        return true;
    }
}
