package com.example.gundam.game;

/**
 * The player's ship. Touch input moves a target point; the ship follows that
 * target with a speed limit, so it can never jump across the screen.
 */
public class Player extends GameObject {

    public int health;
    public final int maxHealth;
    public float invulnerableTime;
    public float shieldTime;
    public float rapidFireTime;
    float fireCooldown;

    private float targetX;
    private float targetY;
    private float minX;
    private float maxX;
    private float minY;
    private float maxY;

    public Player(int maxHealth) {
        super(0, 0, GameBalance.PLAYER_HIT_RADIUS);
        this.maxHealth = maxHealth;
        this.health = maxHealth;
    }

    /** Sets the rectangle the ship may fly in (below the HUD, above the bottom edge). */
    public void setBounds(float minX, float maxX, float minY, float maxY) {
        this.minX = minX;
        this.maxX = maxX;
        this.minY = minY;
        this.maxY = maxY;
        targetX = clamp(targetX, minX, maxX);
        targetY = clamp(targetY, minY, maxY);
        x = clamp(x, minX, maxX);
        y = clamp(y, minY, maxY);
    }

    public void placeAt(float newX, float newY) {
        x = targetX = clamp(newX, minX, maxX);
        y = targetY = clamp(newY, minY, maxY);
    }

    /** Relative movement: the ship moves by the same amount as the finger. */
    public void moveTargetBy(float dx, float dy) {
        targetX = clamp(targetX + dx, minX, maxX);
        targetY = clamp(targetY + dy, minY, maxY);
    }

    public void update(float dt) {
        float maxStep = GameBalance.PLAYER_MAX_SPEED * dt;
        x += clamp(targetX - x, -maxStep, maxStep);
        y += clamp(targetY - y, -maxStep, maxStep);
        invulnerableTime = Math.max(0, invulnerableTime - dt);
        shieldTime = Math.max(0, shieldTime - dt);
        rapidFireTime = Math.max(0, rapidFireTime - dt);
        fireCooldown -= dt;
    }

    public boolean isProtected() {
        return invulnerableTime > 0 || shieldTime > 0;
    }

    public boolean hasShield() {
        return shieldTime > 0;
    }

    public boolean isRapidFire() {
        return rapidFireTime > 0;
    }

    public float getMinY() {
        return minY;
    }

    public float getMaxY() {
        return maxY;
    }

    static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
