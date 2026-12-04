package com.example.gundam.game;

/** Base class for everything that moves in the play area. */
public abstract class GameObject {

    public float x;
    public float y;
    public float radius;
    public boolean alive = true;

    protected GameObject(float x, float y, float radius) {
        this.x = x;
        this.y = y;
        this.radius = radius;
    }

    /** Circle collision: compare squared distance to avoid a square root. */
    public boolean overlaps(GameObject other) {
        float dx = x - other.x;
        float dy = y - other.y;
        float reach = radius + other.radius;
        return dx * dx + dy * dy < reach * reach;
    }

    /** True once the object is completely outside the given area plus a margin. */
    public boolean isOutside(float width, float height, float margin) {
        return x < -margin || x > width + margin || y < -margin || y > height + margin;
    }
}
