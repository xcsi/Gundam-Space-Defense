package com.example.gundam.game;

/**
 * One enemy ship. The {@link Type} decides how it looks and how tough it is;
 * the {@link Movement} decides its flight path. Every path is a short formula,
 * so each one can be explained on a whiteboard.
 */
public class Enemy extends GameObject {

    public enum Type { DRONE, HUNTER, GUNSHIP, BOSS }

    public enum Movement { STRAIGHT, WEAVE, DIAGONAL, SIDE, HUNT, HOVER, BOSS_SWEEP }

    public final Type type;
    public final Movement movement;
    public final int points;
    public int health;
    public final int maxHealth;
    public float hitFlash;

    protected float vx;
    protected float vy;
    protected float age;
    protected final float startX;
    protected float hoverY;
    protected float fireTimer;
    protected int shotsLeft;

    public Enemy(Type type, Movement movement, float x, float y, int health, int points) {
        super(x, y, radiusFor(type));
        this.type = type;
        this.movement = movement;
        this.health = health;
        this.maxHealth = health;
        this.points = points;
        this.startX = x;
    }

    private static float radiusFor(Type type) {
        if (type == Type.BOSS) {
            return 70f;
        }
        if (type == Type.GUNSHIP) {
            return 30f;
        }
        return 25f;
    }

    public void setVelocity(float vx, float vy) {
        this.vx = vx;
        this.vy = vy;
    }

    /** Gunships and the boss stop at this height instead of flying through. */
    public void setHover(float hoverY, float firstShotDelay, int shots) {
        this.hoverY = hoverY;
        this.fireTimer = firstShotDelay;
        this.shotsLeft = shots;
    }

    public void update(float dt, GameEngine engine) {
        age += dt;
        hitFlash = Math.max(0, hitFlash - dt);
        switch (movement) {
            case STRAIGHT:
            case SIDE:
                x += vx * dt;
                y += vy * dt;
                break;
            case WEAVE:
                y += vy * dt;
                x = startX + (float) Math.sin(age * 2.2f) * 70f;
                break;
            case DIAGONAL:
                moveDiagonal(dt, engine.getWorldWidth());
                break;
            case HUNT:
                moveTowardPlayer(dt, engine.getPlayer());
                break;
            case HOVER:
                hoverAndShoot(dt, engine);
                break;
            case BOSS_SWEEP:
                // Boss behaviour lives in the Boss subclass.
                break;
        }
        if (type == Type.DRONE) {
            updateDroneShot(dt, engine);
        }
    }

    private void moveDiagonal(float dt, float worldWidth) {
        x += vx * dt;
        y += vy * dt;
        if ((x < radius && vx < 0) || (x > worldWidth - radius && vx > 0)) {
            vx = -vx;
        }
    }

    /** Hunters drift sideways toward the player, but only while they are above the ship. */
    private void moveTowardPlayer(float dt, Player player) {
        y += vy * dt;
        if (y < player.y - 60) {
            float steer = Math.abs(vy) * 0.55f * dt;
            x += Player.clamp(player.x - x, -steer, steer);
        }
    }

    /** Gunships descend, strafe slowly while firing a few shots, then leave downwards. */
    private void hoverAndShoot(float dt, GameEngine engine) {
        if (shotsLeft > 0 && y < hoverY) {
            y += vy * dt;
            return;
        }
        if (shotsLeft <= 0) {
            y += vy * 1.4f * dt;
            return;
        }
        x = startX + (float) Math.sin(age * 0.9f) * 60f;
        fireTimer -= dt;
        if (fireTimer <= 0) {
            engine.fireAimedBullet(x, y + radius, 0f);
            shotsLeft--;
            fireTimer = GameBalance.GUNSHIP_FIRE_INTERVAL[engine.getDifficulty()];
        }
    }

    /** True during the short glow that warns the player a shot is coming. */
    public boolean isChargingShot() {
        return shotsLeft > 0 && fireTimer > 0 && fireTimer < GameBalance.FIRE_WARNING_TIME
                && (movement == Movement.HOVER || movement == Movement.BOSS_SWEEP || type == Type.DRONE);
    }

    /**
     * Arms a drone with one aimed shot, fired after the delay once it is in the
     * upper part of the screen and still well above the player.
     */
    public void armSingleShot(float delay) {
        this.fireTimer = delay;
        this.shotsLeft = 1;
    }

    public boolean isArmedDrone() {
        return type == Type.DRONE && shotsLeft > 0;
    }

    private void updateDroneShot(float dt, GameEngine engine) {
        if (!isArmedDrone() || y < engine.getHudBottom() || y > engine.getPlayer().y - 220f) {
            return;
        }
        fireTimer -= dt;
        if (fireTimer <= 0) {
            engine.fireAimedBullet(x, y + radius, 0f);
            shotsLeft = 0;
        }
    }

    /** Returns true when this hit destroyed the enemy. */
    public boolean takeHit(int damage) {
        health -= damage;
        hitFlash = 0.08f;
        if (health <= 0) {
            alive = false;
            return true;
        }
        return false;
    }
}
