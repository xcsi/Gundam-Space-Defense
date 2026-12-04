package com.example.gundam.game;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Plain JUnit tests for the game rules. They run on the computer without an
 * emulator because the engine uses no Android classes:
 * Android Studio > app/src/test > right-click > Run, or ./gradlew test
 */
public class GameEngineTest {

    private static GameEngine newGame(int difficulty, long seed) {
        GameEngine engine = new GameEngine(difficulty, seed);
        engine.setWorldSize(480f, 1000f, 104f);
        return engine;
    }

    /** Runs the game for the given time with the player standing still. */
    private static void run(GameEngine engine, float seconds) {
        for (float t = 0; t < seconds; t += 1f / 60f) {
            engine.update(1f / 60f);
        }
    }

    @Test
    public void scoreAloneNeverChangesTheLevel() {
        GameEngine engine = newGame(GameBalance.NORMAL, 1);
        engine.restoreProgress(1, 50_000, 3, 0, 0, 0);
        run(engine, 5f);
        assertEquals(1, engine.getLevel());
    }

    @Test
    public void firstLevelLastsAtLeastHalfAMinuteEvenWhenEveryEnemyIsShotQuickly() {
        GameEngine engine = newGame(GameBalance.NORMAL, 2);
        float elapsed = 0;
        while (engine.getLevel() == 1 && elapsed < 300f) {
            for (Enemy enemy : engine.getEnemies()) {
                if (enemy.y > 0) {
                    enemy.alive = false; // as if destroyed instantly
                }
            }
            engine.getPlayer().invulnerableTime = 10f;
            engine.update(1f / 60f);
            elapsed += 1f / 60f;
        }
        assertEquals(2, engine.getLevel());
        assertTrue("level 1 took " + elapsed + " s", elapsed > 30f);
    }

    @Test
    public void invulnerabilityPreventsRepeatedDamageFromOneCollision() {
        GameEngine engine = newGame(GameBalance.NORMAL, 3);
        Player player = engine.getPlayer();
        int before = player.health;
        engine.hitPlayer(player.x, player.y);
        engine.hitPlayer(player.x, player.y);
        engine.hitPlayer(player.x, player.y);
        assertEquals(before - 1, player.health);
    }

    @Test
    public void shieldBlocksDamage() {
        GameEngine engine = newGame(GameBalance.NORMAL, 4);
        engine.collectPowerUp(PowerUp.Type.SHIELD);
        int before = engine.getPlayer().health;
        engine.hitPlayer(0, 0);
        assertEquals(before, engine.getPlayer().health);
    }

    @Test
    public void healthNeverGoesAboveMaximum() {
        GameEngine engine = newGame(GameBalance.EASY, 5);
        engine.collectPowerUp(PowerUp.Type.HEALTH);
        assertEquals(engine.getPlayer().maxHealth, engine.getPlayer().health);
    }

    @Test
    public void enemiesAlwaysSpawnAboveTheScreenOrOutsideTheSides() {
        GameEngine engine = newGame(GameBalance.HARD, 6);
        for (int frame = 0; frame < 60 * 120; frame++) {
            int before = engine.getEnemies().size();
            engine.getPlayer().invulnerableTime = 10f;
            engine.update(1f / 60f);
            for (int i = before; i < engine.getEnemies().size(); i++) {
                Enemy enemy = engine.getEnemies().get(i);
                boolean offScreen = enemy.y < 0 || enemy.x < 0 || enemy.x > engine.getWorldWidth();
                assertTrue("enemy spawned on screen", offScreen);
            }
        }
    }

    @Test
    public void sideAttacksStayAboveThePlayersArea() {
        GameEngine engine = newGame(GameBalance.HARD, 7);
        engine.restoreProgress(6, 0, 3, 0, 0, 0);
        boolean sawWarning = false;
        for (int frame = 0; frame < 60 * 400 && !sawWarning; frame++) {
            engine.getPlayer().invulnerableTime = 10f;
            engine.update(1f / 60f);
            if (engine.getDirector().isSideWarningActive()) {
                sawWarning = true;
                for (float lane : engine.getDirector().getWarningLanes()) {
                    assertTrue(lane < engine.getPlayer().getMinY());
                }
            }
        }
        assertTrue("no side attack seen", sawWarning);
    }

    @Test
    public void gameSpeedIsTheSameAt30And120FramesPerSecond() {
        GameEngine slow = newGame(GameBalance.NORMAL, 8);
        GameEngine fast = newGame(GameBalance.NORMAL, 8);
        for (int i = 0; i < 30 * 20; i++) {
            slow.update(1f / 30f);
        }
        for (int i = 0; i < 120 * 20; i++) {
            fast.update(1f / 120f);
        }
        assertEquals(slow.getPlayTime(), fast.getPlayTime(), 0.02f);
        assertEquals(slow.getEnemies().size(), fast.getEnemies().size());
        assertEquals(slow.getScore(), fast.getScore());
    }

