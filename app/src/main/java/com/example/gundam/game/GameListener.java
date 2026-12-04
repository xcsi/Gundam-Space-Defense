package com.example.gundam.game;

/**
 * Callbacks from the engine to the Android side (sounds and vibration).
 * The engine itself never touches Android classes.
 */
public interface GameListener {

    void onPlayerShoot();

    void onEnemyHit();

    void onEnemyDestroyed(boolean bigExplosion);

    void onPlayerDamaged();

    void onShieldBlocked();

    void onPowerUpCollected(PowerUp.Type type);

    void onSideAttackWarning();

    void onBossWarning();

    void onLevelComplete(int level);

    void onGameOver();
}
