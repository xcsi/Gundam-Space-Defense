package com.example.gundam.game;

/**
 * A short visual event: an explosion or a floating "+30" score label.
 * The engine only stores where and when it happened; GameView draws it.
 */
public class Effect {

    public enum Kind { EXPLOSION, BIG_EXPLOSION, SCORE_TEXT, SHIELD_HIT }

    public final Kind kind;
    public final float x;
    public final float y;
    public final int value;
    public final float duration;
    public float age;

    public Effect(Kind kind, float x, float y, int value) {
        this.kind = kind;
        this.x = x;
        this.y = y;
        this.value = value;
        this.duration = kind == Kind.BIG_EXPLOSION ? 1.1f : kind == Kind.SCORE_TEXT ? 0.8f : 0.45f;
    }

    /** 0 when the effect starts, 1 when it ends. */
    public float progress() {
        return Math.min(1f, age / duration);
    }

    public boolean isFinished() {
        return age >= duration;
    }
}
