package com.example.gundam.game;

/** A projectile fired by the player or by an enemy. */
public class Bullet extends GameObject {

    public final float vx;
    public final float vy;
    public final boolean fromPlayer;

    public Bullet(float x, float y, float vx, float vy, boolean fromPlayer) {
        super(x, y, fromPlayer ? 7f : 9f);
        this.vx = vx;
        this.vy = vy;
        this.fromPlayer = fromPlayer;
    }

    public void update(float dt) {
        x += vx * dt;
        y += vy * dt;
    }
}
