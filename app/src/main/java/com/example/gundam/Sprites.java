package com.example.gundam;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;

import androidx.core.content.ContextCompat;

/**
 * Loads the game's images once.
 *
 * The three ships are vector drawables traced from the original sprites, so
 * they are drawn into bitmaps of exactly the size they appear on screen and
 * stay sharp on phones and tablets. The small sprites are the original PNGs.
 * Every image keeps its original width/height ratio.
 */
public class Sprites {

    // Size on screen in world units (height follows from the image ratio).
    static final float PLAYER_WIDTH = 76f;
    static final float DRONE_WIDTH = 54f;
    static final float GUNSHIP_WIDTH = 66f;
    static final float BOSS_WIDTH = 158f;

    private final Context context;
    private float pixelsPerUnit = -1f;

    Bitmap player;
    Bitmap drone;
    Bitmap hunter;
    Bitmap gunship;
    Bitmap boss;
    final Bitmap playerBullet;
    final Bitmap enemyBullet;
    final Bitmap life;
    final Bitmap shield;
    final Bitmap damageLight;
    final Bitmap damageHeavy;
    final Bitmap spaceTile;

    public Sprites(Context context) {
        this.context = context;
        playerBullet = load(R.drawable.sprite_player_bullet);
        enemyBullet = load(R.drawable.sprite_enemy_bullet);
        life = load(R.drawable.sprite_life);
        shield = load(R.drawable.sprite_shield);
        damageLight = load(R.drawable.sprite_damage_light);
        damageHeavy = load(R.drawable.sprite_damage_heavy);
        spaceTile = load(R.drawable.space_tile);
    }

    private Bitmap load(int resId) {
        return BitmapFactory.decodeResource(context.getResources(), resId);
    }

    /** Re-draws the vector ships when the screen scale changes (rotation, resize). */
    public void prepareShips(float newPixelsPerUnit) {
        if (Math.abs(newPixelsPerUnit - pixelsPerUnit) < 0.01f) {
            return;
        }
        pixelsPerUnit = newPixelsPerUnit;
        player = renderVector(R.drawable.vec_player_ship, PLAYER_WIDTH);
        drone = renderVector(R.drawable.vec_drone, DRONE_WIDTH);
        hunter = tintRed(drone);
        gunship = renderVector(R.drawable.vec_ufo, GUNSHIP_WIDTH);
        boss = renderVector(R.drawable.vec_ufo, BOSS_WIDTH);
    }

    private Bitmap renderVector(int resId, float worldWidth) {
        Drawable drawable = ContextCompat.getDrawable(context, resId);
        int width = Math.max(8, Math.round(worldWidth * pixelsPerUnit));
        float ratio = drawable.getIntrinsicHeight() / (float) drawable.getIntrinsicWidth();
        int height = Math.max(8, Math.round(width * ratio));
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        drawable.setBounds(0, 0, width, height);
        drawable.draw(new Canvas(bitmap));
        return bitmap;
    }

    /** Hunters reuse the drone art with a red tint, so they are easy to tell apart. */
    private Bitmap tintRed(Bitmap source) {
        Bitmap tinted = Bitmap.createBitmap(source.getWidth(), source.getHeight(), Bitmap.Config.ARGB_8888);
        ColorMatrix matrix = new ColorMatrix(new float[]{
                1.15f, 0.25f, 0.1f, 0, 30,
                0.15f, 0.35f, 0.1f, 0, 0,
                0.15f, 0.25f, 0.4f, 0, 0,
                0, 0, 0, 1, 0});
        Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
        paint.setColorFilter(new ColorMatrixColorFilter(matrix));
        new Canvas(tinted).drawBitmap(source, 0, 0, paint);
        return tinted;
    }

    /** Height in world units for a sprite drawn at the given width, keeping its ratio. */
    static float heightFor(Bitmap bitmap, float width) {
        return width * bitmap.getHeight() / (float) bitmap.getWidth();
    }
}
