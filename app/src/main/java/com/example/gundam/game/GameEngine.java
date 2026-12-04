package com.example.gundam.game;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;

/**
 * The rules of the game, written in plain Java (no Android classes), so the
 * same code runs in the app and in unit tests.
 *
 * GameView calls {@link #update(float)} once per frame with the real elapsed
 * time. The engine splits that time into fixed 1/120 s steps, so the game
 * runs at the same speed on 60 Hz, 90 Hz and 120 Hz screens.
 */
public final class GameEngine {

    public enum State { PLAYING, LEVEL_BREAK, GAME_OVER }

    private static final GameListener SILENT = new SilentListener();

    private final int difficulty;
    private final Random random;
    private GameListener listener = SILENT;

    private final Player player;
    private final WaveDirector director;
    private final ArrayList<Enemy> enemies = new ArrayList<>();
    private final ArrayList<Bullet> playerBullets = new ArrayList<>();
    private final ArrayList<Bullet> enemyBullets = new ArrayList<>();
    private final ArrayList<PowerUp> powerUps = new ArrayList<>();
    private final ArrayList<Effect> effects = new ArrayList<>();

    private float worldWidth = GameBalance.DESIGN_WIDTH;
    private float worldHeight = GameBalance.DESIGN_HEIGHT;
    private float hudBottom = 90f;
    private boolean started;

    private State state = State.PLAYING;
    private float accumulator;
    private float stateTimer;
    private int keyboardX;
    private int keyboardY;

    private int level = 1;
    private int score;
    private int kills;
    private int combo;
    private int bestCombo;
    private float comboTimer;
    private float playTime;
    private float levelTime;
    private int hitsThisLevel;
    private float levelBannerTime;

    public GameEngine(int difficulty, long seed) {
        this.difficulty = GameBalance.clampDifficulty(difficulty);
        this.random = new Random(seed);
        this.player = new Player(GameBalance.MAX_HEALTH[this.difficulty]);
        this.director = new WaveDirector(this, random);
    }

    public void setListener(GameListener listener) {
        this.listener = listener == null ? SILENT : listener;
    }

    /**
     * Called whenever the screen size changes. hudBottom is the height (in
     * world units) covered by the score bar, so the ship never flies under it.
     */
    public void setWorldSize(float width, float height, float hudBottom) {
        float oldWidth = worldWidth;
        float oldHeight = worldHeight;
        worldWidth = width;
        worldHeight = height;
        this.hudBottom = hudBottom;
        float minY = Math.max(hudBottom + 140f, height * 0.42f);
        player.setBounds(36f, width - 36f, minY, height - 56f);
        if (!started) {
            started = true;
            player.placeAt(width / 2f, height * 0.82f);
            director.startLevel(level);
            levelBannerTime = 2.2f;
        } else if (oldWidth != width || oldHeight != height) {
            player.placeAt(player.x * width / oldWidth, player.y * height / oldHeight);
        }
    }

    // ------------------------------------------------------------- the loop

    public void update(float frameSeconds) {
        accumulator += Math.min(frameSeconds, GameBalance.MAX_FRAME_TIME);
        while (accumulator >= GameBalance.FIXED_STEP) {
            step(GameBalance.FIXED_STEP);
            accumulator -= GameBalance.FIXED_STEP;
        }
    }

    private void step(float dt) {
        updateEffects(dt);
        if (state == State.GAME_OVER) {
            stateTimer += dt;
            moveObjects(dt);
            return;
        }
        playTime += dt;
        levelTime += dt;
        levelBannerTime = Math.max(0, levelBannerTime - dt);
        updateCombo(dt);

        player.moveTargetBy(keyboardX * GameBalance.KEYBOARD_SPEED * dt,
                keyboardY * GameBalance.KEYBOARD_SPEED * dt);
        player.update(dt);

        if (state == State.PLAYING) {
            autoFire();
            director.update(dt);
        }
        moveObjects(dt);
        CollisionManager.checkAll(this);
        removeDeadObjects();

        if (state == State.PLAYING && director.isLevelFinished()) {
            finishLevel();
        } else if (state == State.LEVEL_BREAK) {
            stateTimer -= dt;
            if (stateTimer <= 0) {
                startNextLevel();
            }
        }
    }

