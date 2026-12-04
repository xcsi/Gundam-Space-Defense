package com.example.gundam.game;

import java.util.ArrayList;

/** Finds every collision in one simulation step and tells the engine what happened. */
public final class CollisionManager {

    private static final float PICKUP_REACH = 16f;

    private CollisionManager() {
    }

    public static void checkAll(GameEngine engine) {
        checkPlayerBullets(engine);
        checkEnemyBullets(engine);
        checkEnemyRamming(engine);
        checkPowerUps(engine);
    }

    private static void checkPlayerBullets(GameEngine engine) {
        for (Bullet bullet : engine.getPlayerBullets()) {
            if (!bullet.alive) {
                continue;
            }
            for (Enemy enemy : engine.getEnemies()) {
                if (enemy.alive && bullet.overlaps(enemy)) {
                    bullet.alive = false;
                    engine.damageEnemy(enemy);
                    break;
                }
            }
        }
    }

    private static void checkEnemyBullets(GameEngine engine) {
        Player player = engine.getPlayer();
        for (Bullet bullet : engine.getEnemyBullets()) {
            if (bullet.alive && bullet.overlaps(player)) {
                bullet.alive = false;
                engine.hitPlayer(bullet.x, bullet.y);
            }
        }
    }

    /** Flying into an enemy destroys a normal enemy, but always costs the player. */
    private static void checkEnemyRamming(GameEngine engine) {
        Player player = engine.getPlayer();
        ArrayList<Enemy> enemies = engine.getEnemies();
        for (Enemy enemy : enemies) {
            if (enemy.alive && enemy.overlaps(player)) {
                if (enemy.type != Enemy.Type.BOSS) {
                    engine.destroyEnemy(enemy, false);
                }
                engine.hitPlayer(enemy.x, enemy.y);
            }
        }
    }

    private static void checkPowerUps(GameEngine engine) {
        Player player = engine.getPlayer();
        for (PowerUp powerUp : engine.getPowerUps()) {
            float dx = powerUp.x - player.x;
            float dy = powerUp.y - player.y;
            float reach = powerUp.radius + player.radius + PICKUP_REACH;
            if (powerUp.alive && dx * dx + dy * dy < reach * reach) {
                powerUp.alive = false;
                engine.collectPowerUp(powerUp.type);
            }
        }
    }
}
