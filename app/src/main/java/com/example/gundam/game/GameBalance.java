package com.example.gundam.game;

/**
 * Every tuning number for the game lives here, so balancing never means
 * searching through movement or drawing code.
 *
 * Arrays are indexed by difficulty: [EASY, NORMAL, HARD].
 * Distances are world units (the play area is at least 480 x 800 units)
 * and times are seconds.
 */
public final class GameBalance {

    public static final int EASY = 0;
    public static final int NORMAL = 1;
    public static final int HARD = 2;

    // World size used to design the game. Real screens are never smaller.
    public static final float DESIGN_WIDTH = 480f;
    public static final float DESIGN_HEIGHT = 800f;
    public static final float MAX_PLAY_WIDTH = 720f;

    // Simulation step: the engine always advances in 1/120 s steps.
    public static final float FIXED_STEP = 1f / 120f;
    public static final float MAX_FRAME_TIME = 0.1f;

    // ----- Player -----
    public static final int[] MAX_HEALTH = {4, 3, 3};
    public static final float PLAYER_HIT_RADIUS = 18f;
    public static final float PLAYER_MAX_SPEED = 1300f;
    public static final float KEYBOARD_SPEED = 420f;
    public static final float FIRE_INTERVAL = 0.26f;
    public static final float RAPID_FIRE_INTERVAL = 0.13f;
    public static final float PLAYER_BULLET_SPEED = 760f;
    public static final float INVULNERABLE_TIME = 1.8f;
    public static final float[] SHIELD_TIME = {9f, 7f, 6f};
    public static final float[] RAPID_TIME = {10f, 8f, 7f};

    // ----- Waves and levels -----
    public static final int[] WAVES_PER_LEVEL = {4, 5, 6};
    public static final int BOSS_EVERY = 4;
    /** Seconds between spawns inside a wave on level 1 (the "spawn interval"). */
    public static final float[] FIRST_SPAWN_INTERVAL = {3.0f, 2.6f, 1.9f};
    public static final float[] MIN_SPAWN_INTERVAL = {1.9f, 1.5f, 1.0f};
    /** Calm period after a wave is cleared, before the next one starts. */
    public static final float[] WAVE_GAP = {3.2f, 2.6f, 1.8f};
    /** Calm period between levels ("SECTOR CLEAR" banner). */
    public static final float LEVEL_BREAK = 3.5f;
    public static final float SIDE_WARNING_TIME = 1.5f;
    public static final float BOSS_WARNING_TIME = 2.5f;

    // ----- Enemies -----
    public static final float[] DRONE_SPEED = {80f, 100f, 130f};
    /** Enemy bullet speed on a screen 900 units tall; scaled to the real height. */
    public static final float[] ENEMY_BULLET_SPEED = {160f, 190f, 240f};
    public static final float BULLET_REFERENCE_HEIGHT = 900f;
    /** Number of bullets in one mothership fan. */
    public static final int[] BOSS_FAN_SIZE = {3, 4, 4};
    public static final int[] MAX_ENEMY_BULLETS = {4, 6, 9};
    public static final float[] GUNSHIP_FIRE_INTERVAL = {3.4f, 2.8f, 2.0f};
    public static final float FIRE_WARNING_TIME = 0.6f;
    /** Gunships wait this long after stopping before their first shot. */
    public static final float GUNSHIP_FIRST_SHOT = 0.6f;
    /** From this level some drones carry one aimed shot. */
    public static final int ARMED_DRONE_LEVEL = 5;
    /** Share of drones that carry a shot, per difficulty, at ARMED_DRONE_LEVEL (+4% per level, at most double). */
    public static final float[] ARMED_DRONE_CHANCE = {0.18f, 0.28f, 0.38f};

    public static float armedDroneChance(int difficulty, int level) {
        if (level < ARMED_DRONE_LEVEL) {
            return 0f;
        }
        float base = ARMED_DRONE_CHANCE[difficulty];
        return Math.min(base * 2f, base + 0.04f * (level - ARMED_DRONE_LEVEL));
    }
    public static final int[] BOSS_HEALTH = {28, 40, 50};
    public static final float[] BOSS_FIRE_INTERVAL = {2.6f, 2.3f, 2.3f};

    // ----- Rewards -----
    public static final float[] DROP_CHANCE = {0.12f, 0.08f, 0.05f};
    public static final float COMBO_WINDOW = 1.6f;
    public static final int LEVEL_CLEAR_BONUS = 100;
    public static final int NO_DAMAGE_BONUS = 250;

    private GameBalance() {
    }

    /** Enemies speed up by 6% per level, at most +60%. */
    public static float speedScale(int level) {
        return 1f + 0.06f * Math.min(level - 1, 10);
    }

    /** Spawns get a little closer together each level, down to a floor. */
    public static float spawnInterval(int difficulty, int level) {
        float interval = FIRST_SPAWN_INTERVAL[difficulty] * (1f - 0.05f * (level - 1));
        return Math.max(MIN_SPAWN_INTERVAL[difficulty], interval);
    }

    public static int bossHealth(int difficulty, int level) {
        int bossNumber = level / BOSS_EVERY;
        return Math.round(BOSS_HEALTH[difficulty] * (1f + 0.25f * (bossNumber - 1)));
    }

    public static boolean isBossLevel(int level) {
        return level % BOSS_EVERY == 0;
    }

    public static String difficultyName(int difficulty) {
        if (difficulty == EASY) {
            return "EASY";
        }
        if (difficulty == HARD) {
            return "HARD";
        }
        return "NORMAL";
    }

    public static int clampDifficulty(int difficulty) {
        return Math.max(EASY, Math.min(HARD, difficulty));
    }
}