    @Test
    public void aLongFreezeDoesNotMakeTheGameJumpAhead() {
        GameEngine engine = newGame(GameBalance.NORMAL, 9);
        engine.update(5f); // e.g. the app was frozen for five seconds
        assertTrue(engine.getPlayTime() <= GameBalance.MAX_FRAME_TIME + 0.01f);
    }

    @Test
    public void playerCannotLeaveThePlayArea() {
        GameEngine engine = newGame(GameBalance.NORMAL, 10);
        engine.movePlayerBy(-5000f, -5000f);
        run(engine, 1f);
        Player player = engine.getPlayer();
        assertTrue(player.x >= 0 && player.y >= player.getMinY());
        engine.movePlayerBy(10000f, 10000f);
        run(engine, 1f);
        assertTrue(player.x <= engine.getWorldWidth() && player.y <= player.getMaxY());
    }

    @Test
    public void playerMovesSmoothlyInsteadOfTeleporting() {
        GameEngine engine = newGame(GameBalance.NORMAL, 11);
        float startX = engine.getPlayer().x;
        engine.movePlayerBy(-400f, 0f);
        engine.update(1f / 60f);
        float moved = startX - engine.getPlayer().x;
        assertTrue(moved > 0 && moved < 400f);
    }

    @Test
    public void harderModesSpawnMoreOften() {
        float easy = GameBalance.spawnInterval(GameBalance.EASY, 1);
        float normal = GameBalance.spawnInterval(GameBalance.NORMAL, 1);
        float hard = GameBalance.spawnInterval(GameBalance.HARD, 1);
        assertTrue(easy > normal && normal > hard);
        assertTrue(normal >= 2.5f && normal <= 3.0f);
    }

    @Test
    public void bossAppearsOnlyOnEveryFourthLevel() {
        assertFalse(GameBalance.isBossLevel(3));
        assertTrue(GameBalance.isBossLevel(4));
        assertTrue(GameBalance.isBossLevel(8));
    }

    @Test
    public void comboMultiplierAffectsScoreButNotLevel() {
        GameEngine engine = newGame(GameBalance.NORMAL, 12);
        for (int i = 0; i < 7; i++) {
            Enemy drone = new Enemy(Enemy.Type.DRONE, Enemy.Movement.STRAIGHT, 100, 100, 1, 10);
            engine.addEnemy(drone);
            engine.destroyEnemy(drone, true);
        }
        assertEquals(3, engine.getComboMultiplier());
        assertEquals(1, engine.getLevel());
        assertNotEquals(70, engine.getScore());
    }

    @Test
    public void gameEndsWhenHealthRunsOut() {
        GameEngine engine = newGame(GameBalance.HARD, 13);
        Player player = engine.getPlayer();
        for (int i = 0; i < player.maxHealth; i++) {
            player.invulnerableTime = 0;
            engine.hitPlayer(0, 0);
        }
        assertEquals(GameEngine.State.GAME_OVER, engine.getState());
    }

    @Test
    public void enemyThatSlipsPastTheBottomCostsOneHullPoint() {
        GameEngine engine = newGame(GameBalance.NORMAL, 21);
        int before = engine.getPlayer().health;
        Enemy runaway = new Enemy(Enemy.Type.DRONE, Enemy.Movement.STRAIGHT, 40f, 1075f, 1, 10);
        runaway.setVelocity(0, 200f);
        engine.addEnemy(runaway);
        run(engine, 0.2f);
        assertEquals(before - 1, engine.getPlayer().health);
        assertFalse(engine.getEnemies().contains(runaway));
    }

    @Test
    public void dronesOnlyCarryShotsFromLevelFive() {
        assertEquals(0f, GameBalance.armedDroneChance(GameBalance.HARD, 4), 0f);
        assertTrue(GameBalance.armedDroneChance(GameBalance.EASY, 5) > 0f);
    }

    @Test
    public void anArmedDroneFiresExactlyOnce() {
        GameEngine engine = newGame(GameBalance.NORMAL, 23);
        engine.getEnemies().clear();
        Enemy drone = new Enemy(Enemy.Type.DRONE, Enemy.Movement.STRAIGHT, 60f, 200f, 1, 10);
        drone.setVelocity(0, 20f);
        drone.armSingleShot(0.3f);
        engine.addEnemy(drone);
        int shots = 0;
        java.util.Set<Bullet> seen = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (int i = 0; i < 180; i++) {
            engine.update(1f / 60f);
            for (Bullet bullet : engine.getEnemyBullets()) {
                if (seen.add(bullet) && Math.abs(bullet.x - drone.x) < 40f) {
                    shots++;
                }
            }
        }
        assertEquals(1, shots);
    }

    @Test
    public void enemyLeavingThroughTheSideCostsNothing() {
        GameEngine engine = newGame(GameBalance.NORMAL, 22);
        int before = engine.getPlayer().health;
        Enemy runner = new Enemy(Enemy.Type.DRONE, Enemy.Movement.SIDE, 590f, 300f, 1, 20);
        runner.setVelocity(300f, 0);
        engine.addEnemy(runner);
        run(engine, 0.2f);
        assertEquals(before, engine.getPlayer().health);
        assertFalse(engine.getEnemies().contains(runner));
    }
}
