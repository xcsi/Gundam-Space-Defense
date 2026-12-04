package com.example.gundam.game;

import java.util.ArrayList;
import java.util.Random;

/**
 * Decides what attacks the player and when.
 *
 * A level is a short list of waves. A wave spawns a few groups of enemies,
 * one group every spawn interval. When every enemy of the wave is gone,
 * there is a calm gap, then the next wave starts. When the last wave is
 * cleared the level is complete. Score never changes the level.
 */
public class WaveDirector {

    public enum Pattern { SINGLES, WEAVERS, DIVERS, ROW, V_FORMATION, HUNTERS, GUNSHIPS, SIDE_ATTACK, BOSS }

    private final GameEngine engine;
    private final Random random;
    private final ArrayList<Pattern> plan = new ArrayList<>();

    private int level;
    private int waveIndex;
    private int groupsLeft;
    private float spawnTimer;
    private float gapTimer;
    private Pattern lastPattern;

    // Side attacks and the boss are announced before they arrive.
    private float warningTime;
    private boolean warningFromLeft;
    private final float[] warningLanes = new float[3];
    private boolean bossWarning;

    public WaveDirector(GameEngine engine, Random random) {
        this.engine = engine;
        this.random = random;
    }

    public void startLevel(int newLevel) {
        level = newLevel;
        buildPlan();
        waveIndex = -1;
        groupsLeft = 0;
        gapTimer = 1.5f;
        warningTime = 0;
        bossWarning = false;
    }

    // ---------------------------------------------------------------- plan

    private void buildPlan() {
        plan.clear();
        int difficulty = engine.getDifficulty();
        boolean bossLevel = GameBalance.isBossLevel(level);
        int waves = bossLevel ? 2 : GameBalance.WAVES_PER_LEVEL[difficulty];
        ArrayList<Pattern> pool = allowedPatterns(difficulty);
        lastPattern = null;
        for (int i = 0; i < waves; i++) {
            Pattern next = (i == 0 && level == 1) ? Pattern.SINGLES : pickFrom(pool);
            plan.add(next);
            lastPattern = next;
        }
        if (bossLevel) {
            plan.add(Pattern.BOSS);
        }
    }

    /** New enemy behaviours are introduced gradually, level by level. */
    private ArrayList<Pattern> allowedPatterns(int difficulty) {
        ArrayList<Pattern> pool = new ArrayList<>();
        pool.add(Pattern.SINGLES);
        pool.add(Pattern.WEAVERS);
        if (level >= 2) {
            pool.add(Pattern.DIVERS);
            pool.add(Pattern.ROW);
        }
        if (level >= 3) {
            pool.add(Pattern.V_FORMATION);
            pool.add(Pattern.GUNSHIPS);
        }
        if (level >= 5) {
            // Gunships become twice as likely from level 5.
            pool.add(Pattern.GUNSHIPS);
        }
        int hardStart = difficulty == GameBalance.HARD ? 3 : 5;
        if (level >= hardStart) {
            pool.add(Pattern.HUNTERS);
        }
        if (level >= hardStart + 1) {
            pool.add(Pattern.SIDE_ATTACK);
        }
        if (level >= 5) {
            pool.remove(Pattern.SINGLES);
        }
        return pool;
    }

    private Pattern pickFrom(ArrayList<Pattern> pool) {
        Pattern choice = pool.get(random.nextInt(pool.size()));
        if (choice == lastPattern && pool.size() > 1) {
            choice = pool.get((pool.indexOf(choice) + 1) % pool.size());
        }
        return choice;
    }

    // -------------------------------------------------------------- update