    private void autoFire() {
        if (player.fireCooldown > 0) {
            return;
        }
        float noseY = player.y - 34f;
        if (player.isRapidFire()) {
            playerBullets.add(new Bullet(player.x - 14f, noseY, 0, -GameBalance.PLAYER_BULLET_SPEED, true));
            playerBullets.add(new Bullet(player.x + 14f, noseY, 0, -GameBalance.PLAYER_BULLET_SPEED, true));
            player.fireCooldown = GameBalance.RAPID_FIRE_INTERVAL;
        } else {
            playerBullets.add(new Bullet(player.x, noseY, 0, -GameBalance.PLAYER_BULLET_SPEED, true));
            player.fireCooldown = GameBalance.FIRE_INTERVAL;
        }
        listener.onPlayerShoot();
    }

    private void moveObjects(float dt) {
        for (Bullet bullet : playerBullets) {
            bullet.update(dt);
        }
        for (Bullet bullet : enemyBullets) {
            bullet.update(dt);
        }
        for (int i = 0; i < enemies.size(); i++) {
            enemies.get(i).update(dt, this);
        }
        for (PowerUp powerUp : powerUps) {
            powerUp.update(dt);
        }
    }

    private void removeDeadObjects() {
        removeLost(playerBullets, 40f);
        removeLost(enemyBullets, 40f);
        removeLost(powerUps, 40f);
        Iterator<Enemy> it = enemies.iterator();
        while (it.hasNext()) {
            Enemy enemy = it.next();
            boolean pastBottom = enemy.y > worldHeight + 80f;
            boolean escaped = pastBottom || enemy.x < -120f || enemy.x > worldWidth + 120f;
            if (enemy.alive && pastBottom) {
                // An enemy that slips past the ship breaks through the defence line:
                // it costs one hull point (blocked by the shield or by invulnerability).
                hitPlayer(enemy.x, worldHeight - 20f);
            }
            if (!enemy.alive || escaped) {
                it.remove();
            }
        }
    }

    private void removeLost(ArrayList<? extends GameObject> list, float margin) {
        Iterator<? extends GameObject> it = list.iterator();
        while (it.hasNext()) {
            GameObject object = it.next();
            if (!object.alive || object.isOutside(worldWidth, worldHeight, margin)) {
                it.remove();
            }
        }
    }

    private void updateEffects(float dt) {
        Iterator<Effect> it = effects.iterator();
        while (it.hasNext()) {
            Effect effect = it.next();
            effect.age += dt;
            if (effect.isFinished()) {
                it.remove();
            }
        }
    }

    private void updateCombo(float dt) {
        comboTimer -= dt;
        if (comboTimer <= 0) {
            combo = 0;
        }
    }

    // ------------------------------------------------------------ levels

    private void finishLevel() {
        state = State.LEVEL_BREAK;
        stateTimer = GameBalance.LEVEL_BREAK;
        int bonus = GameBalance.LEVEL_CLEAR_BONUS * level;
        if (hitsThisLevel == 0) {
            bonus += GameBalance.NO_DAMAGE_BONUS;
        }
        score += bonus;
        effects.add(new Effect(Effect.Kind.SCORE_TEXT, worldWidth / 2f, worldHeight * 0.42f, bonus));
        dropSupplies();
        listener.onLevelComplete(level);
    }

    /** One guaranteed supply capsule between levels gives a recovery opportunity. */
    private void dropSupplies() {
        PowerUp.Type type = player.health < player.maxHealth ? PowerUp.Type.HEALTH : PowerUp.Type.SHIELD;
        powerUps.add(new PowerUp(type, worldWidth / 2f, hudBottom + 20f));
    }

