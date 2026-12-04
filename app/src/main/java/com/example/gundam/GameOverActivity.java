package com.example.gundam;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.gundam.data.ScoreDatabase;
import com.example.gundam.data.ScoreRecord;
import com.example.gundam.game.GameBalance;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Shows the result of a round, saves it once to the database and offers
 * Play Again, Share, Main Menu and Leaderboard.
 */
public class GameOverActivity extends AppCompatActivity {

    public static final String EXTRA_PLAYER = "player";
    public static final String EXTRA_DIFFICULTY = "difficulty";
    public static final String EXTRA_SCORE = "score";
    public static final String EXTRA_LEVEL = "level";
    public static final String EXTRA_KILLS = "kills";
    public static final String EXTRA_COMBO = "combo";
    public static final String EXTRA_SECONDS = "seconds";

    private static final String STATE_NEW_BEST = "new_best";

    private final ExecutorService databaseThread = Executors.newSingleThreadExecutor();
    private final Handler mainThread = new Handler(Looper.getMainLooper());
    private SoundManager sounds;
    private String playerName;
    private int difficulty;
    private int score;
    private int level;
    private boolean newBest;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ScreenUtils.enterImmersive(this);
        setContentView(R.layout.activity_game_over);
        ScreenUtils.padForCutout(findViewById(R.id.root));
        sounds = new SoundManager(this);

        Intent intent = getIntent();
        playerName = intent.getStringExtra(EXTRA_PLAYER);
        difficulty = intent.getIntExtra(EXTRA_DIFFICULTY, GameBalance.NORMAL);
        score = intent.getIntExtra(EXTRA_SCORE, 0);
        level = intent.getIntExtra(EXTRA_LEVEL, 1);

        GameSettings settings = new GameSettings(this);
        if (savedInstanceState == null) {
            // First creation only: a rotation must not save the same result twice.
            newBest = settings.submitScore(score, difficulty);
            saveResult();
        } else {
            newBest = savedInstanceState.getBoolean(STATE_NEW_BEST);
        }
        showResult(intent, settings.getBestScore());
        setUpButtons();
    }

    private void showResult(Intent intent, int bestScore) {
        ((TextView) findViewById(R.id.text_pilot)).setText(
                playerName + " · " + GameBalance.difficultyName(difficulty));
        ((TextView) findViewById(R.id.text_score)).setText(String.valueOf(score));
        findViewById(R.id.text_new_best).setVisibility(newBest ? View.VISIBLE : View.GONE);
        int seconds = intent.getIntExtra(EXTRA_SECONDS, 0);
        setStat(R.id.stat_level, String.valueOf(level), R.string.stat_level);
        setStat(R.id.stat_best, String.valueOf(bestScore), R.string.stat_best);
        setStat(R.id.stat_kills, String.valueOf(intent.getIntExtra(EXTRA_KILLS, 0)), R.string.stat_kills);
        setStat(R.id.stat_combo, String.valueOf(intent.getIntExtra(EXTRA_COMBO, 0)), R.string.stat_combo);
        setStat(R.id.stat_time, String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60), R.string.stat_time);
    }

    private void setStat(int cellId, String value, int labelRes) {
        View cell = findViewById(cellId);
        ((TextView) cell.findViewById(R.id.stat_value)).setText(value);
        ((TextView) cell.findViewById(R.id.stat_label)).setText(labelRes);
    }

    private void setUpButtons() {
        findViewById(R.id.button_play_again).setOnClickListener(v -> {
            sounds.play(SoundManager.CLICK);
            Intent again = new Intent(this, GameActivity.class);
            again.putExtra(GameActivity.EXTRA_PLAYER, playerName);
            again.putExtra(GameActivity.EXTRA_DIFFICULTY, difficulty);
            startActivity(again);
            finish();
        });
        findViewById(R.id.button_share).setOnClickListener(v -> shareScore());
        findViewById(R.id.button_menu).setOnClickListener(v -> finish());
        findViewById(R.id.button_leaderboard).setOnClickListener(v -> {
            startActivity(new Intent(this, LeaderboardActivity.class));
            finish();
        });
    }

    /** Implicit Intent: Android shows every app that can share text (Lab 4). */
    private void shareScore() {
        String text = getString(R.string.share_text, score, level, GameBalance.difficultyName(difficulty));
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(send, getString(R.string.share_chooser)));
    }

    /** Database work runs on a background thread; the Toast is posted back to the UI thread. */
    private void saveResult() {
        String date = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date());
        ScoreRecord record = new ScoreRecord(playerName, score, level, GameBalance.difficultyName(difficulty), date);
        databaseThread.execute(() -> {
            boolean saved;
            try {
                ScoreDatabase.getInstance(getApplicationContext()).scoreDao().insert(record);
                saved = true;
            } catch (RuntimeException error) {
                Log.e("GundamDatabase", "Could not save the result", error);
                saved = false;
            }
            int message = saved ? R.string.saved_record : R.string.save_failed;
            mainThread.post(() -> Toast.makeText(this, message, Toast.LENGTH_SHORT).show());
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        ScreenUtils.enterImmersive(this);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_NEW_BEST, newBest);
    }

    @Override
    protected void onDestroy() {
        databaseThread.shutdown();
        sounds.release();
        super.onDestroy();
    }
}
