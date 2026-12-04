package com.example.gundam.game;

/**
 * The mothership that ends every fourth level. It enters from the top,
 * sweeps from side to side and fires a fan of bullets. Below half health
 * it also fires an extra aimed shot.
 */
public class Boss extends Enemy {

    private static final float ENTRY_SPEED = 70f;

    public Boss(float x, int health) {
        super(Type.BOSS, Movement.BOSS_SWEEP, x, -90f, health, 500);
    }

    @Override
    public void update(float dt, GameEngine engine) {
        age += dt;
        hitFlash = Math.max(0, hitFlash - dt);
        if (y < hoverY) {
            y += ENTRY_SPEED * dt;
            return;
        }
        float halfRange = engine.getWorldWidth() / 2f - radius - 20f;
        x = engine.getWorldWidth() / 2f + (float) Math.sin(age * 0.55f) * halfRange;

        fireTimer -= dt;
        if (fireTimer <= 0) {
            fireFan(engine);
            if (health * 2 < maxHealth) {
                engine.fireAimedBullet(x, y + radius, 0f);
            }
            fireTimer = GameBalance.BOSS_FIRE_INTERVAL[engine.getDifficulty()];
        }
    }

    private void fireFan(GameEngine engine) {
        int count = GameBalance.BOSS_FAN_SIZE[engine.getDifficulty()];
        float step = 0.32f;
        float first = -step * (count - 1) / 2f;
        for (int i = 0; i < count; i++) {
            engine.fireStraightBullet(x, y + radius * 0.8f, first + i * step);
        }
    }

    public boolean hasArrived() {
        return y >= hoverY;
    }

    @Override
    public boolean isChargingShot() {
        return hasArrived() && fireTimer < GameBalance.FIRE_WARNING_TIME;
    }
}