    private void startNextLevel() {
        level++;
        levelTime = 0;
        hitsThisLevel = 0;
        state = State.PLAYING;
        levelBannerTime = 2.2f;
        director.startLevel(level);
    }

    // ---------------------------------------- called by WaveDirector/enemies

    void addEnemy(Enemy enemy) {
        enemies.add(enemy);
    }

    /** Fires a bullet towards where the player is now. */
    void fireAimedBullet(float x, float y, float spread) {
        float dx = player.x - x;
        float dy = Math.max(60f, player.y - y);
        float angle = (float) Math.atan2(dx, dy) + spread;
        addEnemyBullet(x, y, angle);
    }

    /** Fires a bullet straight down, turned by the given angle in radians. */
    void fireStraightBullet(float x, float y, float angle) {
        addEnemyBullet(x, y, angle);
    }

    private void addEnemyBullet(float x, float y, float angle) {
        if (enemyBullets.size() >= GameBalance.MAX_ENEMY_BULLETS[difficulty]) {
            return;
        }
        // Bullets cross the screen in the same time on short and tall phones.
        float speed = GameBalance.ENEMY_BULLET_SPEED[difficulty] * worldHeight / GameBalance.BULLET_REFERENCE_HEIGHT;
        float vx = (float) Math.sin(angle) * speed;
        float vy = (float) Math.cos(angle) * speed;
        enemyBullets.add(new Bullet(x, y, vx, vy, false));
    }

    // ---------------------------------------- called by CollisionManager

    void damageEnemy(Enemy enemy) {
        if (enemy.takeHit(1)) {
            destroyEnemy(enemy, true);
        } else {
            listener.onEnemyHit();
        }
    }

    void destroyEnemy(Enemy enemy, boolean shotByPlayer) {
        enemy.alive = false;
        boolean big = enemy.type == Enemy.Type.BOSS || enemy.type == Enemy.Type.GUNSHIP;
        effects.add(new Effect(big ? Effect.Kind.BIG_EXPLOSION : Effect.Kind.EXPLOSION, enemy.x, enemy.y, 0));
        listener.onEnemyDestroyed(big);
        if (!shotByPlayer) {
            return;
        }
        kills++;
        combo = comboTimer > 0 ? combo + 1 : 1;
        comboTimer = GameBalance.COMBO_WINDOW;
        bestCombo = Math.max(bestCombo, combo);
        int gained = enemy.points * getComboMultiplier();
        score += gained;
        effects.add(new Effect(Effect.Kind.SCORE_TEXT, enemy.x, enemy.y, gained));
        maybeDropPowerUp(enemy);
    }

    private void maybeDropPowerUp(Enemy enemy) {
        if (enemy.type == Enemy.Type.BOSS) {
            powerUps.add(new PowerUp(PowerUp.Type.HEALTH, enemy.x - 40f, enemy.y));
            powerUps.add(new PowerUp(PowerUp.Type.RAPID_FIRE, enemy.x + 40f, enemy.y));
        } else if (random.nextFloat() < GameBalance.DROP_CHANCE[difficulty]) {
            powerUps.add(new PowerUp(PowerUp.chooseType(random, player), enemy.x, enemy.y));
        }
    }

    void hitPlayer(float fromX, float fromY) {
        if (state == State.GAME_OVER || player.invulnerableTime > 0) {
            return;
        }
        if (player.hasShield()) {
            effects.add(new Effect(Effect.Kind.SHIELD_HIT, fromX, fromY, 0));
            listener.onShieldBlocked();
            return;
        }
        player.health--;
        hitsThisLevel++;
        combo = 0;
        comboTimer = 0;
        player.invulnerableTime = GameBalance.INVULNERABLE_TIME;
        listener.onPlayerDamaged();
        if (player.health <= 0) {
            endGame();
        }
    }

