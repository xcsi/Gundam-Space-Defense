package com.example.gundam;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.gundam.game.GameBalance;

/** Reads and writes every saved preference in one place (SharedPreferences, Lab 8). */
public class GameSettings {

    private static final String FILE = "gundam";
    private static final String KEY_DIFFICULTY = "difficulty";
    private static final String KEY_SOUND = "sound";
    private static final String KEY_VOLUME = "volume";
    private static final String KEY_VIBRATION = "vibration";
    private static final String KEY_REDUCED_EFFECTS = "reduced_fx";
    private static final String KEY_SENSITIVITY = "touch_sensitivity";
    private static final String KEY_PLAYER_NAME = "player_name";
    private static final String KEY_BEST_SCORE = "best_score";
    private static final String KEY_BEST_DIFFICULTY = "best_score_difficulty";

    private final SharedPreferences prefs;

    public GameSettings(Context context) {
        prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public int getDifficulty() {
        return GameBalance.clampDifficulty(prefs.getInt(KEY_DIFFICULTY, GameBalance.NORMAL));
    }

    public void setDifficulty(int difficulty) {
        prefs.edit().putInt(KEY_DIFFICULTY, GameBalance.clampDifficulty(difficulty)).apply();
    }

    public boolean isSoundOn() {
        return prefs.getBoolean(KEY_SOUND, true);
    }

    public void setSoundOn(boolean on) {
        prefs.edit().putBoolean(KEY_SOUND, on).apply();
    }

    /** Volume from 0.0 to 1.0. */
    public float getVolume() {
        return prefs.getFloat(KEY_VOLUME, 0.7f);
    }

    public void setVolume(float volume) {
        prefs.edit().putFloat(KEY_VOLUME, volume).apply();
    }

    public boolean isVibrationOn() {
        return prefs.getBoolean(KEY_VIBRATION, true);
    }

    public void setVibrationOn(boolean on) {
        prefs.edit().putBoolean(KEY_VIBRATION, on).apply();
    }

    public boolean isReducedEffects() {
        return prefs.getBoolean(KEY_REDUCED_EFFECTS, false);
    }

    public void setReducedEffects(boolean on) {
        prefs.edit().putBoolean(KEY_REDUCED_EFFECTS, on).apply();
    }

    /** Ship movement per finger movement, from 0.6 to 1.4. */
    public float getSensitivity() {
        return prefs.getFloat(KEY_SENSITIVITY, 1.0f);
    }

    public void setSensitivity(float sensitivity) {
        prefs.edit().putFloat(KEY_SENSITIVITY, sensitivity).apply();
    }

    public String getPlayerName() {
        return prefs.getString(KEY_PLAYER_NAME, "");
    }

    public void setPlayerName(String name) {
        prefs.edit().putString(KEY_PLAYER_NAME, name).apply();
    }

    public int getBestScore() {
        return prefs.getInt(KEY_BEST_SCORE, 0);
    }

    public int getBestScoreDifficulty() {
        return prefs.getInt(KEY_BEST_DIFFICULTY, GameBalance.NORMAL);
    }

    /** Saves the score if it beats the old best. Returns true for a new best. */
    public boolean submitScore(int score, int difficulty) {
        if (score <= getBestScore()) {
            return false;
        }
        prefs.edit().putInt(KEY_BEST_SCORE, score).putInt(KEY_BEST_DIFFICULTY, difficulty).apply();
        return true;
    }
}