    public void update(float dt) {
        if (warningTime > 0) {
            warningTime -= dt;
            if (warningTime <= 0) {
                finishWarning();
            }
            return;
        }
        if (groupsLeft > 0) {
            spawnTimer -= dt;
            if (spawnTimer <= 0) {
                spawnGroup(currentPattern());
                groupsLeft--;
                spawnTimer = GameBalance.spawnInterval(engine.getDifficulty(), level);
            }
            return;
        }
        if (engine.getEnemies().isEmpty() && !isLevelFinished()) {
            gapTimer -= dt;
            if (gapTimer <= 0) {
                startNextWave();
            }
        }
    }

    private void startNextWave() {
        waveIndex++;
        gapTimer = GameBalance.WAVE_GAP[engine.getDifficulty()];
        if (waveIndex >= plan.size()) {
            return;
        }
        Pattern pattern = currentPattern();
        groupsLeft = groupsFor(pattern);
        spawnTimer = 0;
        if (pattern == Pattern.BOSS) {
            warningTime = GameBalance.BOSS_WARNING_TIME;
            bossWarning = true;
            engine.getListener().onBossWarning();
        }
    }

    private int groupsFor(Pattern pattern) {
        int extra = Math.min(2, (level - 1) / 3);
        switch (pattern) {
            case BOSS:
                return 1;
            case GUNSHIPS:
                return level >= 5 ? 3 : 2;
            case SIDE_ATTACK:
                return 2;
            case ROW:
            case V_FORMATION:
                return 2 + extra / 2;
            default:
                return 3 + extra;
        }
    }

    public boolean isLevelFinished() {
        return waveIndex >= plan.size() - 1 && groupsLeft == 0 && warningTime <= 0
                && engine.getEnemies().isEmpty() && waveIndex >= 0;
    }

    private Pattern currentPattern() {
        return plan.get(Math.min(waveIndex, plan.size() - 1));
    }

    // ------------------------------------------------------------- spawning

    private void spawnGroup(Pattern pattern) {
        float width = engine.getWorldWidth();
        float speed = GameBalance.DRONE_SPEED[engine.getDifficulty()] * GameBalance.speedScale(level);
        switch (pattern) {
            case SINGLES:
                addDrone(Enemy.Movement.STRAIGHT, randomX(40), speed, 0);
                break;
            case WEAVERS:
                addDrone(Enemy.Movement.WEAVE, randomX(110), speed * 0.9f, 0);
                break;
            case DIVERS:
                float startX = random.nextBoolean() ? width * 0.2f : width * 0.8f;
                float sideways = (startX < width / 2 ? 1 : -1) * speed * 0.55f;
                addDrone(Enemy.Movement.DIAGONAL, startX, speed * 0.9f, sideways);
                break;
            case ROW:
                spawnRow(speed);
                break;
            case V_FORMATION:
                spawnVFormation(speed);
                break;
            case HUNTERS:
                spawnHunter(speed);
                break;
            case GUNSHIPS:
                spawnGunship(speed);
                break;
            case SIDE_ATTACK:
                announceSideAttack();
                break;
            case BOSS:
                // Spawned when the boss warning finishes.
                break;
        }
    }

    private void addDrone(Enemy.Movement movement, float x, float speed, float vx) {
        Enemy drone = new Enemy(Enemy.Type.DRONE, movement, x, -40f, 1, movement == Enemy.Movement.STRAIGHT ? 10 : 15);
        drone.setVelocity(vx, speed);
        if (random.nextFloat() < GameBalance.armedDroneChance(engine.getDifficulty(), level)) {
            drone.armSingleShot(0.6f + random.nextFloat() * 0.8f);
        }
        engine.addEnemy(drone);
    }

    private void spawnRow(float speed) {
        int count = level >= 6 ? 4 : 3;
        float spacing = 85f;
        float center = randomX(spacing * (count - 1) / 2f + 40f);
        for (int i = 0; i < count; i++) {
            float x = center + (i - (count - 1) / 2f) * spacing;
            addDrone(Enemy.Movement.STRAIGHT, x, speed * 0.85f, 0);
        }
    }

