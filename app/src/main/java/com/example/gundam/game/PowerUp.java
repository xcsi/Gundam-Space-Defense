package com.example.gundam.game;

import java.util.Random;

/** A falling supply capsule the player collects by flying into it. */
public class PowerUp extends GameObject {

    public enum Type { HEALTH, SHIELD, RAPID_FIRE }

    private static final float FALL_SPEED = 85f;

    public final Type type;
    private float age;
    private final float startX;

    public PowerUp(Type type, float x, float y) {
        super(x, y, 20f);
        this.type = type;
        this.startX = x;
    }

    public void update(float dt) {
        age += dt;
        y += FALL_SPEED * dt;
        x = startX + (float) Math.sin(age * 3f) * 10f;
    }

    public float getAge() {
        return age;
    }

    /** Health is only offered when the player is damaged, so no drop is wasted. */
    public static Type chooseType(Random random, Player player) {
        float roll = random.nextFloat();
        if (player.health < player.maxHealth && roll < 0.5f) {
            return Type.HEALTH;
        }
        return random.nextBoolean() ? Type.SHIELD : Type.RAPID_FIRE;
    }
}
