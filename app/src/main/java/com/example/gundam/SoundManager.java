package com.example.gundam;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.SystemClock;

/**
 * Loads the short sound effects once into a SoundPool and plays them on demand.
 * Each sound has a minimum gap, so rapid fire cannot stack dozens of copies.
 */
public class SoundManager {

    public static final int SHOOT = 0;
    public static final int SHOOT_RAPID = 1;
    public static final int ENEMY_HIT = 2;
    public static final int EXPLOSION = 3;
    public static final int BIG_EXPLOSION = 4;
    public static final int DAMAGE = 5;
    public static final int PICKUP = 6;
    public static final int SHIELD = 7;
    public static final int LEVEL_CLEAR = 8;
    public static final int WARNING = 9;
    public static final int GAME_OVER = 10;
    public static final int CLICK = 11;

    private static final int[] RESOURCES = {
            R.raw.sfx_laser1, R.raw.sfx_laser2, R.raw.sfx_enemy_hit, R.raw.sfx_explosion,
            R.raw.sfx_explosion_big, R.raw.sfx_damage, R.raw.sfx_pickup, R.raw.sfx_shield,
            R.raw.sfx_level_clear, R.raw.sfx_warning, R.raw.sfx_lose, R.raw.sfx_click
    };
    /** Relative loudness, so the constant laser sits under the important sounds. */
    private static final float[] LOUDNESS = {0.35f, 0.3f, 0.5f, 0.7f, 1f, 1f, 0.9f, 0.9f, 0.9f, 0.8f, 1f, 0.6f};
    private static final long[] MIN_GAP_MS = {90, 90, 60, 50, 200, 200, 100, 150, 500, 500, 500, 40};

    private SoundPool pool;
    private final int[] soundIds = new int[RESOURCES.length];
    private final long[] lastPlayed = new long[RESOURCES.length];
    private boolean enabled;
    private float volume;

    public SoundManager(Context context) {
        AudioAttributes attributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        pool = new SoundPool.Builder().setMaxStreams(8).setAudioAttributes(attributes).build();
        for (int i = 0; i < RESOURCES.length; i++) {
            soundIds[i] = pool.load(context, RESOURCES[i], 1);
        }
        reloadSettings(new GameSettings(context));
    }

    public void reloadSettings(GameSettings settings) {
        enabled = settings.isSoundOn();
        volume = settings.getVolume();
    }

    public void play(int sound) {
        if (pool == null || !enabled || volume <= 0) {
            return;
        }
        long now = SystemClock.uptimeMillis();
        if (now - lastPlayed[sound] < MIN_GAP_MS[sound]) {
            return;
        }
        lastPlayed[sound] = now;
        float level = volume * LOUDNESS[sound];
        pool.play(soundIds[sound], level, level, 1, 0, 1f);
    }

    public void pauseAll() {
        if (pool != null) {
            pool.autoPause();
        }
    }

    public void resumeAll() {
        if (pool != null) {
            pool.autoResume();
        }
    }

    /** Must be called from onDestroy so the audio memory is given back. */
    public void release() {
        if (pool != null) {
            pool.release();
            pool = null;
        }
    }
}