    void collectPowerUp(PowerUp.Type type) {
        if (type == PowerUp.Type.HEALTH) {
            player.health = Math.min(player.maxHealth, player.health + 1);
        } else if (type == PowerUp.Type.SHIELD) {
            player.shieldTime = GameBalance.SHIELD_TIME[difficulty];
        } else {
            player.rapidFireTime = GameBalance.RAPID_TIME[difficulty];
        }
        listener.onPowerUpCollected(type);
    }

    private void endGame() {
        state = State.GAME_OVER;
        stateTimer = 0;
        effects.add(new Effect(Effect.Kind.BIG_EXPLOSION, player.x, player.y, 0));
        listener.onGameOver();
    }

    // ------------------------------------------------------------- input

    public void movePlayerBy(float dx, float dy) {
        if (state != State.GAME_OVER) {
            player.moveTargetBy(dx, dy);
        }
    }

    public void setKeyboardDirection(int x, int y) {
        keyboardX = x;
        keyboardY = y;
    }

    // ------------------------------------------------- save and restore

    /**
     * Restarts the given level with the saved progress. Enemies are not saved:
     * after the app is recreated the level begins again from its first wave.
     */
    public void restoreProgress(int savedLevel, int savedScore, int savedHealth, int savedKills,
                                int savedBestCombo, float savedPlayTime) {
        level = Math.max(1, savedLevel);
        score = savedScore;
        player.health = Math.max(1, Math.min(player.maxHealth, savedHealth));
        kills = savedKills;
        bestCombo = savedBestCombo;
        playTime = savedPlayTime;
        director.startLevel(level);
    }

    // ------------------------------------------------------------ getters

    public int getComboMultiplier() {
        if (combo >= 6) {
            return 3;
        }
        return combo >= 3 ? 2 : 1;
    }

    public boolean isGameOverFinished() {
        return state == State.GAME_OVER && stateTimer > 1.4f;
    }

    public State getState() {
        return state;
    }

    public Player getPlayer() {
        return player;
    }

    public ArrayList<Enemy> getEnemies() {
        return enemies;
    }

    public ArrayList<Bullet> getPlayerBullets() {
        return playerBullets;
    }

    public ArrayList<Bullet> getEnemyBullets() {
        return enemyBullets;
    }

    public ArrayList<PowerUp> getPowerUps() {
        return powerUps;
    }

    public ArrayList<Effect> getEffects() {
        return effects;
    }

    public WaveDirector getDirector() {
        return director;
    }

    GameListener getListener() {
        return listener;
    }

    public int getDifficulty() {
        return difficulty;
    }

    public float getWorldWidth() {
        return worldWidth;
    }

    public float getWorldHeight() {
        return worldHeight;
    }

    public float getHudBottom() {
        return hudBottom;
    }

    public int getLevel() {
        return level;
    }

    public int getScore() {
        return score;
    }

    public int getKills() {
        return kills;
    }

    public int getCombo() {
        return combo;
    }

    public int getBestCombo() {
        return bestCombo;
    }

    public float getPlayTime() {
        return playTime;
    }

    public float getLevelTime() {
        return levelTime;
    }

    public float getLevelBannerTime() {
        return levelBannerTime;
    }

    public float getStateTimer() {
        return stateTimer;
    }

    public Boss findBoss() {
        for (Enemy enemy : enemies) {
            if (enemy instanceof Boss) {
                return (Boss) enemy;
            }
        }
        return null;
    }

    /** Used until GameView sets a real listener, so the engine never checks for null. */
    private static final class SilentListener implements GameListener {
        public void onPlayerShoot() { }
        public void onEnemyHit() { }
        public void onEnemyDestroyed(boolean bigExplosion) { }
        public void onPlayerDamaged() { }
        public void onShieldBlocked() { }
        public void onPowerUpCollected(PowerUp.Type type) { }
        public void onSideAttackWarning() { }
        public void onBossWarning() { }
        public void onLevelComplete(int level) { }
        public void onGameOver() { }
    }
}