    private void spawnVFormation(float speed) {
        float center = randomX(150);
        float[][] offsets = {{0, 0}, {-60, -50}, {60, -50}, {-120, -100}, {120, -100}};
        for (float[] offset : offsets) {
            Enemy drone = new Enemy(Enemy.Type.DRONE, Enemy.Movement.STRAIGHT,
                    center + offset[0], -40f + offset[1], 1, 15);
            drone.setVelocity(0, speed * 0.8f);
            engine.addEnemy(drone);
        }
    }

    private void spawnHunter(float speed) {
        int health = level >= 7 ? 2 : 1;
        Enemy hunter = new Enemy(Enemy.Type.HUNTER, Enemy.Movement.HUNT, randomX(60), -40f, health, 25);
        hunter.setVelocity(0, speed * 0.9f);
        engine.addEnemy(hunter);
    }

    private void spawnGunship(float speed) {
        Enemy gunship = new Enemy(Enemy.Type.GUNSHIP, Enemy.Movement.HOVER, randomX(100), -45f, 3, 40);
        gunship.setVelocity(0, speed * 0.8f);
        float hoverY = engine.getWorldHeight() * (0.16f + random.nextFloat() * 0.08f);
        gunship.setHover(hoverY, GameBalance.GUNSHIP_FIRST_SHOT, level >= 6 ? 4 : 3);
        engine.addEnemy(gunship);
    }

    /** Side attacks fly across the upper part of the screen, never the player's zone. */
    private void announceSideAttack() {
        warningFromLeft = random.nextBoolean();
        float top = engine.getHudBottom() + 40f;
        float bottom = engine.getPlayer().getMinY() - 90f;
        for (int i = 0; i < warningLanes.length; i++) {
            warningLanes[i] = top + (bottom - top) * i / (warningLanes.length - 1f);
        }
        warningTime = GameBalance.SIDE_WARNING_TIME;
        bossWarning = false;
        engine.getListener().onSideAttackWarning();
    }

    private void finishWarning() {
        if (bossWarning) {
            spawnBoss();
            bossWarning = false;
            return;
        }
        float speed = GameBalance.DRONE_SPEED[engine.getDifficulty()] * 1.3f;
        float startX = warningFromLeft ? -40f : engine.getWorldWidth() + 40f;
        float vx = warningFromLeft ? speed : -speed;
        for (int i = 0; i < warningLanes.length; i++) {
            Enemy runner = new Enemy(Enemy.Type.DRONE, Enemy.Movement.SIDE,
                    startX - Math.signum(vx) * i * 70f, warningLanes[i], 1, 20);
            runner.setVelocity(vx, 18f);
            engine.addEnemy(runner);
        }
    }

    private void spawnBoss() {
        int difficulty = engine.getDifficulty();
        Boss boss = new Boss(engine.getWorldWidth() / 2f, GameBalance.bossHealth(difficulty, level));
        boss.setHover(engine.getHudBottom() + 90f, 1.5f, Integer.MAX_VALUE);
        engine.addEnemy(boss);
    }

    private float randomX(float margin) {
        float width = engine.getWorldWidth();
        float safeMargin = Math.min(margin, width / 2f - 1f);
        return safeMargin + random.nextFloat() * (width - 2 * safeMargin);
    }

    // ------------------------------------------------------- for drawing/HUD

    public boolean isSideWarningActive() {
        return warningTime > 0 && !bossWarning;
    }

    public boolean isBossWarningActive() {
        return warningTime > 0 && bossWarning;
    }

    public boolean isWarningFromLeft() {
        return warningFromLeft;
    }

    public float[] getWarningLanes() {
        return warningLanes;
    }

    public float getWarningTime() {
        return warningTime;
    }

    /** 1-based number of the wave in progress, for the HUD. */
    public int getWaveNumber() {
        return Math.max(1, Math.min(waveIndex + 1, plan.size()));
    }

    public int getWaveCount() {
        return plan.size();
    }
}
